package gr.care4all.app.search;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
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

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import gr.care4all.app.data.model.Branch;
import gr.care4all.app.data.model.Employee;
import gr.care4all.app.data.model.WorkingHours;

/** Το συγκεκριμένο πρόγραμμα: ποιος κάνει τι και πότε, και πώς το επηρεάζουν οι κρατήσεις. */
public class VisitPlannerTest {

    private static final int NIKOS = 2;
    private static final int PETROS = 13;

    private final VisitPlanner planner = new VisitPlanner();

    /** Και οι δύο κάνουν τα πάντα. Ο Πέτρος ξεκινά μισή ώρα αργότερα. Η επίσκεψη κρατά 30 λεπτά. */
    private final Branch twoEmployees = branch(1, 1, bothServices(),
            employee(NIKOS, freeFrom("17:30", "19:00"), HAIRCUT, BEARD),
            employee(PETROS, freeFrom("18:00", "19:00"), HAIRCUT, BEARD));

    @Test
    public void plan_containsEmployeeTimesAndPriceOfEachService() {
        VisitPlan plan = planner.findFirstPlan(twoEmployees, patrasSearch(), noBookings());

        PlannedService haircut = plan.getServices().get(0);
        assertEquals(HAIRCUT, haircut.getServiceId());
        assertEquals(NIKOS, haircut.getEmployeeId());
        assertEquals(LocalTime.of(17, 30), haircut.getStart());
        assertEquals(LocalTime.of(17, 50), haircut.getEnd());
        assertEquals(1000, haircut.getPriceCents());
        PlannedService beard = plan.getServices().get(1);
        assertEquals(LocalTime.of(17, 50), beard.getStart());
        assertEquals(LocalTime.of(18, 0), beard.getEnd());
        assertEquals(1500, plan.getTotalPriceCents());
        assertEquals(30, plan.getDurationMinutes());
    }

    @Test
    public void allFeasibleStarts_areEveryFiveMinutes() {
        // Από 17:30 έως 18:30, γιατί η τελευταία επίσκεψη πρέπει να τελειώσει στις 19:00.
        List<LocalTime> starts = starts(planner.findPlans(
                twoEmployees, patrasSearch(), null, noBookings()));
        assertEquals(13, starts.size());
        assertEquals(LocalTime.of(17, 30), starts.get(0));
        assertEquals(LocalTime.of(17, 35), starts.get(1));
        assertEquals(LocalTime.of(18, 30), starts.get(12));
    }

    @Test
    public void requestedEmployee_doesAllServices() {
        List<VisitPlan> plans = planner.findPlans(
                twoEmployees, patrasSearch(), PETROS, noBookings());
        assertEquals(LocalTime.of(18, 0), plans.get(0).getStart());
        for (VisitPlan plan : plans) {
            for (PlannedService service : plan.getServices()) {
                assertEquals(PETROS, service.getEmployeeId());
            }
        }
    }

    @Test
    public void withoutPreference_differentEmployeesCanShareTheVisit() {
        Branch specialists = branch(1, 1, bothServices(),
                employee(1, freeFrom("17:00", "19:00"), HAIRCUT),
                employee(2, freeFrom("17:00", "19:00"), BEARD));

        VisitPlan plan = planner.findFirstPlan(specialists, patrasSearch(), noBookings());
        assertEquals(1, plan.getServices().get(0).getEmployeeId());
        assertEquals(2, plan.getServices().get(1).getEmployeeId());
        // Κανένας δεν μπορεί να τα κάνει όλα μόνος του.
        assertTrue(planner.findPlans(specialists, patrasSearch(), 1, noBookings()).isEmpty());
    }

    // ----- Κρατήσεις -----

    @Test
    public void bookingOfOneEmployee_doesNotBlockTheWholeBranch() {
        // Ο Νίκος είναι κλεισμένος όλο το απόγευμα. Μένει ο Πέτρος.
        VisitPlan plan = planner.findFirstPlan(twoEmployees, patrasSearch(),
                bookedBy(busy(NIKOS, TUESDAY, "17:30", "19:00")));
        assertEquals(LocalTime.of(18, 0), plan.getStart());
        assertEquals(PETROS, plan.getServices().get(0).getEmployeeId());
    }

