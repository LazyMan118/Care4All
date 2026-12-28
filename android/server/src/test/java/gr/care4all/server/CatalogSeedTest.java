package gr.care4all.server;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static gr.care4all.app.testing.TestBranches.SUNDAY_MORNING;
import static gr.care4all.app.testing.TestPlans.STOA;

import org.json.JSONObject;
import org.junit.Before;
import org.junit.Test;

import java.time.Duration;
import java.time.LocalDate;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import gr.care4all.app.account.FavoriteJson;
import gr.care4all.app.catalog.CatalogChoice;
import gr.care4all.app.catalog.CatalogData;
import gr.care4all.app.data.model.Branch;
import gr.care4all.app.data.model.BranchService;
import gr.care4all.app.data.model.Employee;
import gr.care4all.app.search.BusyTime;
import gr.care4all.app.search.PlannedService;
import gr.care4all.app.search.VisitPlan;

/**
 * Ο εμπλουτισμένος κατάλογος στην κεντρική βάση: τι γράφεται, τι γίνεται στη δεύτερη εκκίνηση και
 * στην αλλαγή καταλόγου, και ποια στοιχεία των χρηστών δεν αλλάζουν ποτέ.
 */
public class CatalogSeedTest extends ServerTest {

    /** Η «Καινούρια Όψη» περιμένει έγκριση, άρα το κατάστημά της δεν φαίνεται. */
    private static final int PENDING_BUSINESS = 37;
    private static final int PENDING_BRANCH = 45;
    private static final int FIRST_VISIT = 2001;
    private static final LocalDate TODAY = SUNDAY_MORNING.toLocalDate();

    private final CatalogData catalog = CatalogData.load(CatalogChoice.PATRAS);
    private TestClient aris;

    @Before
    public void prepareUsers() throws Exception {
        prepareServer(CatalogChoice.PATRAS);
        aris = signUp("aris@example.com", "Άρης Μάρκου");
    }

    // ----- Επανάληψη -----

    @Test
    public void everyStart_writesTheSameDocuments() throws Exception {
        Map<String, Integer> first = countDocuments();
        assertEquals(56, first.get("services").intValue());
        assertEquals(37, first.get("businesses").intValue());
        assertEquals(45, first.get("branches").intValue());
        assertEquals(275, first.get("bookings").intValue());
        assertEquals(44, countPublished());
        assertEquals(403, TestEmulators.readDocument("branches/" + PENDING_BRANCH, null));

        prepareServer(CatalogChoice.PATRAS);
        assertEquals(first, countDocuments());
        assertEquals(44, countPublished());
    }

    @Test
    public void decisionOfTheAdmin_isKept() throws Exception {
        assertEquals(200, admin().post("/admin/business", new JSONObject()
                .put("business_id", PENDING_BUSINESS)
                .put("approval_status", "APPROVED")).status);
        assertEquals(45, countPublished());
        prepareServer(CatalogChoice.PATRAS);
        assertEquals(45, countPublished());
    }

    // ----- Τηλεφωνικά ραντεβού -----

    @Test
    public void phoneAppointment_blocksItsTime() throws Exception {
        VisitPlan taken = planFor(catalog.createPhoneAppointments(TODAY.plusDays(1)).get(0));
        assertEquals("SLOT_NOT_AVAILABLE",
                BookingApiTest.book(aris, "a", taken).getError());
    }

    /** Σε δέκα ημέρες θα έμπαινε στην ίδια ώρα ένα τηλεφωνικό ραντεβού. */
    @Test
    public void laterStart_neverCoversABooking() throws Exception {
        LocalDate later = TODAY.plusDays(20);
        BusyTime future = firstOn(later, catalog.createPhoneAppointments(TODAY.plusDays(10)));
        assertEquals(200, BookingApiTest.book(aris, "a", planFor(future)).status);
        String day = "employee_days/" + future.getEmployeeId() + "_" + later;
        String onlyTheBooking = TestEmulators.readFields(day, null).toString();

        clock.set(SUNDAY_MORNING.plusDays(10));
        int before = TestEmulators.count("employee_days");
        prepareServer(CatalogChoice.PATRAS);
        assertTrue("Γέμισαν οι νέες ημέρες", TestEmulators.count("employee_days") > before);
        assertEquals(onlyTheBooking, TestEmulators.readFields(day, null).toString());
    }

