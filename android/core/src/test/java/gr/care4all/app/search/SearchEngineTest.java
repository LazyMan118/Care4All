package gr.care4all.app.search;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static gr.care4all.app.testing.TestBranches.BEARD;
import static gr.care4all.app.testing.TestBranches.HAIRCUT;
import static gr.care4all.app.testing.TestBranches.TUESDAY;
import static gr.care4all.app.testing.TestBranches.bookedBy;
import static gr.care4all.app.testing.TestBranches.bothServices;
import static gr.care4all.app.testing.TestBranches.branch;
import static gr.care4all.app.testing.TestBranches.busy;
import static gr.care4all.app.testing.TestBranches.employee;
import static gr.care4all.app.testing.TestBranches.freeFrom;
import static gr.care4all.app.testing.TestBranches.noBookings;
import static gr.care4all.app.testing.TestBranches.patrasSearch;
import static gr.care4all.app.testing.TestBranches.range;
import static gr.care4all.app.testing.TestBranches.service;
import static gr.care4all.app.testing.TestBranches.services;

import org.junit.Test;

import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import gr.care4all.app.catalog.SampleData;
import gr.care4all.app.data.model.Branch;

/**
 * Τα πρώτα tests είναι οι δοκιμές αποδοχής πάνω στα δεδομένα της Πάτρας. Τα υπόλοιπα φτιάχνουν
 * δικά τους μικρά καταστήματα, ώστε να αποδεικνύουν ότι ισχύει ο κανόνας και όχι μόνο το παράδειγμα.
 */
public class SearchEngineTest {

    private final SearchEngine engine = new SearchEngine();

    // ----- Δοκιμές αποδοχής -----

    @Test
    public void upTo25Euros_findsStoaAndThenSkala() {
        SearchOutcome outcome = searchPatras(patrasSearch());

        assertEquals(Arrays.asList("Στοά Barber", "Σκάλα Barber"), names(outcome));
        SearchResult stoa = outcome.getResults().get(0);
        assertEquals(2100, stoa.getTotalPriceCents());
        assertEquals(LocalTime.of(18, 0), stoa.getStartTime());
        assertEquals(LocalTime.of(18, 40), stoa.getEndTime());
        SearchResult skala = outcome.getResults().get(1);
        assertEquals(2300, skala.getTotalPriceCents());
        assertEquals(LocalTime.of(17, 30), skala.getStartTime());
        assertEquals(LocalTime.of(18, 5), skala.getEndTime());
    }

    @Test
    public void upTo25Euros_fiveBranchesOfferBothServices() {
        assertEquals(5, searchPatras(patrasSearch()).getCandidateCount());
    }

    @Test
    public void upTo22Euros_findsOnlyStoa() {
        SearchOutcome outcome = searchPatras(
                patrasSearch().withMaxCostCents(2200));
        assertEquals(Collections.singletonList("Στοά Barber"), names(outcome));
    }

    @Test
    public void upTo20Euros_findsNothing() {
        SearchOutcome outcome = searchPatras(
                patrasSearch().withMaxCostCents(2000));
        assertTrue(outcome.getResults().isEmpty());
    }

    @Test
    public void servicesOfDifferentBranches_areNotCombined() {
        // Ίδια επιχείρηση (5), ίδια θέση, άφθονος χρόνος: λείπει μόνο το κοινό κατάστημα.
        Branch haircutOnly = branch(1, 5, services(service(HAIRCUT, 1000, 20)),
                employee(1, freeFrom("09:00", "21:00"), HAIRCUT));
        Branch beardOnly = branch(2, 5, services(service(BEARD, 500, 10)),
                employee(1, freeFrom("09:00", "21:00"), BEARD));

        SearchOutcome outcome = engine.search(
                Arrays.asList(haircutOnly, beardOnly), patrasSearch(), noBookings());

        assertTrue(outcome.getResults().isEmpty());
        assertEquals(0, outcome.getCandidateCount());
    }

    @Test
    public void branchWithoutEnoughContinuousTime_isExcluded() {
        // Δύο κενά των 25 λεπτών έχουν άθροισμα 50, αλλά η επίσκεψη θέλει 30 συνεχόμενα.
        Branch shortGaps = branch(1, 1, bothServices(),
                employee(1, Arrays.asList(range("17:00", "17:25"), range("18:00", "18:25")), HAIRCUT, BEARD));

        SearchOutcome outcome = search(shortGaps, patrasSearch());

        assertTrue(outcome.getResults().isEmpty());
        assertEquals(1, outcome.getCandidateCount());
    }

    // ----- Χρόνος -----

    @Test
    public void visitEndingExactlyAtTheLimit_isAccepted() {
        Branch branch = branch(1, 1, bothServices(),
                employee(1, freeFrom("18:30", "21:00"), HAIRCUT, BEARD));
        SearchResult result = search(branch, patrasSearch()).getResults().get(0);
        assertEquals(LocalTime.of(18, 30), result.getStartTime());
        assertEquals(LocalTime.of(19, 0), result.getEndTime());
    }

