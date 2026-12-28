package gr.care4all.app.search;

import java.time.LocalDateTime;
import java.util.Objects;

/**
 * Διάστημα που μια κράτηση έχει δεσμεύσει σε έναν επαγγελματία.
 *
 * Έχει πλήρη ημερομηνία, άρα η κράτηση μιας Τρίτης δεν επηρεάζει τις επόμενες Τρίτες. Δεν λέει ποια
 * κράτηση είναι ή ποιος την έκανε, γιατί τη διαθεσιμότητα τη βλέπει οποιοσδήποτε.
 */
public final class BusyTime {

    private final int employeeId;
    private final LocalDateTime start;
    private final LocalDateTime end;

    public BusyTime(int employeeId, LocalDateTime start, LocalDateTime end) {
        this.employeeId = employeeId;
        this.start = start;
        this.end = end;
    }

    public int getEmployeeId() {
        return employeeId;
    }

    public LocalDateTime getStart() {
        return start;
    }

    public LocalDateTime getEnd() {
        return end;
    }

    /** Διαστήματα που απλώς ακουμπούν (το ένα τελειώνει όταν αρχίζει το άλλο) δεν συγκρούονται. */
    public boolean overlaps(LocalDateTime otherStart, LocalDateTime otherEnd) {
        return start.isBefore(otherEnd) && otherStart.isBefore(end);
    }

    /** Ίδιος επαγγελματίας και ίδιες ώρες. Δύο διαφορετικές κρατήσεις δεν μπορούν να συμπίπτουν. */
    @Override
    public boolean equals(Object other) {
        if (!(other instanceof BusyTime)) {
            return false;
        }
        BusyTime busy = (BusyTime) other;
        return employeeId == busy.employeeId && start.equals(busy.start) && end.equals(busy.end);
    }

    @Override
    public int hashCode() {
        return Objects.hash(employeeId, start, end);
    }
}
