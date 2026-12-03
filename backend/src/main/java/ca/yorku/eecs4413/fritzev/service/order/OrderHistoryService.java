package ca.yorku.eecs4413.fritzev.service.order;

import ca.yorku.eecs4413.fritzev.controller.dto.OrderHistoryDto;

import java.util.List;

public interface OrderHistoryService {
    List<OrderHistoryDto> getForUser(Long userId);
}
