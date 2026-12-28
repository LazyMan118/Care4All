package gr.care4all.app.booking;

import java.time.LocalDateTime;

import gr.care4all.app.data.model.BookingStatus;
import gr.care4all.app.data.model.PaymentPolicy;

/**
 * Οι κανόνες πληρωμής, αλλαγής και ακύρωσης που ορίζει η αναφορά (ενότητες 2.2 και 2.3).
 *
 * Είναι απλή Java: κάθε μέθοδος υπολογίζει κάτι μόνο από τις παραμέτρους της. Έτσι ελέγχεται με
 * unit tests, χωρίς κινητό και χωρίς βάση. Τα ποσά είναι ακέραια λεπτά του ευρώ.
 */
public final class BookingRules {

    /** Η ελάχιστη προκαταβολή και η παρακράτηση, ως ποσοστό της συνολικής αξίας. */
    public static final int BASE_PERCENT = 10;
    /** Έως τόσες ώρες πριν από την έναρξη η ακύρωση και η αλλαγή είναι δωρεάν. */
    public static final int FREE_HOURS = 2;

    private BookingRules() {
    }

    // ----- Ποσά -----

    /** Η προκαταβολή: όσα ζητά το κατάστημα, αλλά όχι κάτω από 10% ούτε πάνω από το σύνολο. */
    public static int depositCents(PaymentPolicy policy, int totalCents) {
        int requested;
        switch (policy.getType()) {
            case PERCENT:
                requested = percentOf(totalCents, policy.getValue());
                break;
            case FIXED:
                requested = policy.getValue();
                break;
            case FULL:
            default:
                requested = totalCents;
        }
        int atLeastMinimum = Math.max(requested, percentOf(totalCents, BASE_PERCENT));
        return Math.min(atLeastMinimum, totalCents);
    }

    /** Όσα κρατά το κατάστημα σε εκπρόθεσμη ακύρωση ή αν ο πελάτης δεν έρθει. */
    public static int lateFeeCents(int totalCents) {
        return percentOf(totalCents, BASE_PERCENT);
    }

    /** Η επιστροφή μιας κράτησης που ακυρώθηκε ή όπου ο πελάτης δεν ήρθε. */
    public static int refundCents(int paidCents, int lateFeeCents, boolean freeOfCharge) {
        return freeOfCharge ? paidCents : Math.max(0, paidCents - lateFeeCents);
    }

    /**
     * Ποσοστό ενός ποσού. Το κλάσμα λεπτού στρογγυλοποιείται πάντα προς τα πάνω: το 10% των
     * 10,55 € είναι 105,5 λεπτά και γίνεται 1,06 €. Έτσι η προκαταβολή δεν πέφτει ποτέ κάτω από
     * το 10% και η παρακράτηση, με τον ίδιο υπολογισμό, δεν ξεπερνά ποτέ την προκαταβολή.
     */
    static int percentOf(int cents, int percent) {
        return (cents * percent + 99) / 100;
    }

    // ----- Χρονικά όρια -----

    /** Η τελευταία στιγμή για δωρεάν ακύρωση ή αλλαγή. */
    public static LocalDateTime freeUntil(LocalDateTime start) {
        return start.minusHours(FREE_HOURS);
    }

    /** Για έναρξη 17:30 είναι true στις 15:30:00 ακριβώς και false στις 15:30:01. */
    public static boolean isFreePeriod(LocalDateTime start, LocalDateTime now) {
        return !now.isAfter(freeUntil(start));
    }

    // ----- Τι επιτρέπεται -----

    /** Γιατί δεν μπορεί να αλλάξει η ώρα ή null αν μπορεί. */
    public static BookingError findChangeError(Actor actor, BookingStatus status,
                                               LocalDateTime start, boolean alreadyChanged,
                                               LocalDateTime now) {
        if (status != BookingStatus.CONFIRMED) {
            return BookingError.NOT_ACTIVE;
        }
        if (actor == Actor.BRANCH) {
            return null;
        }
        if (alreadyChanged) {
            return BookingError.ALREADY_CHANGED;
        }
        return isFreePeriod(start, now) ? null : BookingError.TOO_LATE_TO_CHANGE;
    }

    /** Γιατί δεν μπορεί να ακυρωθεί η κράτηση ή null αν μπορεί, έστω και με παρακράτηση. */
    public static BookingError findCancelError(Actor actor, BookingStatus status,
                                               LocalDateTime start, LocalDateTime now) {
        if (status != BookingStatus.CONFIRMED) {
            return BookingError.NOT_ACTIVE;
        }
        // Μετά την έναρξη μόνο το κατάστημα ξέρει αν ο πελάτης ήρθε.
        if (actor == Actor.CUSTOMER && !now.isBefore(start)) {
            return BookingError.START_PASSED;
        }
        return null;
    }

    /** Η ακύρωση είναι δωρεάν όταν γίνεται έγκαιρα ή όταν την κάνει το κατάστημα. */
    public static boolean isCancellationFree(Actor actor, LocalDateTime start, LocalDateTime now) {
        return actor == Actor.BRANCH || isFreePeriod(start, now);
    }

    /**
     * Γιατί το κατάστημα δεν μπορεί να δηλώσει τη νέα κατάσταση ή null αν μπορεί.
     *
     * Οι μόνες διαδρομές είναι CONFIRMED -> ARRIVED -> COMPLETED και CONFIRMED -> NO_SHOW. Η
     * ακύρωση έχει δική της μέθοδο, γιατί την κάνει και ο πελάτης.
     */
    public static BookingError findStatusError(BookingStatus current, BookingStatus next,
                                               LocalDateTime start, LocalDateTime now) {
        if (next == BookingStatus.COMPLETED && current == BookingStatus.CONFIRMED) {
            return BookingError.NOT_ARRIVED;
        }
        if (next == BookingStatus.COMPLETED && current == BookingStatus.ARRIVED) {
            return null;
        }
        if (next == BookingStatus.ARRIVED && current == BookingStatus.CONFIRMED) {
            boolean earlierDay = now.toLocalDate().isBefore(start.toLocalDate());
            return earlierDay ? BookingError.TOO_EARLY : null;
        }
        if (next == BookingStatus.NO_SHOW && current == BookingStatus.CONFIRMED) {
            return now.isBefore(start) ? BookingError.TOO_EARLY : null;
        }
        return BookingError.NOT_ACTIVE;
    }
}
