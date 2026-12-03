package ca.yorku.eecs4413.fritzev.service.review; 

import ca.yorku.eecs4413.fritzev.controller.dto.ReviewDto; 
import ca.yorku.eecs4413.fritzev.controller.dto.ReviewEligibilityDto;
import ca.yorku.eecs4413.fritzev.controller.dto.ReviewRequest; 
import ca.yorku.eecs4413.fritzev.dao.ReviewDAO; 
import ca.yorku.eecs4413.fritzev.dao.OrderDAO;
import ca.yorku.eecs4413.fritzev.dao.UserDAO; 
import ca.yorku.eecs4413.fritzev.dao.VehicleDAO; 
import ca.yorku.eecs4413.fritzev.domain.Review; 
import ca.yorku.eecs4413.fritzev.domain.OrderStatus;
import ca.yorku.eecs4413.fritzev.exception.*; 
import org.springframework.stereotype.Service; 
import org.springframework.transaction.annotation.Transactional; 

import java.util.List; 

// A completed purchase of the specific vehicle is required; each purchaser may review it once.
@Service 
@Transactional(readOnly = true) 
public class ReviewServiceImpl implements ReviewService { 

    private final ReviewDAO reviewDAO; 
    private final VehicleDAO vehicleDAO; 
    private final UserDAO userDAO; 
    private final OrderDAO orderDAO;

    public ReviewServiceImpl(ReviewDAO reviewDAO, VehicleDAO vehicleDAO, UserDAO userDAO,
                             OrderDAO orderDAO) {
        this.reviewDAO = reviewDAO; 
        this.vehicleDAO = vehicleDAO; 
        this.userDAO = userDAO; 
        this.orderDAO = orderDAO;
    } 

    @Override 
    @Transactional 
    public ReviewDto submitReview(Long userId, Long vehicleId, ReviewRequest request) { 
        var vehicle = vehicleDAO.findById(vehicleId).orElseThrow(() -> new ResourceNotFoundException("Vehicle not found")); 
        ReviewEligibilityDto eligibility = getEligibility(userId, vehicleId);
        if (eligibility.reason() == ReviewEligibilityDto.Reason.ORDER_REQUIRED) {
            throw new ForbiddenException("A completed purchase of this vehicle is required to review it");
        }
        if (eligibility.reason() == ReviewEligibilityDto.Reason.ALREADY_REVIEWED) {
            throw new ConflictException("You have already reviewed this vehicle");
        }
        var user = userDAO.findById(userId).orElseThrow(() -> new ResourceNotFoundException("User not found")); 
        Review review = new Review(); 
        review.setVehicle(vehicle); review.setUser(user); review.setRating(request.rating()); review.setWinterRangeKm(request.winterRangeKm()); 
        review.setWinterRangeNotes(request.winterRangeNotes()); review.setHomeChargingNotes(request.homeChargingNotes()); 
        review.setSoftwareUpdateNotes(request.softwareUpdateNotes()); review.setOverallSatisfaction(request.overallSatisfaction()); review.setComment(request.comment()); 
        return toDto(reviewDAO.save(review)); 
    } 

    @Override
    public ReviewEligibilityDto getEligibility(Long userId, Long vehicleId) {
        if (!vehicleDAO.existsById(vehicleId)) {
            throw new ResourceNotFoundException("Vehicle not found");
        }
        if (reviewDAO.existsByVehicleIdAndUserId(vehicleId, userId)) {
            return new ReviewEligibilityDto(false, ReviewEligibilityDto.Reason.ALREADY_REVIEWED);
        }
        if (!orderDAO.hasCompletedPurchase(userId, vehicleId, OrderStatus.COMPLETED)) {
            return new ReviewEligibilityDto(false, ReviewEligibilityDto.Reason.ORDER_REQUIRED);
        }
        return new ReviewEligibilityDto(true, ReviewEligibilityDto.Reason.ELIGIBLE);
    }

    @Override 
    public List<ReviewDto> getReviews(Long vehicleId) { 
        return reviewDAO.findByVehicleIdOrderByCreatedAtDesc(vehicleId).stream().map(ReviewServiceImpl::toDto).toList(); 
    } 

    @Override 
    public Double getAverageRating(Long vehicleId) { 
        Double avg = reviewDAO.averageRating(vehicleId); 
        return avg == null ? null : Math.round(avg * 10) / 10.0; 
    } 

    @Override 
    public long countReviews(Long vehicleId) { 
        return reviewDAO.countByVehicleId(vehicleId); 
    } 

    static ReviewDto toDto(Review r) { 
        return new ReviewDto(r.getId(), r.getVehicle().getId(), r.getUser().getUsername(), r.getRating(), 
                r.getWinterRangeKm(), r.getWinterRangeNotes(), r.getHomeChargingNotes(), r.getSoftwareUpdateNotes(), 
                r.getOverallSatisfaction(), r.getComment(), r.getCreatedAt()); 
    } 
} 
