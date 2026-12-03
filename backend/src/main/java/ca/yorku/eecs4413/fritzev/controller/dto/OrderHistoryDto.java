package ca.yorku.eecs4413.fritzev.controller.dto;

import ca.yorku.eecs4413.fritzev.domain.Order;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/** Customer-safe order receipt; payment credentials are never part of this response. */
public record OrderHistoryDto(
        Long orderId,
        String status,
        BigDecimal total,
        LocalDateTime createdAt,
        List<OrderLineDto> items) {

    public static OrderHistoryDto from(Order order) {
        return new OrderHistoryDto(order.getId(), order.getStatus().name(), order.getTotal(),
                order.getCreatedAt(), order.getItems().stream().map(OrderLineDto::from).toList());
    }
}
