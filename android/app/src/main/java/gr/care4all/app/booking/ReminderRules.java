package gr.care4all.app.booking;

import java.time.LocalDateTime;

import gr.care4all.app.data.model.BookingStatus;

/** Πότε και για ποιες κρατήσεις στέλνεται υπενθύμιση. Απλή Java, ελέγχεται με unit tests. */
public final class ReminderRules {

    /** Μία ώρα νωρίτερα από το όριο των 2 ωρών, ώστε να προλαβαίνει κανείς να αλλάξει γνώμη. */
    public static final int HOURS_BEFORE = 3;

    private ReminderRules() {
    }

    public static LocalDateTime timeFor(LocalDateTime start) {
        return start.minusHours(HOURS_BEFORE);
    }

    /** Ελέγχεται ξανά τη στιγμή της υπενθύμισης, γιατί στο μεταξύ μπορεί να άλλαξε η κράτηση. */
    public static boolean isUseful(BookingStatus status, LocalDateTime start, LocalDateTime now) {
        return status == BookingStatus.CONFIRMED && now.isBefore(start);
    }
}
