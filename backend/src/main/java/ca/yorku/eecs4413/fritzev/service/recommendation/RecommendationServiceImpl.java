package ca.yorku.eecs4413.fritzev.service.recommendation; 

import ca.yorku.eecs4413.fritzev.controller.dto.*; 
import ca.yorku.eecs4413.fritzev.dao.*; 
import ca.yorku.eecs4413.fritzev.domain.*; 
import ca.yorku.eecs4413.fritzev.exception.*; 

import java.math.BigDecimal; 
import java.time.*; 
import java.util.*; 

import org.springframework.stereotype.Service; 
import org.springframework.transaction.annotation.Transactional;

@Service 
@Transactional(readOnly = true)
public class RecommendationServiceImpl implements RecommendationService { 

    private static final int MAX_SCORE = 100;
    private static final int RANGE_WEIGHT = 40;
    private static final int SEATS_WEIGHT = 25;
    private static final int BUDGET_WEIGHT = 25;
    private static final int SHAPE_WEIGHT = 10;

    private final VehicleDAO vehicleDAO; 

    public RecommendationServiceImpl(VehicleDAO vehicleDAO) { 
        this.vehicleDAO = vehicleDAO; 
    } 

    @Override 
    public List<VehicleMatchDto> recommend(DrivingProfileRequest profile, int max) { 
        if (profile == null) throw new BadRequestException("Driving profile is required");
        if (max < 1 || max > 20) throw new BadRequestException("max must be between 1 and 20");

        return vehicleDAO.findAll().stream()
                .filter(vehicle -> vehicle.getStatus() == VehicleStatus.AVAILABLE)
                .map(vehicle -> score(vehicle, profile))
                .sorted(Comparator.comparingInt(VehicleMatchDto::score).reversed()
                        .thenComparing(match -> effectivePrice(match.vehicle()))
                        .thenComparing(match -> match.vehicle().id()))
                .limit(max)
                .toList();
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
                String.join("; ", reasons) + ".");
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
