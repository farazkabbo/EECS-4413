package ca.yorku.eecs4413.fritzev.service.recommendation; 

import ca.yorku.eecs4413.fritzev.controller.dto.*; 
import ca.yorku.eecs4413.fritzev.dao.*; 
import ca.yorku.eecs4413.fritzev.domain.*; 
import ca.yorku.eecs4413.fritzev.exception.*; 

import java.math.BigDecimal; 
import java.time.*; 
import java.util.*; 

import org.springframework.stereotype.Service; 
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

// The scoring rules rank every available vehicle and give each a match score. When the Claude adapter is
// configured, Claude then picks and orders the best of the top-scored candidates and explains each pick;
// otherwise, or if Claude fails, the rule ranking and its generated reasons are returned unchanged.
@Service
public class RecommendationServiceImpl implements RecommendationService {

    private static final int MAX_SCORE = 100;
    private static final int RANGE_WEIGHT = 40;
    private static final int SEATS_WEIGHT = 25;
    private static final int BUDGET_WEIGHT = 25;
    private static final int SHAPE_WEIGHT = 10;
    // How many of the best rule-scored vehicles Claude chooses from.
    static final int CLAUDE_CANDIDATES = 20;
    private static final int MAX_REASON_LENGTH = 400;

    private final VehicleDAO vehicleDAO;
    private final ClaudeVehicleRanker claudeRanker;
    private final TransactionTemplate readOnlyTx;

    public RecommendationServiceImpl(VehicleDAO vehicleDAO, ClaudeVehicleRanker claudeRanker,
                                     PlatformTransactionManager txManager) {
        this.vehicleDAO = vehicleDAO;
        this.claudeRanker = claudeRanker;
        this.readOnlyTx = new TransactionTemplate(txManager);
        this.readOnlyTx.setReadOnly(true);
    }

    @Override
    public List<VehicleMatchDto> recommend(DrivingProfileRequest profile, int max) {
        if (profile == null) throw new BadRequestException("Driving profile is required");
        if (max < 1 || max > 20) throw new BadRequestException("max must be between 1 and 20");

        // Read and score inside a short transaction; the Claude call happens after it, without holding a connection.
        List<ClaudeVehicleRanker.Candidate> candidates = new ArrayList<>();
        List<VehicleMatchDto> ranked = readOnlyTx.execute(status -> {
            List<Vehicle> available = vehicleDAO.findAll().stream()
                    .filter(vehicle -> vehicle.getStatus() == VehicleStatus.AVAILABLE)
                    .toList();
            Map<Long, Vehicle> byId = new HashMap<>();
            available.forEach(vehicle -> byId.put(vehicle.getId(), vehicle));
            List<VehicleMatchDto> matches = available.stream()
                    .map(vehicle -> score(vehicle, profile))
                    .sorted(Comparator.comparingInt(VehicleMatchDto::score).reversed()
                            .thenComparing(match -> effectivePrice(match.vehicle()))
                            .thenComparing(match -> match.vehicle().id()))
                    .toList();
            matches.stream().limit(CLAUDE_CANDIDATES)
                    .forEach(match -> candidates.add(candidate(byId.get(match.vehicle().id()), match.score())));
            return matches;
        });

        return claudeRanker.rank(profile, candidates, max)
                .map(picks -> merge(picks, ranked, max))
                .orElseGet(() -> ranked.stream().limit(max).toList());
    }

    // Claude's picks first, in its order, then the rule ranking fills any remaining places. Ids that are not
    // available candidates, repeats and empty reasons are ignored, so Claude can never add or invent a vehicle.
    static List<VehicleMatchDto> merge(List<ClaudeVehicleRanker.Pick> picks, List<VehicleMatchDto> ranked, int max) {
        Map<Long, VehicleMatchDto> remaining = new LinkedHashMap<>();
        ranked.stream().limit(CLAUDE_CANDIDATES).forEach(match -> remaining.put(match.vehicle().id(), match));
        List<VehicleMatchDto> result = new ArrayList<>();
        for (ClaudeVehicleRanker.Pick pick : picks) {
            if (result.size() == max) break;
            if (pick == null || pick.reason() == null || pick.reason().isBlank()) continue;
            VehicleMatchDto match = remaining.remove(pick.vehicleId());
            if (match != null) result.add(match.withClaudeReason(shorten(pick.reason().strip())));
        }
        if (result.isEmpty()) return ranked.stream().limit(max).toList();
        for (VehicleMatchDto match : remaining.values()) {
            if (result.size() == max) break;
            result.add(match);
        }
        return result;
    }

    private static String shorten(String reason) {
        return reason.length() <= MAX_REASON_LENGTH ? reason : reason.substring(0, MAX_REASON_LENGTH - 1) + "…";
    }

