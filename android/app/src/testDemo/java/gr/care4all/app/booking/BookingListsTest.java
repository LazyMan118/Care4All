package gr.care4all.app.booking;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static gr.care4all.app.testing.TestBranches.TUESDAY;

import org.junit.Test;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import gr.care4all.app.data.local.Booking;
import gr.care4all.app.data.local.BookingItemEntity;
import gr.care4all.app.data.model.BookingStatus;

public class BookingListsTest {

    private static final LocalDateTime NOW = TUESDAY.atTime(17, 30);
    private static final int BRANCH = 2;

    @Test
    public void confirmedBooking_isUpcomingUntilItEnds() {
        LocalDateTime end = NOW.plusMinutes(1);
        assertEquals(BookingGroup.UPCOMING,
                BookingLists.groupOf(BookingStatus.CONFIRMED, end, NOW));
        assertEquals(BookingGroup.HISTORY,
                BookingLists.groupOf(BookingStatus.CONFIRMED, NOW, NOW));
    }

    @Test
    public void cancelledFutureBooking_isNotUpcoming() {
        assertEquals(BookingGroup.CANCELLED,
                BookingLists.groupOf(BookingStatus.CANCELLED, NOW.plusDays(1), NOW));
    }

    @Test
    public void upcoming_startWithTheNearest_andHistoryWithTheLatest() {
        Booking tomorrow = booking(1, BookingStatus.CONFIRMED, NOW.plusDays(1));
        Booking nextWeek = booking(2, BookingStatus.CONFIRMED, NOW.plusDays(7));
        Booking lastMonth = booking(3, BookingStatus.COMPLETED, NOW.minusDays(30));
        Booking lastWeek = booking(4, BookingStatus.NO_SHOW, NOW.minusDays(7));
        List<Booking> all = Arrays.asList(nextWeek, lastMonth, tomorrow, lastWeek);

        assertEquals(Arrays.asList(tomorrow, nextWeek),
                BookingLists.inGroup(all, BookingGroup.UPCOMING, NOW));
        assertEquals(Arrays.asList(lastWeek, lastMonth),
                BookingLists.inGroup(all, BookingGroup.HISTORY, NOW));
        assertEquals(Collections.emptyList(),
                BookingLists.inGroup(all, BookingGroup.CANCELLED, NOW));
    }

    @Test
    public void repeatSuggestion_needsCompletedVisit() {
        Booking older = booking(1, BookingStatus.COMPLETED, NOW.minusDays(60));
        Booking latest = booking(2, BookingStatus.COMPLETED, NOW.minusDays(30));
        Booking missed = booking(3, BookingStatus.NO_SHOW, NOW.minusDays(1));

        assertEquals(latest, BookingLists.lastCompleted(Arrays.asList(older, latest, missed)));
        assertNull(BookingLists.lastCompleted(Collections.singletonList(missed)));
    }

    @Test
    public void dayOfTheBranch_hasOnlyItsOwnBookingsInTimeOrder() {
        Booking evening = booking(1, BookingStatus.CONFIRMED, NOW.plusHours(2));
        Booking morning = booking(2, BookingStatus.CANCELLED, NOW.minusHours(6));
        Booking tomorrow = booking(3, BookingStatus.CONFIRMED, NOW.plusDays(1));
        Booking otherBranch = booking(4, BookingStatus.CONFIRMED, NOW.plusHours(1));
        otherBranch.record.branchId = 9;

        assertEquals(Arrays.asList(morning, evening), BookingLists.ofBranchOn(
                Arrays.asList(evening, morning, tomorrow, otherBranch), BRANCH, TUESDAY));
    }

    @Test
    public void nextUpcoming_isTheNearestActiveBooking() {
        Booking cancelled = booking(1, BookingStatus.CANCELLED, NOW.plusHours(1));
        Booking tomorrow = booking(2, BookingStatus.CONFIRMED, NOW.plusDays(1));
        Booking nextWeek = booking(3, BookingStatus.CONFIRMED, NOW.plusDays(7));

        assertEquals(tomorrow, BookingLists.nextUpcoming(
                Arrays.asList(nextWeek, cancelled, tomorrow), NOW));
        assertNull(BookingLists.nextUpcoming(Collections.singletonList(cancelled), NOW));
    }

    private static Booking booking(int id, BookingStatus status, LocalDateTime start) {
        BookingItemEntity item = new BookingItemEntity();
        item.lineNo = 1;
        item.startsAt = start;
        item.endsAt = start.plusMinutes(30);
        Booking booking = new Booking();
        booking.record.bookingId = id;
        booking.record.branchId = BRANCH;
        booking.record.status = status;
        booking.items = Collections.singletonList(item);
        return booking;
    }
}
