package ca.yorku.eecs4413.fritzev.controller;

import ca.yorku.eecs4413.fritzev.controller.dto.OrderHistoryDto;
import ca.yorku.eecs4413.fritzev.service.order.OrderHistoryService;
import jakarta.servlet.http.HttpSession;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Authenticated order history for the current customer. */
@RestController
@RequestMapping("/api/orders")
public class OrderController {
    private final OrderHistoryService orderHistoryService;

    public OrderController(OrderHistoryService orderHistoryService) {
        this.orderHistoryService = orderHistoryService;
    }

    @GetMapping("/mine")
    public List<OrderHistoryDto> mine(HttpSession session) {
        return orderHistoryService.getForUser(SessionAuth.requireUser(session));
    }
}
