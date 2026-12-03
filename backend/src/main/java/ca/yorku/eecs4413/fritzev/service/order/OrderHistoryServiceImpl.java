package ca.yorku.eecs4413.fritzev.service.order;

import ca.yorku.eecs4413.fritzev.controller.dto.OrderHistoryDto;
import ca.yorku.eecs4413.fritzev.dao.OrderDAO;
import ca.yorku.eecs4413.fritzev.domain.OrderStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class OrderHistoryServiceImpl implements OrderHistoryService {
    private final OrderDAO orderDAO;

    public OrderHistoryServiceImpl(OrderDAO orderDAO) {
        this.orderDAO = orderDAO;
    }

    @Override
    @Transactional(readOnly = true)
    public List<OrderHistoryDto> getForUser(Long userId) {
        return orderDAO.findByUserIdAndStatusOrderByCreatedAtDesc(userId, OrderStatus.COMPLETED).stream()
                .map(OrderHistoryDto::from)
                .toList();
    }
}