    // ----- Επισκέψεις φανταστικών πελατών -----

    @Test
    public void visits_belongToNoAccount() throws Exception {
        assertEquals(403, TestEmulators.readDocument("bookings/" + FIRST_VISIT, null));
        assertEquals(403, TestEmulators.readDocument("bookings/" + FIRST_VISIT, aris.token));
        for (int id = FIRST_VISIT; id < FIRST_VISIT + catalog.getVisits().size(); id++) {
            assertEquals(403, BookingApiTest.review(aris, id, 1).status);
        }
        TestClient owner = owner();
        long own = catalog.getVisits().stream().filter(visit -> visit.businessId == 1).count();
        assertEquals(own, TestEmulators.query("bookings", "business_id",
                new JSONObject().put("integerValue", "1"), owner.token));
    }

    // ----- Αλλαγή καταλόγου -----

    @Test
    public void otherCatalogue_hidesShopsButKeepsTheUsersData() throws Exception {
        VisitPlan plan = planFor(firstOn(TODAY.plusDays(20),
                catalog.createPhoneAppointments(TODAY.plusDays(10))));
        assertTrue("Δεν υπάρχει στον βασικό κατάλογο", plan.getBranchId() > 11);
        assertEquals(200, BookingApiTest.book(aris, "a", plan).status);
        for (int branchId : new int[]{STOA, plan.getBranchId()}) {
            assertEquals(200, aris.post("/favorites",
                    FavoriteJson.writeChange(branchId, true)).status);
        }
        Map<String, Integer> before = countDocuments();

        prepareServer(CatalogChoice.BASIC);
        assertEquals(CatalogData.load(CatalogChoice.BASIC).getServices().size(),
                TestEmulators.count("services"));
        assertEquals(11, countPublished());
        assertEquals("Μόνο του Άρη", 1, TestEmulators.count("bookings"));
        assertEquals(200, TestEmulators.readDocument("bookings/2907", aris.token));
        assertEquals("SLOT_NOT_AVAILABLE", BookingApiTest.book(aris, "b", plan).getError());

        prepareServer(CatalogChoice.PATRAS);
        assertEquals(before, countDocuments());
        assertEquals(44, countPublished());
    }

    // ----- Βοηθητικές μέθοδοι -----

    private Map<String, Integer> countDocuments() throws Exception {
        Map<String, Integer> counts = new TreeMap<>();
        for (String collection : new String[]{"services", "businesses", "branches", "bookings",
                "employee_days", "users",
                "users/" + TestEmulators.uidOf(aris.token) + "/favorites"}) {
            counts.put(collection, TestEmulators.count(collection));
        }
        return counts;
    }

    /** Όσα καταστήματα βλέπει ένας επισκέπτης. */
    private static int countPublished() throws Exception {
        return TestEmulators.query("branches", "is_published",
                new JSONObject().put("booleanValue", true), null);
    }

    private static BusyTime firstOn(LocalDate date, List<BusyTime> times) {
        return times.stream().filter(time -> time.getStart().toLocalDate().equals(date))
                .findFirst().orElseThrow();
    }

    /** Η κράτηση που θα έκλεινε ακριβώς αυτή την ώρα του επαγγελματία. */
    private VisitPlan planFor(BusyTime time) {
        int minutes = (int) Duration.between(time.getStart(), time.getEnd()).toMinutes();
        for (Branch branch : catalog.getBranches()) {
            Employee employee = branch.findEmployee(time.getEmployeeId());
            for (BranchService service : branch.getServices()) {
                if (employee != null && employee.canPerform(service.getServiceId())
                        && service.getDurationMinutes() == minutes) {
                    return new VisitPlan(branch.getId(), time.getStart().toLocalDate(),
                            Collections.singletonList(new PlannedService(service.getServiceId(),
                                    employee.getId(), employee.getName(),
                                    time.getStart().toLocalTime(), time.getEnd().toLocalTime(),
                                    service.getPriceCents())));
                }
            }
        }
        throw new AssertionError("Κανείς δεν κάνει αυτό το ραντεβού");
    }
}
