package ca.yorku.eecs4413.fritzev.dao; 

import ca.yorku.eecs4413.fritzev.domain.Cart; 
import java.util.Optional; 
import org.springframework.data.jpa.repository.JpaRepository; 
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

// DAO for ca.yorku.eecs4413.fritzev.domain.Cart (M17 Data Access Layer). 
public interface CartDAO extends JpaRepository<Cart, Long> { 

    Optional<Cart> findByUserId(Long userId); 

    Optional<Cart> findBySessionToken(String sessionToken); 

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from Cart c where c.id = :id")
    Optional<Cart> findByIdForUpdate(@Param("id") Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from Cart c where c.user.id = :userId")
    Optional<Cart> findByUserIdForUpdate(@Param("userId") Long userId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from Cart c where c.sessionToken = :token")
    Optional<Cart> findBySessionTokenForUpdate(@Param("token") String token);
} 
