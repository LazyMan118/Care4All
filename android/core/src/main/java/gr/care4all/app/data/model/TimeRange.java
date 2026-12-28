package gr.care4all.app.data.model;

import java.time.LocalTime;
import java.util.Objects;

/** Χρονικό διάστημα μέσα στην ίδια ημέρα, π.χ. 17:30 – 21:00. */
public class TimeRange {

    private final LocalTime start;
    private final LocalTime end;

    public TimeRange(LocalTime start, LocalTime end) {
        if (!start.isBefore(end)) {
            throw new IllegalArgumentException("Η έναρξη πρέπει να είναι πριν από τη λήξη");
        }
        this.start = start;
        this.end = end;
    }

    public LocalTime getStart() {
        return start;
    }

    public LocalTime getEnd() {
        return end;
    }

    /**
     * Αν το [otherStart, otherEnd] χωρά ολόκληρο εδώ. Η λήξη ακριβώς στο όριο επιτρέπεται. Ένα
     * διάστημα που περνά τα μεσάνυχτα (23:50 – 00:10) δεν χωρά πουθενά.
     */
    public boolean contains(LocalTime otherStart, LocalTime otherEnd) {
        return otherStart.isBefore(otherEnd)
                && !otherStart.isBefore(start) && !otherEnd.isAfter(end);
    }

    /** Δύο διαστήματα είναι ίσα όταν έχουν τις ίδιες ώρες, ακόμη κι αν είναι άλλα αντικείμενα. */
    @Override
    public boolean equals(Object other) {
        return other instanceof TimeRange
                && start.equals(((TimeRange) other).start) && end.equals(((TimeRange) other).end);
    }

    @Override
    public int hashCode() {
        return Objects.hash(start, end);
    }
}
