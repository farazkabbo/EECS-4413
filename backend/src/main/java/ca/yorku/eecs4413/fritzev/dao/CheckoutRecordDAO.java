package ca.yorku.eecs4413.fritzev.dao;

import ca.yorku.eecs4413.fritzev.domain.CheckoutRecord;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface CheckoutRecordDAO extends JpaRepository<CheckoutRecord, String> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from CheckoutRecord c where c.id = :id")
    Optional<CheckoutRecord> findLockedById(@Param("id") String id);
}
