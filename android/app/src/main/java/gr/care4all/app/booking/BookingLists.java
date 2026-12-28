package gr.care4all.app.booking;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

import gr.care4all.app.data.local.Booking;
import gr.care4all.app.data.model.BookingStatus;

/**
 * Διαλέγει ποιες κρατήσεις δείχνει κάθε οθόνη: οι καρτέλες του πελάτη (C12) και η ημέρα του
 * καταστήματος (B02). Απλή Java, ελέγχεται με unit tests.
 */
public final class BookingLists {

    private static final Comparator<Booking> BY_START = Comparator.comparing(Booking::getStart);

    private BookingLists() {
    }

    public static BookingGroup groupOf(BookingStatus status, LocalDateTime end, LocalDateTime now) {
        switch (status) {
            case CANCELLED:
                return BookingGroup.CANCELLED;
            case COMPLETED:
            case NO_SHOW:
                return BookingGroup.HISTORY;
            default:
                // Αν πέρασε η ώρα, δεν είναι πια «επόμενη», ακόμη κι αν λείπει η δήλωση του καταστήματος.
                return end.isAfter(now) ? BookingGroup.UPCOMING : BookingGroup.HISTORY;
        }
    }

    /** Οι κρατήσεις μίας καρτέλας. Πρώτη μπαίνει η πιο κοντινή χρονικά στο τώρα. */
    public static List<Booking> inGroup(List<Booking> all, BookingGroup group, LocalDateTime now) {
        List<Booking> selected = new ArrayList<>();
        for (Booking booking : all) {
            if (groupOf(booking.getStatus(), booking.getEnd(), now) == group) {
                selected.add(booking);
            }
        }
        selected.sort(group == BookingGroup.UPCOMING ? BY_START : BY_START.reversed());
        return selected;
    }

    /** Η πιο πρόσφατη ολοκληρωμένη επίσκεψη ή null. Από αυτήν προκύπτει το «Κλείσε ξανά». */
    public static Booking lastCompleted(List<Booking> all) {
        List<Booking> completed = new ArrayList<>();
        for (Booking booking : all) {
            if (booking.getStatus() == BookingStatus.COMPLETED) {
                completed.add(booking);
            }
        }
        return completed.isEmpty() ? null : Collections.max(completed, BY_START);
    }

    /** Το πρόγραμμα ενός καταστήματος για μία ημέρα, μαζί με όσα ακυρώθηκαν. */
    public static List<Booking> ofBranchOn(List<Booking> all, int branchId, LocalDate date) {
        List<Booking> selected = new ArrayList<>();
        for (Booking booking : all) {
            if (booking.record.branchId == branchId
                    && booking.getStart().toLocalDate().equals(date)) {
                selected.add(booking);
            }
        }
        selected.sort(BY_START);
        return selected;
    }

    /** Η πιο κοντινή κράτηση που περιμένει το κατάστημα ή null. Από αυτήν ανοίγει η B02. */
    public static Booking nextUpcoming(List<Booking> all, LocalDateTime now) {
        List<Booking> upcoming = inGroup(all, BookingGroup.UPCOMING, now);
        return upcoming.isEmpty() ? null : upcoming.get(0);
    }
}