    @Test
    public void visitCanStartExactlyWhenThePreviousOneEnds() {
        List<LocalTime> starts = starts(planner.findPlans(twoEmployees, patrasSearch(), NIKOS,
                bookedBy(busy(NIKOS, TUESDAY, "17:30", "18:00"))));
        assertEquals(LocalTime.of(18, 0), starts.get(0));
    }

    @Test
    public void visitCanEndExactlyWhenTheNextOneStarts() {
        List<LocalTime> starts = starts(planner.findPlans(twoEmployees, patrasSearch(), NIKOS,
                bookedBy(busy(NIKOS, TUESDAY, "18:00", "19:00"))));
        assertEquals(Collections.singletonList(LocalTime.of(17, 30)), starts);
    }

    @Test
    public void bookingOnOneTuesday_doesNotBlockTheNextTuesday() {
        Availability availability = bookedBy(busy(NIKOS, TUESDAY, "17:30", "19:00"));
        SearchCriteria nextWeek = patrasSearch().withDate(TUESDAY.plusWeeks(1));

        assertTrue(planner.findPlans(twoEmployees, patrasSearch(), NIKOS, availability).isEmpty());
        assertEquals(LocalTime.of(17, 30), planner.findPlans(
                twoEmployees, nextWeek, NIKOS, availability).get(0).getStart());
    }

    @Test
    public void ownBookingIsIgnoredWhenChangingTime() {
        BusyTime own = busy(NIKOS, TUESDAY, "17:30", "18:00");
        BusyTime other = busy(NIKOS, TUESDAY, "18:30", "19:00");

        List<LocalTime> starts = starts(planner.findPlans(twoEmployees, patrasSearch(), NIKOS,
                bookedBy(own, other).without(Collections.singletonList(own))));

        assertEquals(LocalTime.of(17, 30), starts.get(0));
        assertEquals(LocalTime.of(18, 0), starts.get(starts.size() - 1));
    }

    // ----- Αργίες και άδειες -----

    /** Η βάρδια του επαγγελματία δεν ανοίγει ένα κατάστημα που είναι κλειστό. */
    @Test
    public void closedBranch_acceptsNoVisits() {
        WorkingHours tuesdays = WorkingHours.empty()
                .withDay(DayOfWeek.TUESDAY, range("10:00", "20:00"));
        Employee nikos = employee(NIKOS, freeFrom("17:00", "19:00"), HAIRCUT, BEARD);
        Branch open = branch(1, 1, tuesdays, bothServices(), nikos);
        Branch closed = branch(1, 1, tuesdays.withDate(TUESDAY), bothServices(), nikos);
        Branch untilHalfPastFive = branch(1, 1,
                tuesdays.withDate(TUESDAY, range("09:00", "17:30")), bothServices(), nikos);

        VisitPlan plan = planner.findFirstPlan(open, patrasSearch(), noBookings());
        assertEquals(LocalTime.of(17, 0), plan.getStart());
        assertNull(planner.findFirstPlan(closed, patrasSearch(), noBookings()));
        assertFalse(planner.isStillPossible(plan, closed, noBookings()));
        assertEquals(Collections.singletonList(LocalTime.of(17, 0)), starts(planner.findPlans(
                untilHalfPastFive, patrasSearch(), null, noBookings())));
    }

    @Test
    public void employeeOnLeave_isReplacedByAColleague() {
        Employee nikos = twoEmployees.getEmployees().get(0);
        Branch withLeave = branch(1, 1, bothServices(),
                new Employee(NIKOS, "Νίκος Κ.", nikos.getServiceIds(),
                        nikos.getSchedule().withDate(TUESDAY)),
                twoEmployees.getEmployees().get(1));

        VisitPlan plan = planner.findFirstPlan(withLeave, patrasSearch(), noBookings());
        assertEquals(PETROS, plan.getServices().get(0).getEmployeeId());
        assertTrue(planner.findPlans(withLeave, patrasSearch(), NIKOS, noBookings()).isEmpty());
        // Η άδεια είναι για μία ημέρα.
        assertFalse(planner.findPlans(withLeave, patrasSearch().withDate(TUESDAY.plusWeeks(1)),
                NIKOS, noBookings()).isEmpty());
    }