    private static ClaudeVehicleRanker.Candidate candidate(Vehicle v, int score) {
        String facts = String.format(Locale.ROOT,
                "vehicleId %d: %d %s %s %s (%s %s), price $%s%s, %d km range, %s seats, %s, %d km driven, match score %d. %s",
                v.getId(), v.getModelYear(), v.getBrand(), v.getModel(), Objects.toString(v.getTrimName(), ""),
                v.getVehicleCondition().name().toLowerCase(Locale.ROOT), v.getShape().name().toLowerCase(Locale.ROOT),
                effectivePrice(v).toPlainString(), v.getDealPrice() == null ? "" : " (on sale from $" + v.getPrice().toPlainString() + ")",
                v.getRangeKm(), v.getSeats() == null ? "unknown" : v.getSeats(), Objects.toString(v.getDrivetrain(), "unknown drivetrain"),
                v.getMileageKm(), score, Objects.toString(v.getDescription(), ""));
        return new ClaudeVehicleRanker.Candidate(v.getId(), facts.strip());
    }

    private VehicleMatchDto score(Vehicle vehicle, DrivingProfileRequest profile) {
        int rangeScore = rangeScore(vehicle.getRangeKm(), profile.dailyCommuteKm());
        int seatsScore = seatsScore(vehicle.getSeats(), profile.seatsNeeded());
        int budgetScore = budgetScore(effectivePrice(vehicle), profile.maxBudget());
        int shapeScore = shapeScore(vehicle.getShape(), profile.preferredShape());
        int total = rangeScore + seatsScore + budgetScore + shapeScore;

        List<String> reasons = new ArrayList<>();
        int commuteRange = profile.dailyCommuteKm();
        if (commuteRange == 0 || vehicle.getRangeKm() >= commuteRange) {
            reasons.add(vehicle.getRangeKm() + " km range covers your " + commuteRange + " km daily commute");
        } else {
            reasons.add(vehicle.getRangeKm() + " km range is below your " + commuteRange + " km daily commute");
        }
        if (profile.seatsNeeded() != null) {
            reasons.add(vehicle.getSeats() != null && vehicle.getSeats() >= profile.seatsNeeded()
                    ? vehicle.getSeats() + " seats meet your " + profile.seatsNeeded() + "-seat requirement"
                    : "does not meet your " + profile.seatsNeeded() + "-seat requirement");
        }
        if (profile.maxBudget() != null) {
            reasons.add(effectivePrice(vehicle).compareTo(profile.maxBudget()) <= 0
                    ? "within your budget"
                    : "over your budget");
        }
        if (profile.preferredShape() != null) {
            reasons.add(vehicle.getShape() == profile.preferredShape()
                    ? "matches your preferred " + profile.preferredShape().name().toLowerCase(Locale.ROOT) + " shape"
                    : "different shape from your preference");
        }
        if (profile.homeCharging()) reasons.add("home charging is available");
        else reasons.add("public charging may be needed");

        return new VehicleMatchDto(VehicleSummaryDto.from(vehicle), Math.min(MAX_SCORE, total),
                String.join("; ", reasons) + ".", VehicleMatchDto.RULES);
    }

    private static int rangeScore(int rangeKm, int dailyCommuteKm) {
        if (dailyCommuteKm == 0) return RANGE_WEIGHT;
        return Math.min(RANGE_WEIGHT, (int) Math.round((double) rangeKm / dailyCommuteKm * RANGE_WEIGHT));
    }

    private static int seatsScore(Integer vehicleSeats, Integer seatsNeeded) {
        if (seatsNeeded == null) return SEATS_WEIGHT;
        if (vehicleSeats == null || vehicleSeats < seatsNeeded) return 0;
        return SEATS_WEIGHT;
    }

    private static int budgetScore(BigDecimal price, BigDecimal budget) {
        if (budget == null) return BUDGET_WEIGHT;
        if (price.compareTo(budget) <= 0) return BUDGET_WEIGHT;
        if (budget.signum() == 0) return 0;
        BigDecimal overBudget = price.subtract(budget).divide(budget, 4, java.math.RoundingMode.HALF_UP);
        BigDecimal retained = BigDecimal.ONE.subtract(overBudget).max(BigDecimal.ZERO);
        return retained.multiply(BigDecimal.valueOf(BUDGET_WEIGHT))
                .setScale(0, java.math.RoundingMode.HALF_UP).intValue();
    }

    private static int shapeScore(Shape vehicleShape, Shape preferredShape) {
        return preferredShape == null || vehicleShape == preferredShape ? SHAPE_WEIGHT : 0;
    }

    private static BigDecimal effectivePrice(VehicleSummaryDto vehicle) {
        return vehicle.dealPrice() == null ? vehicle.price() : vehicle.dealPrice();
    }

    private static BigDecimal effectivePrice(Vehicle vehicle) {
        return vehicle.getDealPrice() == null ? vehicle.getPrice() : vehicle.getDealPrice();
    }
} 
