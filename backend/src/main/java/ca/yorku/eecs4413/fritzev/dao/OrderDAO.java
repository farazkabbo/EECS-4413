package ca.yorku.eecs4413.fritzev.dao; 

import ca.yorku.eecs4413.fritzev.domain.Order; 
import ca.yorku.eecs4413.fritzev.domain.OrderStatus; 
import java.time.LocalDateTime; 
import java.util.List; 
import org.springframework.data.jpa.repository.JpaRepository; 
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

// DAO for ca.yorku.eecs4413.fritzev.domain.Order (M17 Data Access Layer). 
public interface OrderDAO extends JpaRepository<Order, Long> { 

    // Used by the monthly sales report (UC-17) 
    List<Order> findByStatusAndCreatedAtGreaterThanEqualAndCreatedAtLessThan( 
            OrderStatus status, LocalDateTime fromInclusive, LocalDateTime toExclusive); 

    List<Order> findByUserIdOrderByCreatedAtDesc(Long userId); 

    List<Order> findByUserIdAndStatusOrderByCreatedAtDesc(Long userId, OrderStatus status);

    @Query("select case when count(item) > 0 then true else false end "
            + "from OrderItem item where item.order.user.id = :userId "
            + "and item.order.status = :status and item.vehicle.id = :vehicleId")
    boolean hasCompletedPurchase(@Param("userId") Long userId,
                                 @Param("vehicleId") Long vehicleId,
                                 @Param("status") OrderStatus status);
} 
