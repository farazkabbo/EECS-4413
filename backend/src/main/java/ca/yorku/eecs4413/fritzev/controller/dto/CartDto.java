package ca.yorku.eecs4413.fritzev.controller.dto; 

import jakarta.validation.constraints.*; 
import jakarta.validation.Valid; 
import java.math.BigDecimal; 
import java.time.*; 
import java.util.*; 
import ca.yorku.eecs4413.fritzev.domain.*; 
import com.fasterxml.jackson.annotation.JsonProperty;

// The whole cart with its bill: subtotal of the lines, sales tax on it, and the total charged at checkout.
public record CartDto(
        Long cartId, List<CartLineDto> items, BigDecimal subtotal, String taxLabel, BigDecimal taxRate,
        BigDecimal tax, BigDecimal total) {

    @JsonProperty("itemCount")
    public int itemCount() {
        return items.stream().mapToInt(CartLineDto::quantity).sum();
    }

    @JsonProperty("pricesChanged")
    public boolean pricesChanged() {
        return items.stream().anyMatch(CartLineDto::priceChanged);
    }

    @JsonProperty("hasUnavailableItems")
    public boolean hasUnavailableItems() {
        return items.stream().anyMatch(item -> !item.available());
    }
} 
