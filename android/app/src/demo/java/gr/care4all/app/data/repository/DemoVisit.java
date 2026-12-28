package gr.care4all.app.data.repository;

import java.time.DayOfWeek;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.temporal.TemporalAdjusters;
import java.util.Arrays;
import java.util.List;

import gr.care4all.app.booking.BookingRules;
import gr.care4all.app.data.local.BookingEntity;
import gr.care4all.app.data.local.BookingItemEntity;
import gr.care4all.app.data.model.BookingStatus;
import gr.care4all.app.data.model.ServiceIds;

/**
 * Μία έτοιμη ολοκληρωμένη επίσκεψη του Άρη Μάρκου στη Σκάλα Barber.
 *
 * Μια πραγματική κράτηση ολοκληρώνεται μόνο όταν το δηλώσει το κατάστημα. Χωρίς αυτή την εγγραφή
 * δεν θα μπορούσαμε να δείξουμε το ιστορικό και το «Κλείσε ξανά» αμέσως μετά την εγκατάσταση.
 * Στην οθόνη γράφει «Επίδειξη».
 */
final class DemoVisit {

    /** Η αρίθμηση των κρατήσεων του χρήστη συνεχίζει από εδώ: η πρώτη του είναι η CA-2907. */
    static final int BOOKING_ID = 2906;

    private static final int USER_ID = 1;
    private static final int SKALA_BRANCH_ID = 2;

    private DemoVisit() {
    }

    static BookingEntity createBooking(LocalDateTime now) {
        BookingEntity booking = new BookingEntity();
        booking.bookingId = BOOKING_ID;
        booking.requestId = "demo-visit";
        booking.userId = USER_ID;
        booking.branchId = SKALA_BRANCH_ID;
        booking.status = BookingStatus.COMPLETED;
        booking.finalTotalCents = 2300;
        booking.paidCents = 230;
        booking.lateFeeCents = BookingRules.lateFeeCents(2300);
        booking.createdAt = startOfVisit(now).minusDays(3);
        booking.syncedAt = now;
        booking.demo = true;
        return booking;
    }

    static List<BookingItemEntity> createItems(LocalDateTime now) {
        LocalDateTime start = startOfVisit(now);
        return Arrays.asList(
                createItem(1, ServiceIds.MENS_HAIRCUT, "Ανδρικό κούρεμα", start, 20, 1500),
                createItem(2, ServiceIds.BEARD_CARE, "Περιποίηση γενειάδας",
                        start.plusMinutes(20), 15, 800));
    }

    /** Τρίτη στις 17:30, περίπου έναν μήνα πριν από την πρώτη εκτέλεση της εφαρμογής. */
    private static LocalDateTime startOfVisit(LocalDateTime now) {
        return now.toLocalDate()
                .with(TemporalAdjusters.previous(DayOfWeek.TUESDAY))
                .minusWeeks(3)
                .atTime(LocalTime.of(17, 30));
    }

    private static BookingItemEntity createItem(int lineNo, int serviceId, String serviceName,
                                                LocalDateTime start, int minutes, int priceCents) {
        BookingItemEntity item = new BookingItemEntity();
        item.bookingId = BOOKING_ID;
        item.lineNo = lineNo;
        item.serviceId = serviceId;
        item.serviceName = serviceName;
        item.employeeId = 2;
        item.employeeName = "Νίκος Κ.";
        item.startsAt = start;
        item.endsAt = start.plusMinutes(minutes);
        item.agreedPriceCents = priceCents;
        return item;
    }
}
