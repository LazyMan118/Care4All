package gr.care4all.app.booking;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.time.LocalDateTime;

import gr.care4all.app.data.model.BookingStatus;
import gr.care4all.app.data.model.PaymentPolicy;

/** Τα ποσά και τα χρονικά όρια, με τα παραδείγματα της αναφοράς. */
public class BookingRulesTest {

    /** Η Στοά Barber ζητά σταθερά 5 € και η Σκάλα Barber 10%. */
    private static final PaymentPolicy STOA = PaymentPolicy.fixed(500);
    private static final PaymentPolicy SKALA = PaymentPolicy.percent(10);
    private static final LocalDateTime START = LocalDateTime.of(2026, 12, 29, 17, 30);

    // ----- Προκαταβολή -----

    @Test
    public void stoa_21Euros_asks5NowAndLeaves16() {
        int deposit = BookingRules.depositCents(STOA, 2100);
        assertEquals(500, deposit);
        assertEquals(1600, 2100 - deposit);
    }

    @Test
    public void skala_23Euros_asks2Euros30AndLeaves20Euros70() {
        int deposit = BookingRules.depositCents(SKALA, 2300);
        assertEquals(230, deposit);
        assertEquals(2070, 2300 - deposit);
    }

    @Test
    public void fixedDepositBelowTenPercent_becomesTenPercent() {
        assertEquals(800, BookingRules.depositCents(PaymentPolicy.fixed(500), 8000));
    }

    @Test
    public void fixedDepositAboveTheTotal_becomesTheTotal() {
        assertEquals(400, BookingRules.depositCents(PaymentPolicy.fixed(500), 400));
    }

    @Test
    public void percentBelowTen_becomesTen() {
        assertEquals(230, BookingRules.depositCents(PaymentPolicy.percent(5), 2300));
    }

    @Test
    public void fullPolicy_asksEverything() {
        assertEquals(1500, BookingRules.depositCents(PaymentPolicy.full(), 1500));
    }

    // ----- Στρογγυλοποίηση -----

    @Test
    public void fractionOfACent_isRoundedUp() {
        assertEquals(106, BookingRules.percentOf(1055, 10)); // 105,5 λεπτά
        assertEquals(106, BookingRules.percentOf(1051, 10)); // 105,1 λεπτά
        assertEquals(105, BookingRules.percentOf(1050, 10)); // ακριβώς
        assertEquals(1, BookingRules.percentOf(1, 10));
        assertEquals(0, BookingRules.percentOf(0, 10));
    }

    @Test
    public void lateFee_neverExceedsTheDeposit() {
        for (int total = 0; total <= 5000; total++) {
            int fee = BookingRules.lateFeeCents(total);
            assertTrue(fee * 100 >= total * 10);
            assertTrue(fee <= BookingRules.depositCents(SKALA, total));
            assertTrue(fee <= BookingRules.depositCents(PaymentPolicy.fixed(1), total));
        }
    }

    // ----- Επιστροφές -----

    @Test
    public void lateCancellationOfStoa_keeps2Euros10() {
        int fee = BookingRules.lateFeeCents(2100);
        assertEquals(210, fee);
        assertEquals(290, BookingRules.refundCents(500, fee, false));
        assertEquals(1890, BookingRules.refundCents(2100, fee, false));
    }

    @Test
    public void lateCancellationOfSkala_returnsNothingFromTheMinimumDeposit() {
        assertEquals(0, BookingRules.refundCents(230, BookingRules.lateFeeCents(2300), false));
    }

    @Test
    public void freeCancellation_returnsEverythingPaid() {
        assertEquals(500, BookingRules.refundCents(500, 210, true));
        assertEquals(2100, BookingRules.refundCents(2100, 210, true));
    }

    // ----- Όριο δύο ωρών -----

    @Test
    public void exactlyTwoHoursBefore_isStillFree() {
        assertTrue(BookingRules.isFreePeriod(START, LocalDateTime.of(2026, 12, 29, 15, 30, 0)));
        assertFalse(BookingRules.isFreePeriod(START, LocalDateTime.of(2026, 12, 29, 15, 30, 1)));
    }

