package gr.care4all.app.data.model;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static gr.care4all.app.testing.TestBranches.range;

import org.junit.Test;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Collections;
import java.util.List;

/** Το εβδομαδιαίο πρότυπο και οι ημερομηνίες που διαφέρουν, όπως στο παράδειγμα της αναφοράς. */
public class WorkingHoursTest {

    private static final LocalDate NEW_YEARS_EVE = LocalDate.of(2026, 12, 31);
    private static final LocalDate NEW_YEAR = LocalDate.of(2027, 1, 1);

    /** Πέμπτη και Παρασκευή 10:00 – 20:00. Παραμονή έως τις 16:00, Πρωτοχρονιά κλειστά. */
    private final WorkingHours hours = WorkingHours.empty()
            .withDay(DayOfWeek.THURSDAY, range("10:00", "20:00"))
            .withDay(DayOfWeek.FRIDAY, range("10:00", "20:00"))
            .withDate(NEW_YEARS_EVE, range("09:00", "16:00"))
            .withDate(NEW_YEAR);

    @Test
    public void specialDate_replacesTheWeek() {
        assertTrue(contains(NEW_YEARS_EVE, "09:00", "09:30"));
        assertFalse(contains(NEW_YEARS_EVE, "17:00", "17:30"));
        assertTrue(hours.on(NEW_YEAR).isEmpty());
        assertTrue(hours.isException(NEW_YEAR));
    }

    @Test
    public void specialDate_doesNotAffectTheSameWeekdayOfOtherWeeks() {
        assertFalse(contains(NEW_YEARS_EVE.plusWeeks(1), "09:00", "09:30"));
        assertTrue(contains(NEW_YEARS_EVE.plusWeeks(1), "17:00", "17:30"));
        assertTrue(contains(NEW_YEAR.plusWeeks(1), "10:00", "20:00"));
        assertFalse(hours.isException(NEW_YEAR.plusWeeks(1)));
    }

    /** Ο κατάλογος μοιράζεται σε πολλές οθόνες, άρα καμία αλλαγή δεν πειράζει το αρχικό. */
    @Test
    public void everyChange_givesANewCopy() {
        WorkingHours changed = hours.withDay(DayOfWeek.THURSDAY).withDate(NEW_YEAR,
                range("12:00", "14:00"));
        assertEquals(1, changed.on(NEW_YEAR).size());
        assertTrue(hours.on(NEW_YEAR).isEmpty());
        assertEquals(1, hours.on(DayOfWeek.THURSDAY).size());
    }

    /** Το κατάστημα ανοίγει Δευτέρα έως Παρασκευή. Κλείνει για διακοπές 1 έως 6 Ιανουαρίου. */
    @Test
    public void specialDays_joinTheSameHours() {
        WorkingHours shop = hours.withDay(DayOfWeek.MONDAY, range("10:00", "20:00"))
                .withDay(DayOfWeek.TUESDAY, range("10:00", "20:00"))
                .withDay(DayOfWeek.WEDNESDAY, range("10:00", "20:00"))
                .withDate(NEW_YEAR.plusDays(3))
                .withDate(NEW_YEAR.plusDays(4))
                .withDate(NEW_YEAR.plusDays(5));
        List<SpecialDays> days = shop.findSpecialDays(
                NEW_YEARS_EVE.minusDays(4), NEW_YEARS_EVE.plusDays(20));
        assertEquals(2, days.size());
        assertEquals(NEW_YEARS_EVE, days.get(0).getFirst());
        assertEquals(NEW_YEARS_EVE, days.get(0).getLast());
        assertEquals(Collections.singletonList(range("09:00", "16:00")), days.get(0).getHours());
        assertEquals(NEW_YEAR, days.get(1).getFirst());
        assertEquals(NEW_YEAR.plusDays(5), days.get(1).getLast());
        assertTrue(days.get(1).getHours().isEmpty());
    }

    /** Αργία σε ημέρα που είναι πάντα κλειστά, ή με τις ώρες που ισχύουν πάντα, δεν αλλάζει κάτι. */
    @Test
    public void specialDays_skipWhatIsTheSameAsEveryWeek() {
        LocalDate sunday = LocalDate.of(2027, 1, 10);
        WorkingHours shop = hours.withDate(sunday)
                .withDate(sunday.plusDays(4), range("10:00", "20:00"));
        assertTrue(shop.findSpecialDays(sunday, sunday.plusDays(7)).isEmpty());
    }

    private boolean contains(LocalDate date, String start, String end) {
        return hours.contains(date, LocalTime.parse(start), LocalTime.parse(end));
    }
}
