package gr.care4all.app.booking;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;
import static gr.care4all.app.testing.TestBranches.SUNDAY_MORNING;
import static gr.care4all.app.testing.TestBranches.TUESDAY;
import static gr.care4all.app.testing.TestPlans.NIKOS;
import static gr.care4all.app.testing.TestPlans.STOA;
import static gr.care4all.app.testing.TestPlans.skalaAt;
import static gr.care4all.app.testing.TestPlans.stoaAt;

import org.junit.Test;

import java.time.LocalDateTime;
import java.util.Collections;

import gr.care4all.app.data.model.BookingStatus;
import gr.care4all.app.data.model.User;
import gr.care4all.app.search.VisitPlan;
import gr.care4all.app.testing.MemoryBookingStore;

/**
 * Η σειρά «πρώτα έλεγχος, μετά εγγραφή» και οι επαναλήψεις αιτημάτων, χωρίς καμία βάση. Τα ποσά και
 * τα χρονικά όρια ελέγχονται στο BookingRulesTest και ο πλήρης κύκλος πάνω στη Room και στη
 * Firestore, στα tests των δύο εκδόσεων.
 */
public class BookingDeskTest {

    private static final User ARIS = new User(1, "Άρης", "Μάρκου", "aris@example.com", null,
            false, Collections.emptySet());

    private final MemoryBookingStore store = new MemoryBookingStore();
    private final BookingDesk desk = deskAt(SUNDAY_MORNING);

    @Test
    public void confirm_writesWhatTheServerKnowsAndNotWhatTheRequestSays() {
        BookingRecord booking = desk.confirm(request("a", stoaAt("18:00"))).getBooking();

        assertSame(store.find(booking.id), booking);
        assertEquals("Άρης Μάρκου", booking.customerName);
        assertEquals(1, booking.businessId);
        assertEquals(2100, booking.totalCents);
        assertEquals(500, booking.paidCents);
        assertEquals(210, booking.lateFeeCents);
        assertEquals("Ανδρικό κούρεμα", booking.lines.get(0).serviceName);
        assertEquals("Το όνομα από το κατάστημα", "Ανδρέας Λ.", booking.lines.get(0).employeeName);
        assertEquals(stoaAt("18:00").getBusyTimes(), booking.getBusyTimes());
    }

    @Test
    public void rejectedRequest_writesNothing() {
        desk.confirm(request("a", stoaAt("18:00")));
        BookingResult second = desk.confirm(request("b", stoaAt("18:30")));
        assertEquals(BookingError.SLOT_NOT_AVAILABLE, second.getError());
        assertNull(second.getBooking());
        assertEquals(1, store.count());
        assertEquals(BookingError.SLOT_NOT_AVAILABLE, desk.check(stoaAt("18:30")));
        assertNull(desk.check(stoaAt("18:40")));
    }

    @Test
    public void closedOrUnknownBranch_acceptsNothing() {
        VisitPlan unknown = new VisitPlan(99, TUESDAY, stoaAt("18:00").getServices());
        assertEquals(BookingError.SLOT_NOT_AVAILABLE,
                desk.confirm(request("a", unknown)).getError());
        assertEquals(0, store.count());
    }

    /** Η απάντηση χάθηκε στον δρόμο και το κινητό έστειλε ξανά το ίδιο. */
    @Test
    public void repeatedRequests_changeNothingTheSecondTime() {
        BookingRequest request = request("a", stoaAt("18:00"));
        BookingRecord booking = desk.confirm(request).getBooking();
        assertSame(booking, desk.confirm(request).getBooking());
        assertEquals(1, store.count());

        assertTrue(desk.changeTime(booking, stoaAt("18:30"), Actor.CUSTOMER).isSuccess());
        LocalDateTime firstChange = booking.changedAt;
        BookingDesk later = deskAt(SUNDAY_MORNING.plusMinutes(1));
        assertTrue(later.changeTime(booking, stoaAt("18:30"), Actor.CUSTOMER).isSuccess());
        assertEquals("Δεν μετρά ως δεύτερη αλλαγή", firstChange, booking.changedAt);
        assertEquals(BookingError.ALREADY_CHANGED,
                later.changeTime(booking, stoaAt("18:00"), Actor.CUSTOMER).getError());

        assertTrue(desk.cancel(booking, Actor.CUSTOMER).isSuccess());
        assertEquals(500, booking.refundedCents);
        assertEquals(BookingError.NOT_ACTIVE, desk.cancel(booking, Actor.CUSTOMER).getError());
        assertEquals(500, booking.refundedCents);
    }

    @Test
    public void timeChange_cannotReplaceTheVisit() {
        BookingRecord booking = desk.confirm(request("a", stoaAt("18:00"))).getBooking();
        VisitPlan withoutHaircut = new VisitPlan(STOA, TUESDAY,
                stoaAt("19:00").getServices().subList(1, 2));
        assertThrows(IllegalArgumentException.class,
                () -> desk.changeTime(booking, withoutHaircut, Actor.CUSTOMER));
        assertThrows(IllegalArgumentException.class,
                () -> desk.changeTime(booking, skalaAt("18:00", NIKOS), Actor.CUSTOMER));
        assertEquals(2, booking.lines.size());
    }

    @Test
    public void cancelledAndMissedVisits_freeTheirTime() {
        BookingRecord cancelled = desk.confirm(request("a", stoaAt("18:00"))).getBooking();
        desk.cancel(cancelled, Actor.CUSTOMER);
        assertTrue(cancelled.getBusyTimes().isEmpty());

        BookingRecord missed = desk.confirm(request("b", stoaAt("18:00"))).getBooking();
        assertNotNull("Η ώρα ελευθερώθηκε από την πρώτη", missed);
        deskAt(TUESDAY.atTime(18, 5)).changeStatus(missed, BookingStatus.NO_SHOW);
        assertTrue(missed.getBusyTimes().isEmpty());
        assertFalse(store.findBusyTimes(stoaAt("18:00")).contains(
                stoaAt("18:00").getBusyTimes().get(0)));
    }

    // ----- Βοηθητικές μέθοδοι -----

    private BookingDesk deskAt(LocalDateTime now) {
        return new BookingDesk(store, now);
    }

    private static BookingRequest request(String id, VisitPlan plan) {
        return new BookingRequest(id, ARIS, plan, false, "όροι");
    }
}
