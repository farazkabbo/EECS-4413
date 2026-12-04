package ca.yorku.eecs4413.fritzev;

import ca.yorku.eecs4413.fritzev.dao.TestDriveSlotDAO;
import ca.yorku.eecs4413.fritzev.dao.VehicleDAO;
import ca.yorku.eecs4413.fritzev.domain.DriveType;
import ca.yorku.eecs4413.fritzev.domain.TestDriveSlot;
import ca.yorku.eecs4413.fritzev.service.testdrive.TestDriveSlotGenerator;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.transaction.PlatformTransactionManager;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

// UC-11 on-demand slots: a day inside the window gets its standard slots once; other days are left alone.
// Same annotations as the other integration tests, so they share one application context and one seeded database.
@SpringBootTest
@AutoConfigureMockMvc
class TestDriveSlotGeneratorTests {

    @Autowired TestDriveSlotDAO slotDAO;
    @Autowired VehicleDAO vehicleDAO;
    @Autowired PlatformTransactionManager txManager;

    private final LocalDate today = LocalDate.now();

    private TestDriveSlotGenerator generator(int windowDays) {
        return new TestDriveSlotGenerator(slotDAO, vehicleDAO, txManager, windowDays);
    }

    private List<TestDriveSlot> slots(long vehicleId, DriveType type, LocalDate date) {
        LocalDateTime from = date.atStartOfDay();
        return slotDAO.findFreeSlots(vehicleId, type, from, from.plusDays(1));
    }

    @AfterEach
    void removeGeneratedSlots() {
        // Seeded slots are all within five days, so anything later was created by these tests.
        LocalDateTime cutoff = today.plusDays(6).atStartOfDay();
        slotDAO.deleteAll(slotDAO.findAll().stream().filter(s -> !s.getSlotStart().isBefore(cutoff)).toList());
    }

    @Test
    void createsTheDaysStandardSlotsOnceInsideTheWindow() {
        LocalDate day = today.plusDays(10);
        generator(14).ensureSlots(2L, DriveType.AT_HOME, day);
        generator(14).ensureSlots(2L, DriveType.AT_HOME, day);   // second call must not duplicate
        List<TestDriveSlot> atHome = slots(2L, DriveType.AT_HOME, day);
        assertEquals(3, atHome.size());
        assertTrue(atHome.stream().allMatch(s -> s.getSlotMinutes() == 60));

        generator(14).ensureSlots(2L, DriveType.VIRTUAL, day);
        assertEquals(3, slots(2L, DriveType.VIRTUAL, day).size());
    }

    @Test
    void leavesDaysOutsideTheWindowAndUnavailableVehiclesAlone() {
        generator(14).ensureSlots(2L, DriveType.AT_HOME, today.plusDays(15));
        assertEquals(0, slots(2L, DriveType.AT_HOME, today.plusDays(15)).size());

        generator(14).ensureSlots(2L, DriveType.AT_HOME, today.minusDays(1));
        assertEquals(0, slots(2L, DriveType.AT_HOME, today.minusDays(1)).size());

        generator(14).ensureSlots(14L, DriveType.AT_HOME, today.plusDays(10));   // vehicle 14 is SOLD
        assertEquals(0, slots(14L, DriveType.AT_HOME, today.plusDays(10)).size());

        generator(0).ensureSlots(2L, DriveType.AT_HOME, today.plusDays(10));     // feature switched off
        assertEquals(0, slots(2L, DriveType.AT_HOME, today.plusDays(10)).size());
    }

    @Test
    void keepsSeededDaysAsTheyAre() {
        // Seed: vehicle 1 has two AT_HOME slots two days ahead (one of them booked).
        LocalDateTime from = today.plusDays(2).atStartOfDay();
        long before = slotDAO.findAll().stream()
                .filter(s -> s.getVehicle().getId() == 1L && s.getDriveType() == DriveType.AT_HOME
                        && !s.getSlotStart().isBefore(from) && s.getSlotStart().isBefore(from.plusDays(1)))
                .count();
        generator(14).ensureSlots(1L, DriveType.AT_HOME, today.plusDays(2));
        long after = slotDAO.findAll().stream()
                .filter(s -> s.getVehicle().getId() == 1L && s.getDriveType() == DriveType.AT_HOME
                        && !s.getSlotStart().isBefore(from) && s.getSlotStart().isBefore(from.plusDays(1)))
                .count();
        assertEquals(before, after);
    }
}
