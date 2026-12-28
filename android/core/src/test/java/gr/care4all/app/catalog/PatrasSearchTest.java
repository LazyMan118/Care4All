package gr.care4all.app.catalog;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static gr.care4all.app.testing.TestBranches.SUNDAY_MORNING;
import static gr.care4all.app.testing.TestBranches.TUESDAY;
import static gr.care4all.app.testing.TestBranches.patrasSearch;

import org.junit.Test;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import gr.care4all.app.data.model.Branch;
import gr.care4all.app.data.model.Employee;
import gr.care4all.app.data.model.Service;
import gr.care4all.app.search.Availability;
import gr.care4all.app.search.BusyTime;
import gr.care4all.app.search.SearchCriteria;
import gr.care4all.app.search.SearchEngine;
import gr.care4all.app.search.SearchOrigin;
import gr.care4all.app.search.SearchOutcome;
import gr.care4all.app.search.SearchResult;
import gr.care4all.app.search.SortOption;
import gr.care4all.app.search.VisitPlanner;

/** Η αναζήτηση πάνω στον εμπλουτισμένο κατάλογο, με τα τηλεφωνικά ραντεβού του. */
public class PatrasSearchTest {

    private static final int FULL_BRANCH = 16;

    private final CatalogData catalog = CatalogData.load(CatalogChoice.PATRAS);
    private final List<Branch> branches = catalog.getPublishedBranches();
    private final List<BusyTime> appointments =
            catalog.createPhoneAppointments(SUNDAY_MORNING.toLocalDate());
    private final Availability availability = new Availability(SUNDAY_MORNING, appointments);
    private final SearchEngine engine = new SearchEngine();

    // ----- Το σενάριο της αναφοράς -----

    /** Τα 33 νέα καταστήματα δεν αλλάζουν τίποτα στο παράδειγμα: 2/5, 1/5 και 0/5. */
    @Test
    public void scenarioOfTheReport_hasTheSameResults() {
        SearchOutcome upTo25 = engine.search(branches, patrasSearch(), availability);
        assertEquals(Arrays.asList("Στοά Barber 2100 18:00–18:40", "Σκάλα Barber 2300 17:30–18:05"),
                describe(upTo25));
        assertEquals(5, upTo25.getCandidateCount());

        SearchOutcome upTo22 = engine.search(
                branches, patrasSearch().withMaxCostCents(2200), availability);
        assertEquals(Collections.singletonList("Στοά Barber 2100 18:00–18:40"), describe(upTo22));
        assertEquals(5, upTo22.getCandidateCount());

        SearchOutcome upTo20 = engine.search(
                branches, patrasSearch().withMaxCostCents(2000), availability);
        assertTrue(upTo20.getResults().isEmpty());
        assertEquals(5, upTo20.getCandidateCount());
    }

    // ----- Τηλεφωνικά ραντεβού -----

    @Test
    public void appointments_areAlwaysTheSame() {
        assertEquals(appointments, CatalogData.load(CatalogChoice.PATRAS)
                .createPhoneAppointments(SUNDAY_MORNING.toLocalDate()));
        // Την επόμενη ημέρα προστίθεται μία ημέρα στο τέλος και οι υπόλοιπες μένουν ίδιες.
        List<BusyTime> tomorrow = catalog.createPhoneAppointments(
                SUNDAY_MORNING.toLocalDate().plusDays(1));
        assertTrue(tomorrow.containsAll(on(TUESDAY)));
    }

    @Test
    public void appointments_fitInTheScheduleOfTheirEmployee() {
        assertFalse(appointments.isEmpty());
        for (BusyTime busy : appointments) {
            LocalDate date = busy.getStart().toLocalDate();
            assertTrue(employee(busy.getEmployeeId()).worksDuring(date,
                    busy.getStart().toLocalTime(), busy.getEnd().toLocalTime()));
            for (BusyTime other : appointments) {
                assertTrue(busy == other || busy.getEmployeeId() != other.getEmployeeId()
                        || !busy.overlaps(other.getStart(), other.getEnd()));
            }
        }
    }

