package ca.yorku.eecs4413.fritzev.controller.dto; 

import jakarta.validation.constraints.*; 
import jakarta.validation.Valid; 
import java.math.BigDecimal; 
import java.time.*; 
import java.util.*; 
import ca.yorku.eecs4413.fritzev.domain.*; 

// A recommended vehicle with its match score (UC-10).
// source: "claude" when Claude chose and explained the pick, "rules" when it came from the scoring rules alone.
public record VehicleMatchDto(
        VehicleSummaryDto vehicle, int score, String reason, String source) {

    public static final String CLAUDE = "claude";
    public static final String RULES = "rules";

    public VehicleMatchDto withClaudeReason(String claudeReason) {
        return new VehicleMatchDto(vehicle, score, claudeReason, CLAUDE);
    }
}
