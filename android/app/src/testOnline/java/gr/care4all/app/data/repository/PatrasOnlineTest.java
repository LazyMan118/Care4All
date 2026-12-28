package gr.care4all.app.data.repository;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static gr.care4all.app.testing.TestBranches.SUNDAY_MORNING;
import static gr.care4all.app.testing.TestBranches.TUESDAY;
import static gr.care4all.app.testing.TestBranches.patrasSearch;

import org.json.JSONException;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.time.LocalTime;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;

import gr.care4all.app.booking.BookingError;
import gr.care4all.app.catalog.CatalogChoice;
import gr.care4all.app.catalog.CatalogData;
import gr.care4all.app.catalog.CatalogJson;
import gr.care4all.app.data.model.Branch;
import gr.care4all.app.data.model.Service;
import gr.care4all.app.data.model.ServiceCategory;
import gr.care4all.app.search.Availability;
import gr.care4all.app.search.BusyTime;
import gr.care4all.app.search.SearchCriteria;
import gr.care4all.app.search.SearchEngine;
import gr.care4all.app.search.SearchOutcome;
import gr.care4all.app.search.VisitPlan;
import gr.care4all.app.search.VisitPlanner;
import gr.care4all.app.testing.OnlineTest;

/** Ο μεγάλος κατάλογος περνά από την κεντρική βάση στη Room χωρίς να χαθεί κάτι στον δρόμο. */
public class PatrasOnlineTest extends OnlineTest {

    private static final int MASSAGE = 47;

    private final CatalogData catalog = CatalogData.load(CatalogChoice.PATRAS);
    private Phone aris;
    private Phone maria;

    @Override
    protected CatalogChoice getCatalog() {
        return CatalogChoice.PATRAS;
    }

    @Before
    public void createPhones() {
        aris = new Phone().signUp("Άρης Μάρκου", "aris@example.com", PASSWORD);
        maria = new Phone().signUp("Μαρία Δήμου", "maria@example.com", PASSWORD);
    }

    @After
    public void closePhones() {
        aris.close();
        maria.close();
    }

    @Test
    public void wholeCatalogue_reachesThePhone() throws JSONException {
        List<Branch> expected = catalog.getPublishedBranches();
        List<Branch> branches = aris.observeBranches().await(list -> !list.isEmpty());
        assertEquals(44, branches.size());
        for (int i = 0; i < expected.size(); i++) {
            assertEquals(CatalogJson.writeBranch(expected.get(i)).toString(),
                    CatalogJson.writeBranch(branches.get(i)).toString());
        }
        List<Service> services = aris.observeServices().await(list -> !list.isEmpty());
        assertEquals(56, services.size());
        assertEquals(9, ServiceCategory.usedBy(services).size());

        List<BusyTime> appointments =
                catalog.createPhoneAppointments(SUNDAY_MORNING.toLocalDate());
        List<BusyTime> busyTimes = aris.observeBusyTimes().await(list -> !list.isEmpty());
        assertEquals(appointments.size(), busyTimes.size());
        assertEquals(new HashSet<>(appointments), new HashSet<>(busyTimes));
    }

    /** Το σενάριο της αναφοράς, αυτή τη φορά με όσα υπάρχουν στη Room του κινητού. */
    @Test
    public void scenarioOfTheReport_hasTheSameResults() {
        for (int[] expected : new int[][]{{2500, 2}, {2200, 1}, {2000, 0}}) {
            SearchOutcome outcome =
                    search(aris, patrasSearch().withMaxCostCents(expected[0]));
            assertEquals(expected[1], outcome.getResults().size());
            assertEquals(5, outcome.getCandidateCount());
        }
    }

    @Test
    public void newShop_isBookedLikeAnyOther() {
        SearchCriteria criteria = patrasSearch()
                .withServiceIds(Collections.singleton(MASSAGE)).withMaxCostCents(20000)
                .withStartTime(LocalTime.of(9, 0)).withEndTime(LocalTime.of(21, 0))
                .withDate(TUESDAY);
        Branch cheapest = search(aris, criteria).getResults().get(0).getBranch();
        VisitPlan plan = new VisitPlanner().findFirstPlan(cheapest, criteria, availability(aris));
        assertTrue(aris.book(plan).isSuccess());
        maria.observeBusyTimes().await(times -> times.containsAll(plan.getBusyTimes()));
        assertEquals(BookingError.SLOT_NOT_AVAILABLE, maria.check(plan));
    }

    private static SearchOutcome search(Phone phone, SearchCriteria criteria) {
        return new SearchEngine().search(
                phone.observeBranches().await(list -> !list.isEmpty()),
                criteria, availability(phone));
    }

    private static Availability availability(Phone phone) {
        return new Availability(SUNDAY_MORNING,
                phone.observeBusyTimes().await(list -> !list.isEmpty()));
    }
}