    @Test
    public void fullBranch_hasNoTimeLeftWhileOthersDo() {
        Branch full = branch(FULL_BRANCH);
        SearchCriteria wholeDay = patrasSearch()
                .withStartTime(LocalTime.of(8, 0)).withEndTime(LocalTime.of(22, 0));
        VisitPlanner planner = new VisitPlanner();
        assertTrue(planner.findPlans(full, wholeDay, null, availability).isEmpty());
        assertFalse("Χωρίς τα τηλεφωνικά ραντεβού έχει", planner.findPlans(full, wholeDay, null,
                new Availability(SUNDAY_MORNING, Collections.emptyList())).isEmpty());
    }

    /** Για κάθε υπηρεσία υπάρχει ελεύθερη ώρα κάπου στην Πάτρα μέσα στις επόμενες ημέρες. */
    @Test
    public void everyService_canBeBookedSoon() {
        for (Service service : catalog.getServices()) {
            boolean found = false;
            for (int day = 1; day <= 7 && !found; day++) {
                found = !engine.search(branches, anywhere(service.getId(),
                        SUNDAY_MORNING.toLocalDate().plusDays(day)), availability)
                        .getResults().isEmpty();
            }
            assertTrue(service.getName(), found);
        }
    }

    // ----- Ταχύτητα -----

    /**
     * Όλος ο κατάλογος, όλη η πόλη, όλη η ημέρα: 392 αναζητήσεις. Το όριο είναι χαλαρό, ώστε να
     * μην αποτυγχάνει σε αργό υπολογιστή. Θα το ξεπερνούσε μόνο ένας πραγματικά κακός αλγόριθμος.
     */
    @Test
    public void searchesInTheLargeCatalogue_areFast() {
        long started = System.nanoTime();
        int searches = 0;
        for (int day = 1; day <= 7; day++) {
            for (Service service : catalog.getServices()) {
                engine.search(branches, anywhere(service.getId(),
                        SUNDAY_MORNING.toLocalDate().plusDays(day)), availability);
                searches++;
            }
        }
        long averageMicros = (System.nanoTime() - started) / 1000 / searches;
        System.out.println(searches + " αναζητήσεις σε " + branches.size() + " καταστήματα, "
                + appointments.size() + " ραντεβού: " + averageMicros + " μs η καθεμία");
        assertTrue(averageMicros + " μs", averageMicros < 20_000);
    }

    // ----- Βοηθητικές μέθοδοι -----

    private static SearchCriteria anywhere(int serviceId, LocalDate date) {
        return new SearchCriteria(Collections.singleton(serviceId), date, LocalTime.of(8, 0),
                LocalTime.of(22, 0), 20_000, 15_000, SearchOrigin.DEFAULT,
                SortOption.LOWEST_PRICE);
    }

    private List<BusyTime> on(LocalDate date) {
        List<BusyTime> found = new ArrayList<>();
        for (BusyTime busy : appointments) {
            if (busy.getStart().toLocalDate().equals(date)) {
                found.add(busy);
            }
        }
        return found;
    }

    private static List<String> describe(SearchOutcome outcome) {
        List<String> lines = new ArrayList<>();
        for (SearchResult result : outcome.getResults()) {
            lines.add(result.getBranch().getName() + " " + result.getTotalPriceCents() + " "
                    + result.getStartTime() + "–" + result.getEndTime());
        }
        return lines;
    }

    private Branch branch(int id) {
        for (Branch branch : branches) {
            if (branch.getId() == id) {
                return branch;
            }
        }
        throw new AssertionError(id);
    }

    private Employee employee(int id) {
        for (Branch branch : branches) {
            if (branch.findEmployee(id) != null) {
                return branch.findEmployee(id);
            }
        }
        throw new AssertionError(id);
    }
}