    @Test
    public void customerChange_isAllowedOnceAndOnlyInTime() {
        LocalDateTime inTime = START.minusHours(3);
        LocalDateTime late = START.minusHours(1);
        assertNull(changeError(Actor.CUSTOMER, BookingStatus.CONFIRMED, false, inTime));
        assertEquals(BookingError.ALREADY_CHANGED,
                changeError(Actor.CUSTOMER, BookingStatus.CONFIRMED, true, inTime));
        assertEquals(BookingError.TOO_LATE_TO_CHANGE,
                changeError(Actor.CUSTOMER, BookingStatus.CONFIRMED, false, late));
        assertEquals(BookingError.NOT_ACTIVE,
                changeError(Actor.CUSTOMER, BookingStatus.CANCELLED, false, inTime));
    }

    @Test
    public void limitsDoNotApplyToTheBranch() {
        LocalDateTime late = START.minusMinutes(10);
        assertNull(changeError(Actor.BRANCH, BookingStatus.CONFIRMED, true, late));
        assertTrue(BookingRules.isCancellationFree(Actor.BRANCH, START, late));
        assertFalse(BookingRules.isCancellationFree(Actor.CUSTOMER, START, late));
    }

    @Test
    public void customerCannotCancelAfterTheStart() {
        assertNull(BookingRules.findCancelError(Actor.CUSTOMER, BookingStatus.CONFIRMED,
                START, START.minusSeconds(1)));
        assertEquals(BookingError.START_PASSED, BookingRules.findCancelError(Actor.CUSTOMER,
                BookingStatus.CONFIRMED, START, START));
    }

    @Test
    public void cancelledOrCompletedBooking_cannotBeCancelledAgain() {
        for (BookingStatus status : new BookingStatus[]{BookingStatus.CANCELLED,
                BookingStatus.COMPLETED, BookingStatus.NO_SHOW}) {
            assertEquals(BookingError.NOT_ACTIVE, BookingRules.findCancelError(
                    Actor.CUSTOMER, status, START, START.minusDays(1)));
        }
    }

    // ----- Δηλώσεις του καταστήματος -----

    @Test
    public void arrival_isDeclaredFromTheDayOfTheVisit() {
        LocalDateTime midnight = START.toLocalDate().atStartOfDay();
        assertEquals(BookingError.TOO_EARLY, statusError(
                BookingStatus.CONFIRMED, BookingStatus.ARRIVED, midnight.minusSeconds(1)));
        assertNull(statusError(BookingStatus.CONFIRMED, BookingStatus.ARRIVED, midnight));
        // Αν ξεχάστηκε, δηλώνεται και αργότερα.
        assertNull(statusError(
                BookingStatus.CONFIRMED, BookingStatus.ARRIVED, midnight.plusDays(1)));
    }

    @Test
    public void noShow_isDeclaredOnlyAfterTheStart() {
        assertEquals(BookingError.TOO_EARLY, statusError(
                BookingStatus.CONFIRMED, BookingStatus.NO_SHOW, START.minusSeconds(1)));
        assertNull(statusError(BookingStatus.CONFIRMED, BookingStatus.NO_SHOW, START));
        assertEquals("Όποιος έφτασε δεν μπορεί μετά να μην έχει έρθει", BookingError.NOT_ACTIVE,
                statusError(BookingStatus.ARRIVED, BookingStatus.NO_SHOW, START));
    }

    @Test
    public void completion_needsArrivalFirst() {
        LocalDateTime end = START.plusMinutes(35);
        assertEquals(BookingError.NOT_ARRIVED,
                statusError(BookingStatus.CONFIRMED, BookingStatus.COMPLETED, end));
        assertNull(statusError(BookingStatus.ARRIVED, BookingStatus.COMPLETED, end));
    }

    @Test
    public void closedBooking_acceptsNoOtherStatus() {
        for (BookingStatus closed : new BookingStatus[]{BookingStatus.CANCELLED,
                BookingStatus.COMPLETED, BookingStatus.NO_SHOW}) {
            for (BookingStatus next : BookingStatus.values()) {
                assertEquals(BookingError.NOT_ACTIVE, statusError(closed, next, START));
            }
        }
    }

    private static BookingError statusError(BookingStatus current, BookingStatus next,
                                            LocalDateTime now) {
        return BookingRules.findStatusError(current, next, START, now);
    }

    private static BookingError changeError(Actor actor, BookingStatus status,
                                            boolean alreadyChanged, LocalDateTime now) {
        return BookingRules.findChangeError(actor, status, START, alreadyChanged, now);
    }
}