    // ----- Παρελθόν -----

    @Test
    public void startTimesThatHavePassed_areNotOffered() {
        Availability at1745 = new Availability(TUESDAY.atTime(17, 45), Collections.emptyList());
        List<LocalTime> starts = starts(planner.findPlans(
                twoEmployees, patrasSearch(), NIKOS, at1745));
        // Ούτε το 17:45 προσφέρεται: η επίσκεψη θα είχε ήδη αρχίσει.
        assertEquals(LocalTime.of(17, 50), starts.get(0));
    }

    // ----- Επανέλεγχος πριν από την αποθήκευση -----

    @Test
    public void planIsRejected_whenItsTimeWasTakenMeanwhile() {
        VisitPlan plan = planner.findFirstPlan(twoEmployees, patrasSearch(), noBookings());

        assertTrue(planner.isStillPossible(plan, twoEmployees, noBookings()));
        assertFalse(planner.isStillPossible(plan, twoEmployees,
                bookedBy(busy(NIKOS, TUESDAY, "17:55", "18:15"))));
        // Ραντεβού άλλου επαγγελματία την ίδια ώρα δεν ενοχλεί.
        assertTrue(planner.isStillPossible(plan, twoEmployees,
                bookedBy(busy(PETROS, TUESDAY, "17:30", "19:00"))));
    }

    @Test
    public void planIsRejected_whenThePriceOrDurationChanged() {
        VisitPlan plan = planner.findFirstPlan(twoEmployees, patrasSearch(), noBookings());
        Branch dearer = branch(1, 1, services(service(HAIRCUT, 1200, 20), service(BEARD, 500, 10)),
                twoEmployees.getEmployees().get(0));
        Branch slower = branch(1, 1, services(service(HAIRCUT, 1000, 25), service(BEARD, 500, 10)),
                twoEmployees.getEmployees().get(0));

        assertFalse(planner.isStillPossible(plan, dearer, noBookings()));
        assertFalse(planner.isStillPossible(plan, slower, noBookings()));
    }

    /** Ένα αίτημα προς τον server μπορεί να μην προέρχεται από την οθόνη επιλογής ώρας. */
    @Test
    public void planIsRejected_whenTheVisitIsNotContinuous() {
        PlannedService haircut = planned(HAIRCUT, "17:30", "17:50", 1000);
        assertTrue(isPossible(haircut, planned(BEARD, "17:50", "18:00", 500)));
        assertFalse("Κενό ανάμεσα", isPossible(haircut, planned(BEARD, "18:00", "18:10", 500)));
        assertFalse("Δύο μαζί", isPossible(haircut, planned(BEARD, "17:30", "17:40", 500)));
        assertFalse("Δύο φορές η ίδια",
                isPossible(haircut, planned(HAIRCUT, "17:50", "18:10", 1000)));
        assertFalse("Περνά τα μεσάνυχτα", isPossible(planned(HAIRCUT, "23:50", "00:10", 1000)));
    }

    private boolean isPossible(PlannedService... services) {
        return planner.isStillPossible(new VisitPlan(1, TUESDAY, Arrays.asList(services)),
                twoEmployees, noBookings());
    }

    private static PlannedService planned(int serviceId, String start, String end, int price) {
        return new PlannedService(serviceId, NIKOS, "", LocalTime.parse(start),
                LocalTime.parse(end), price);
    }

    private static List<LocalTime> starts(List<VisitPlan> plans) {
        List<LocalTime> starts = new ArrayList<>();
        for (VisitPlan plan : plans) {
            starts.add(plan.getStart());
        }
        return starts;
    }
}
