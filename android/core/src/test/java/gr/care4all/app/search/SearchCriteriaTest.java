package gr.care4all.app.search;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static gr.care4all.app.testing.TestBranches.TUESDAY;
import static gr.care4all.app.testing.TestBranches.bothServices;
import static gr.care4all.app.testing.TestBranches.branch;
import static gr.care4all.app.testing.TestBranches.employee;
import static gr.care4all.app.testing.TestBranches.freeFrom;
import static gr.care4all.app.testing.TestBranches.noBookings;
import static gr.care4all.app.testing.TestBranches.patrasSearch;
import static gr.care4all.app.testing.TestBranches.range;

import org.junit.Test;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;

import gr.care4all.app.data.model.Branch;
import gr.care4all.app.data.model.WorkingHours;
import gr.care4all.app.testing.TestBranches;

/** Με ποια κριτήρια ξεκινά όποιος διάλεξε πρώτα το κατάστημα. */
public class SearchCriteriaTest {

    private static final LocalDate SUNDAY = LocalDate.of(2026, 12, 27);

    private final Branch opensOnTuesdays = branch(1, 1,
            WorkingHours.empty().withDay(DayOfWeek.TUESDAY, range("09:00", "21:00")),
            bothServices(),
            employee(1, freeFrom("09:00", "21:00"), TestBranches.HAIRCUT, TestBranches.BEARD));

    @Test
    public void branchFirst_startsFromItsNextOpenDay() {
        SearchCriteria criteria = SearchCriteria.createForBranch(opensOnTuesdays, SUNDAY);
        assertEquals(TUESDAY, criteria.getDate());
        assertTrue(criteria.getServiceIds().isEmpty());
        // Από την ίδια την Τρίτη προτείνεται η επόμενη: ξεκινάμε πάντα από αύριο.
        assertEquals(TUESDAY.plusWeeks(1),
                SearchCriteria.createForBranch(opensOnTuesdays, TUESDAY).getDate());
    }

    @Test
    public void branchThatNeverOpens_doesNotSearchForever() {
        Branch closed = branch(1, 1, WorkingHours.empty(), bothServices());
        assertEquals(SUNDAY.plusDays(15),
                SearchCriteria.createForBranch(closed, SUNDAY).getDate());
    }

    /** Χωρίς διάστημα του πελάτη η πρώτη ώρα είναι το άνοιγμα και όχι οι 17:00 της αναζήτησης. */
    @Test
    public void wholeDay_isLimitedOnlyByTheBranch() {
        SearchCriteria criteria = SearchCriteria.createForBranch(opensOnTuesdays, SUNDAY)
                .withServiceIds(patrasSearch().getServiceIds());
        assertTrue(criteria.isWholeDay());
        assertFalse(patrasSearch().isWholeDay());
        VisitPlan first = new VisitPlanner().findFirstPlan(opensOnTuesdays, criteria, noBookings());
        assertEquals(LocalTime.of(9, 0), first.getStart());
    }
}
