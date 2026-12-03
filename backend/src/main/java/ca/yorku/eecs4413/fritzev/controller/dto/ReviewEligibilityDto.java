package ca.yorku.eecs4413.fritzev.controller.dto;

// States whether the signed-in customer can review this specific vehicle.
public record ReviewEligibilityDto(boolean eligible, Reason reason) {
    public enum Reason {
        ELIGIBLE,
        ORDER_REQUIRED,
        ALREADY_REVIEWED
    }
}
