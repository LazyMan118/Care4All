package gr.care4all.app.data.model;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Το ωράριο ενός καταστήματος ή το πρόγραμμα ενός επαγγελματία: ένα πρότυπο εβδομάδας και όσες
 * ημερομηνίες διαφέρουν από αυτό, π.χ. αργία, μειωμένο ωράριο παραμονής ή άδεια.
 *
 * Εδώ δεν υπάρχουν κρατήσεις. Κάθε αλλαγή δίνει νέο αντίγραφο, άρα το ίδιο αντικείμενο μπορεί να
 * το διαβάζουν πολλά νήματα.
 */
public class WorkingHours {

    private final Map<DayOfWeek, List<TimeRange>> rangesByDay;
    private final Map<LocalDate, List<TimeRange>> rangesByDate;

    private WorkingHours(Map<DayOfWeek, List<TimeRange>> rangesByDay,
                         Map<LocalDate, List<TimeRange>> rangesByDate) {
        this.rangesByDay = rangesByDay;
        this.rangesByDate = rangesByDate;
    }

    /** Εβδομάδα χωρίς καμία ώρα. Συμπληρώνεται με τη {@link #withDay}. */
    public static WorkingHours empty() {
        return new WorkingHours(Collections.emptyMap(), Collections.emptyMap());
    }

    /** Νέο αντίγραφο όπου αλλάζουν μόνο οι ώρες αυτής της ημέρας της εβδομάδας. */
    public WorkingHours withDay(DayOfWeek day, TimeRange... ranges) {
        Map<DayOfWeek, List<TimeRange>> copy = new EnumMap<>(DayOfWeek.class);
        copy.putAll(rangesByDay);
        copy.put(day, Arrays.asList(ranges));
        return new WorkingHours(copy, rangesByDate);
    }

    /** Νέο αντίγραφο με άλλες ώρες για μία μόνο ημερομηνία. Χωρίς ώρες σημαίνει κλειστά ή άδεια. */
    public WorkingHours withDate(LocalDate date, TimeRange... ranges) {
        Map<LocalDate, List<TimeRange>> copy = new TreeMap<>(rangesByDate);
        copy.put(date, Arrays.asList(ranges));
        return new WorkingHours(rangesByDay, copy);
    }

    /** Παίρνει και τις εξαιρέσεις του άλλου. Όπου έχει ήδη δική του, κρατά αυτήν. */
    public WorkingHours withExceptionsOf(WorkingHours other) {
        Map<LocalDate, List<TimeRange>> merged = new TreeMap<>(other.rangesByDate);
        merged.putAll(rangesByDate);
        return new WorkingHours(rangesByDay, merged);
    }

    /** Τα διαστήματα της ημερομηνίας ή κενή λίστα αν δεν υπάρχει κανένα. Προηγείται η εξαίρεση. */
    public List<TimeRange> on(LocalDate date) {
        return isException(date) ? rangesByDate.get(date) : on(date.getDayOfWeek());
    }

    /** Τα διαστήματα του εβδομαδιαίου προτύπου. */
    public List<TimeRange> on(DayOfWeek day) {
        return rangesByDay.getOrDefault(day, Collections.emptyList());
    }

    public boolean isException(LocalDate date) {
        return rangesByDate.containsKey(date);
    }

    /** Όσες ημερομηνίες διαφέρουν από την εβδομάδα, με τη σειρά τους. */
    public Map<LocalDate, List<TimeRange>> getExceptions() {
        return Collections.unmodifiableMap(rangesByDate);
    }

    /**
     * Οι αλλαγές του διαστήματος, όπως θα τις έγραφε το κατάστημα στην πόρτα του. Συνεχόμενες
     * ημέρες με τις ίδιες ώρες γίνονται μία γραμμή. Μέσα σε μια περίοδο διακοπών μετρούν και οι
     * Κυριακές, που είναι πάντα κλειστά. Μόνη της όμως μια Κυριακή δεν είναι αλλαγή.
     */
    public List<SpecialDays> findSpecialDays(LocalDate from, LocalDate to) {
        List<SpecialDays> found = new ArrayList<>();
        SpecialDays previous = null;
        for (LocalDate date = from; !date.isAfter(to); date = date.plusDays(1)) {
            List<TimeRange> hours = on(date);
            boolean continues = previous != null && previous.getHours().equals(hours)
                    && (isException(date) || hours.isEmpty());
            if (continues) {
                previous = new SpecialDays(previous.getFirst(), date, hours);
                found.set(found.size() - 1, previous);
            } else if (isException(date) && !hours.equals(on(date.getDayOfWeek()))) {
                previous = new SpecialDays(date, date, hours);
                found.add(previous);
            } else {
                previous = null;
            }
        }
        return found;
    }

    /** Αν το διάστημα χωρά ολόκληρο, χωρίς διακοπή, σε κάποιο διάστημα της ημέρας. */
    public boolean contains(LocalDate date, LocalTime start, LocalTime end) {
        for (TimeRange range : on(date)) {
            if (range.contains(start, end)) {
                return true;
            }
        }
        return false;
    }
}
