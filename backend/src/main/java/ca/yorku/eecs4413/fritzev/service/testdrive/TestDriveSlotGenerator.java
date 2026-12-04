package ca.yorku.eecs4413.fritzev.service.testdrive;

import ca.yorku.eecs4413.fritzev.dao.TestDriveSlotDAO;
import ca.yorku.eecs4413.fritzev.dao.VehicleDAO;
import ca.yorku.eecs4413.fritzev.domain.DriveType;
import ca.yorku.eecs4413.fritzev.domain.TestDriveSlot;
import ca.yorku.eecs4413.fritzev.domain.VehicleStatus;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

// On-demand test-drive slots (UC-11): the first time a customer opens a day inside the booking window,
// the standard slots for that vehicle, drive type and day are created, so the calendar never runs empty.
// Disabled when fritzev.testdrive.on-demand-days is 0 (the default, which keeps the seeded test data fixed).
@Component
public class TestDriveSlotGenerator {

    static final List<LocalTime> AT_HOME_TIMES = List.of(LocalTime.of(10, 0), LocalTime.of(13, 0), LocalTime.of(16, 0));
    static final List<LocalTime> VIRTUAL_TIMES = List.of(LocalTime.of(11, 0), LocalTime.of(15, 0), LocalTime.of(18, 0));
    static final int AT_HOME_MINUTES = 60;
    static final int VIRTUAL_MINUTES = 30;

    private final TestDriveSlotDAO slotDAO;
    private final VehicleDAO vehicleDAO;
    private final TransactionTemplate tx;
    private final int windowDays;
    private final Clock clock;

    @Autowired
    public TestDriveSlotGenerator(TestDriveSlotDAO slotDAO, VehicleDAO vehicleDAO, PlatformTransactionManager txManager,
                                  @Value("${fritzev.testdrive.on-demand-days:0}") int windowDays) {
        this(slotDAO, vehicleDAO, txManager, windowDays, Clock.systemDefaultZone());
    }

    TestDriveSlotGenerator(TestDriveSlotDAO slotDAO, VehicleDAO vehicleDAO, PlatformTransactionManager txManager,
                           int windowDays, Clock clock) {
        this.slotDAO = slotDAO;
        this.vehicleDAO = vehicleDAO;
        this.tx = new TransactionTemplate(txManager);
        this.windowDays = windowDays;
        this.clock = clock;
    }

    // Creates the day's standard slots if the day is in the window and has no slots yet. Safe to call on every request.
    public void ensureSlots(Long vehicleId, DriveType type, LocalDate date) {
        LocalDate today = LocalDate.now(clock);
        if (windowDays <= 0 || date.isBefore(today) || date.isAfter(today.plusDays(windowDays))) return;
        LocalDateTime from = date.atStartOfDay();
        if (slotDAO.existsByVehicleIdAndDriveTypeAndSlotStartGreaterThanEqualAndSlotStartLessThan(
                vehicleId, type, from, from.plusDays(1))) return;
        try {
            tx.executeWithoutResult(status -> vehicleDAO.findById(vehicleId)
                    .filter(vehicle -> vehicle.getStatus() == VehicleStatus.AVAILABLE)
                    .ifPresent(vehicle -> {
                        boolean atHome = type == DriveType.AT_HOME;
                        for (LocalTime time : atHome ? AT_HOME_TIMES : VIRTUAL_TIMES) {
                            TestDriveSlot slot = new TestDriveSlot();
                            slot.setVehicle(vehicle);
                            slot.setDriveType(type);
                            slot.setSlotStart(date.atTime(time));
                            slot.setSlotMinutes(atHome ? AT_HOME_MINUTES : VIRTUAL_MINUTES);
                            slotDAO.save(slot);
                        }
                    }));
        } catch (DataIntegrityViolationException e) {
            // A parallel request created the same slots first; UNIQUE(vehicle_id, drive_type, slot_start) kept one copy.
        }
    }
}