    @Test
    public void visitEndingFiveMinutesLate_isExcluded() {
        Branch branch = branch(1, 1, bothServices(),
                employee(1, freeFrom("18:35", "21:00"), HAIRCUT, BEARD));
        assertTrue(search(branch, patrasSearch()).getResults().isEmpty());
    }

    @Test
    public void startTime_isRoundedUpToFiveMinutes() {
        Branch branch = branch(1, 1, bothServices(),
                employee(1, freeFrom("09:00", "21:00"), HAIRCUT, BEARD));
        SearchOutcome outcome = search(branch, patrasSearch().withStartTime(LocalTime.of(17, 2)));
        assertEquals(LocalTime.of(17, 5), outcome.getResults().get(0).getStartTime());
    }

    @Test
    public void searchUntilEndOfDay_doesNotContinueToNextDay() {
        Branch branch = branch(1, 1, bothServices(),
                employee(1, freeFrom("23:45", "23:59"), HAIRCUT, BEARD));
        SearchCriteria criteria = patrasSearch()
                .withStartTime(LocalTime.of(23, 30)).withEndTime(LocalTime.of(23, 59));
        assertTrue(search(branch, criteria).getResults().isEmpty());
    }

    @Test
    public void sunday_hasNoResults() {
        SearchOutcome outcome = searchPatras(
                patrasSearch().withDate(TUESDAY.minusDays(2)));
        assertTrue(outcome.getResults().isEmpty());
    }

    // ----- Προσωπικό -----

    @Test
    public void twoEmployees_canShareTheVisitInAnyOrder() {
        // Μόνο με τη σειρά «γένια 17:00–17:10, κούρεμα 17:10–17:30» γίνεται η επίσκεψη.
        Branch branch = branch(1, 1, bothServices(),
                employee(1, freeFrom("17:10", "17:30"), HAIRCUT),
                employee(2, freeFrom("17:00", "17:10"), BEARD));
        SearchOutcome outcome = search(branch, patrasSearch());
        assertEquals(LocalTime.of(17, 0), outcome.getResults().get(0).getStartTime());
    }

    @Test
    public void employeeWithoutTheSkill_isNotUsed() {
        Branch branch = branch(1, 1, bothServices(),
                employee(1, freeFrom("09:00", "21:00"), HAIRCUT));
        assertTrue(search(branch, patrasSearch()).getResults().isEmpty());
    }

    // ----- Κόστος, απόσταση, ταξινόμηση -----

    @Test
    public void costEqualToTheLimit_isAccepted() {
        SearchOutcome outcome = searchPatras(
                patrasSearch().withMaxCostCents(2100));
        assertEquals(Collections.singletonList("Στοά Barber"), names(outcome));
    }

    @Test
    public void largerRadius_addsRio() {
        SearchOutcome outcome = searchPatras(
                patrasSearch().withRadiusMeters(8000));
        assertEquals(Arrays.asList("Ρίο Barber", "Στοά Barber", "Σκάλα Barber"), names(outcome));
    }

    @Test
    public void sortByTime_putsSkalaFirst() {
        SearchOutcome outcome = searchPatras(
                patrasSearch().withSortOption(SortOption.EARLIEST_TIME));
        assertEquals(Arrays.asList("Σκάλα Barber", "Στοά Barber"), names(outcome));
    }

    @Test
    public void sortByDistance_putsRioLast() {
        SearchOutcome outcome = searchPatras(
                patrasSearch().withRadiusMeters(8000).withSortOption(SortOption.SHORTEST_DISTANCE));
        assertEquals(Arrays.asList("Στοά Barber", "Σκάλα Barber", "Ρίο Barber"), names(outcome));
    }

    // ----- Κρατήσεις -----

    @Test
    public void bookingOfTheOnlyEmployee_movesStoaToTheNextFreeTime() {
        // Ο Ανδρέας (1) της Στοάς έχει ήδη ραντεβού στις 18:00 – 18:40 και τελειώνει στις 20:00.
        SearchOutcome until19 = engine.search(SampleData.createBranches(), patrasSearch(),
                bookedBy(busy(1, TUESDAY, "18:00", "18:40")));
        assertEquals(Collections.singletonList("Σκάλα Barber"), names(until19));

        SearchOutcome until20 = engine.search(SampleData.createBranches(),
                patrasSearch().withEndTime(LocalTime.of(20, 0)),
                bookedBy(busy(1, TUESDAY, "18:00", "18:40")));
        assertEquals(LocalTime.of(18, 40), until20.getResults().get(0).getStartTime());
    }

    // ----- Βοηθητικές μέθοδοι -----

    private SearchOutcome searchPatras(SearchCriteria criteria) {
        return engine.search(SampleData.createBranches(), criteria, noBookings());
    }

    private SearchOutcome search(Branch branch, SearchCriteria criteria) {
        return engine.search(Collections.singletonList(branch), criteria, noBookings());
    }

    private static List<String> names(SearchOutcome outcome) {
        List<String> names = new ArrayList<>();
        for (SearchResult result : outcome.getResults()) {
            names.add(result.getBranch().getName());
        }
        return names;
    }
}
