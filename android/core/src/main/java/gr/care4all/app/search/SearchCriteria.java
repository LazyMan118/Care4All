package gr.care4all.app.search;

import java.io.Serializable;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Set;

import gr.care4all.app.data.model.Branch;

/**
 * Όλα όσα ζητά ο πελάτης σε μία αναζήτηση.
 *
 * Είναι Serializable, ώστε να μπαίνει ολόκληρο σε ένα Intent. Είναι επίσης αμετάβλητο (immutable):
 * κάθε μέθοδος with... επιστρέφει νέο αντίγραφο με μία αλλαγή. Έτσι καμία οθόνη δεν μπορεί να
 * αλλάξει κατά λάθος τα κριτήρια μιας άλλης.
 */
public class SearchCriteria implements Serializable {

    private static final long serialVersionUID = 1L;

    private static final LocalTime DAY_START = LocalTime.MIDNIGHT;
    private static final LocalTime DAY_END = LocalTime.of(23, 59);
    /** Πόσες ημέρες μπροστά ψάχνουμε μια ημέρα που το κατάστημα είναι ανοιχτό. */
    private static final int OPEN_DAY_LIMIT = 14;

    private final LinkedHashSet<Integer> serviceIds;
    private final LocalDate date;
    private final LocalTime startTime;
    private final LocalTime endTime;
    private final int maxCostCents;
    private final int radiusMeters;
    private final SearchOrigin origin;
    private final SortOption sortOption;

    public SearchCriteria(Set<Integer> serviceIds, LocalDate date, LocalTime startTime,
                          LocalTime endTime, int maxCostCents, int radiusMeters,
                          SearchOrigin origin, SortOption sortOption) {
        this.serviceIds = new LinkedHashSet<>(serviceIds);
        this.date = date;
        this.startTime = startTime;
        this.endTime = endTime;
        this.maxCostCents = maxCostCents;
        this.radiusMeters = radiusMeters;
        this.origin = origin;
        this.sortOption = sortOption;
    }

    /** Αρχικές τιμές: επόμενη εργάσιμη ημέρα, 17:00–19:00, έως 25 €, σε ακτίνα 3 km. */
    public static SearchCriteria createDefault(LocalDate today) {
        LocalDate date = today.plusDays(1);
        if (date.getDayOfWeek() == DayOfWeek.SUNDAY) {
            date = date.plusDays(1);
        }
        return new SearchCriteria(Collections.emptySet(), date, LocalTime.of(17, 0),
                LocalTime.of(19, 0), 2500, 3000, SearchOrigin.DEFAULT, SortOption.LOWEST_PRICE);
    }

    /**
     * Για όποιον διάλεξε πρώτα το κατάστημα. Δεν έχει ζητήσει ακόμη υπηρεσία ή ώρα, άρα ξεκινά
     * από ολόκληρη την πρώτη ημέρα, από αύριο και μετά, που το κατάστημα είναι ανοιχτό.
     */
    public static SearchCriteria createForBranch(Branch branch, LocalDate today) {
        LocalDate date = today.plusDays(1);
        for (int i = 0; i < OPEN_DAY_LIMIT && branch.getOpeningHours(date).isEmpty(); i++) {
            date = date.plusDays(1);
        }
        return createDefault(today).withDate(date).withWholeDay();
    }

    public Set<Integer> getServiceIds() {
        return Collections.unmodifiableSet(serviceIds);
    }

    public LocalDate getDate() {
        return date;
    }

    public LocalTime getStartTime() {
        return startTime;
    }

    public LocalTime getEndTime() {
        return endTime;
    }

    public int getMaxCostCents() {
        return maxCostCents;
    }

    public int getRadiusMeters() {
        return radiusMeters;
    }

    public SearchOrigin getOrigin() {
        return origin;
    }

    public SortOption getSortOption() {
        return sortOption;
    }

    public SearchCriteria withServiceIds(Set<Integer> newServiceIds) {
        return new SearchCriteria(newServiceIds, date, startTime, endTime,
                maxCostCents, radiusMeters, origin, sortOption);
    }

    public SearchCriteria withDate(LocalDate newDate) {
        return new SearchCriteria(serviceIds, newDate, startTime, endTime,
                maxCostCents, radiusMeters, origin, sortOption);
    }

    public SearchCriteria withStartTime(LocalTime newStartTime) {
        return new SearchCriteria(serviceIds, date, newStartTime, endTime,
                maxCostCents, radiusMeters, origin, sortOption);
    }

    public SearchCriteria withEndTime(LocalTime newEndTime) {
        return new SearchCriteria(serviceIds, date, startTime, newEndTime,
                maxCostCents, radiusMeters, origin, sortOption);
    }

    /** Χωρίς προτίμηση ώρας. Τα πραγματικά όρια τα βάζει το ωράριο του καταστήματος. */
    public SearchCriteria withWholeDay() {
        return withStartTime(DAY_START).withEndTime(DAY_END);
    }

    public boolean isWholeDay() {
        return startTime.equals(DAY_START) && endTime.equals(DAY_END);
    }

    public SearchCriteria withMaxCostCents(int newMaxCostCents) {
        return new SearchCriteria(serviceIds, date, startTime, endTime,
                newMaxCostCents, radiusMeters, origin, sortOption);
    }

    public SearchCriteria withRadiusMeters(int newRadiusMeters) {
        return new SearchCriteria(serviceIds, date, startTime, endTime,
                maxCostCents, newRadiusMeters, origin, sortOption);
    }

    public SearchCriteria withOrigin(SearchOrigin newOrigin) {
        return new SearchCriteria(serviceIds, date, startTime, endTime,
                maxCostCents, radiusMeters, newOrigin, sortOption);
    }

    public SearchCriteria withSortOption(SortOption newSortOption) {
        return new SearchCriteria(serviceIds, date, startTime, endTime,
                maxCostCents, radiusMeters, origin, newSortOption);
    }
}
