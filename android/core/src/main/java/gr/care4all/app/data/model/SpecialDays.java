package gr.care4all.app.data.model;

import java.time.LocalDate;
import java.util.List;

/** Μία ή περισσότερες συνεχόμενες ημέρες με το ίδιο ειδικό ωράριο, π.χ. κλειστά 1 έως 6 Ιαν. */
public class SpecialDays {

    private final LocalDate first;
    private final LocalDate last;
    private final List<TimeRange> hours;

    SpecialDays(LocalDate first, LocalDate last, List<TimeRange> hours) {
        this.first = first;
        this.last = last;
        this.hours = hours;
    }

    public LocalDate getFirst() {
        return first;
    }

    /** Ίδια με την πρώτη όταν πρόκειται για μία μόνο ημέρα. */
    public LocalDate getLast() {
        return last;
    }

    /** Κενή λίστα σημαίνει ότι το κατάστημα είναι κλειστό. */
    public List<TimeRange> getHours() {
        return hours;
    }
}
