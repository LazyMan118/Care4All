package gr.care4all.app.booking;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.time.LocalDateTime;

import gr.care4all.app.data.model.BookingStatus;

public class ReminderRulesTest {

    private static final LocalDateTime START = LocalDateTime.of(2026, 12, 29, 17, 30);

    @Test
    public void reminder_comesBeforeFreePeriodEnds() {
        LocalDateTime reminder = ReminderRules.timeFor(START);
        assertEquals(LocalDateTime.of(2026, 12, 29, 14, 30), reminder);
        assertTrue(BookingRules.isFreePeriod(START, reminder));
    }

    @Test
    public void reminder_isUselessAfterStartOrCancellation() {
        assertTrue(ReminderRules.isUseful(
                BookingStatus.CONFIRMED, START, START.minusSeconds(1)));
        assertFalse(ReminderRules.isUseful(BookingStatus.CONFIRMED, START, START));
        assertFalse(ReminderRules.isUseful(
                BookingStatus.CANCELLED, START, START.minusHours(3)));
    }
}
