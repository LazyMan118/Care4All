package gr.care4all.server;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static gr.care4all.app.testing.TestPlans.RIO;
import static gr.care4all.app.testing.TestPlans.STOA;
import static gr.care4all.app.testing.TestPlans.rioAt;
import static gr.care4all.app.testing.TestPlans.stoaAt;

import org.json.JSONObject;
import org.junit.Before;
import org.junit.Test;

import gr.care4all.app.account.FavoriteJson;
import gr.care4all.app.catalog.CatalogChoice;
import gr.care4all.app.catalog.CatalogData;

/** Ο κατάλογος, η έγκριση επιχειρήσεων, τα αγαπημένα και οι κανόνες ανάγνωσης της Firestore. */
public class CatalogApiTest extends ServerTest {

    private static final int RIO_BUSINESS = 7;

    private TestClient aris;
    private TestClient maria;

    @Before
    public void prepareUsers() throws Exception {
        prepareServer();
        aris = signUp("aris@example.com", "Άρης Μάρκου");
        maria = signUp("maria@example.com", "Μαρία Δήμου");
    }

    // ----- Δοκιμαστικά δεδομένα -----

    @Test
    public void secondStart_createsNoDuplicatesAndKeepsBookings() throws Exception {
        BookingApiTest.book(aris, "a", stoaAt("18:00"));
        saveFavorite(aris, STOA, true);
        changeApproval(admin(), "REJECTED");
        prepareServer();

        CatalogData catalog = CatalogData.load(CatalogChoice.BASIC);
        assertEquals(catalog.getServices().size(), TestEmulators.count("services"));
        assertEquals(catalog.getBranches().size(), TestEmulators.count("branches"));
        assertEquals("Ο Φάρος έχει δύο σημεία", 10, TestEmulators.count("businesses"));
        assertEquals("Άρης, Μαρία, επιχειρηματίας, διαχειριστής", 4,
                TestEmulators.count("users"));
        assertEquals(1, TestEmulators.count("bookings"));
        assertEquals(409, BookingApiTest.check(maria, stoaAt("18:00")).status);
        assertEquals(1, TestEmulators.count(favoritesOf(aris)));
        assertFalse("Η απόφαση του διαχειριστή μένει", isPublished(RIO));
    }

    // ----- Έγκριση επιχείρησης -----

    @Test
    public void onlyTheAdmin_publishesBusinesses() throws Exception {
        assertEquals(403, changeApproval(aris, "REJECTED").status);
        assertEquals(403, changeApproval(owner(), "REJECTED").status);
        assertEquals(401, changeApproval(guest(), "REJECTED").status);
        assertTrue(isPublished(RIO));

        assertEquals(200, changeApproval(admin(), "REJECTED").status);
        assertFalse(isPublished(RIO));
        assertEquals("Δεν φαίνεται στα κινητά", 403,
                TestEmulators.readDocument("branches/" + RIO, aris.token));
        assertEquals("Ούτε δέχεται κρατήσεις", "SLOT_NOT_AVAILABLE",
                BookingApiTest.book(aris, "a", rioAt("18:00")).getError());

        assertEquals(200, changeApproval(admin(), "APPROVED").status);
        assertEquals(200, BookingApiTest.book(aris, "a", rioAt("18:00")).status);
        assertEquals(400, changeApproval(admin(), "MAYBE").status);
    }

    // ----- Αγαπημένα -----

    @Test
    public void favorites_belongToOneUserAndAreSavedOnce() throws Exception {
        assertEquals(200, saveFavorite(aris, STOA, true).status);
        assertEquals(200, saveFavorite(aris, STOA, true).status);
        assertEquals(1, TestEmulators.count(favoritesOf(aris)));
        assertEquals(0, TestEmulators.count(favoritesOf(maria)));
        assertEquals(200, TestEmulators.readDocument(favoritesOf(aris), aris.token));
        assertEquals(403, TestEmulators.readDocument(favoritesOf(aris), maria.token));

        assertEquals(200, saveFavorite(aris, STOA, false).status);
        assertEquals(200, saveFavorite(aris, STOA, false).status);
        assertEquals(0, TestEmulators.count(favoritesOf(aris)));
        assertEquals("Άγνωστο κατάστημα", 404, saveFavorite(aris, 999, true).status);
        assertEquals(401, saveFavorite(guest(), STOA, true).status);
    }

    // ----- Τι διαβάζει ένα κινητό απευθείας από τη Firestore -----

    @Test
    public void guest_seesTheCatalogueAndOnlyBusyTimes() throws Exception {
        BookingApiTest.book(aris, "a", stoaAt("18:00"));
        assertEquals(200, TestEmulators.readDocument("services", null));
        assertEquals(200, TestEmulators.readDocument("branches/" + STOA, null));
        assertEquals("Μόνο όσα έχουν δημοσιευτεί", 11, TestEmulators.query(
                "branches", "is_published", new JSONObject().put("booleanValue", true), null));
        assertEquals("Όλα μαζί δεν δίνονται", 403, TestEmulators.readDocument("branches", null));

        String busyDay = TestEmulators.readFields("employee_days/1_2026-12-29", null).toString();
        assertTrue(busyDay.contains("2026-12-29T18:00"));
        assertFalse(busyDay.contains("Άρης"));
        assertFalse(busyDay.contains("2907"));

        assertEquals(403, TestEmulators.readDocument("bookings/2907", null));
        assertEquals(403, TestEmulators.readDocument("bookings", null));
        assertEquals(403, TestEmulators.readDocument("businesses", null));
    }

    @Test
    public void booking_isVisibleToItsCustomerAndTheOwnerOnly() throws Exception {
        TestClient owner = owner();
        BookingApiTest.book(aris, "a", stoaAt("18:00"));
        BookingApiTest.book(aris, "b", rioAt("18:00"));
        assertEquals(200, TestEmulators.readDocument("bookings/2907", aris.token));
        assertEquals(403, TestEmulators.readDocument("bookings/2907", maria.token));
        assertEquals(200, TestEmulators.readDocument("bookings/2907", owner.token));
        assertEquals("Άλλης επιχείρησης", 403,
                TestEmulators.readDocument("bookings/2908", owner.token));

        JSONObject arisId = new JSONObject().put("stringValue", TestEmulators.uidOf(aris.token));
        assertEquals(2, TestEmulators.query("bookings", "customer_uid", arisId, aris.token));
        assertEquals(-1, TestEmulators.query("bookings", "customer_uid", arisId, maria.token));
        assertEquals(1, TestEmulators.query(
                "bookings", "business_id", businessId(1), owner.token));
        assertEquals(-1, TestEmulators.query(
                "bookings", "business_id", businessId(RIO_BUSINESS), owner.token));
        assertEquals(-1, TestEmulators.query(
                "bookings", "business_id", businessId(1), aris.token));
    }

    /** Ακόμη και στα δικά τους έγγραφα, οι χρήστες γράφουν μόνο μέσω του server. */
    @Test
    public void nobodyWritesDirectly() throws Exception {
        BookingApiTest.book(aris, "a", stoaAt("18:00"));
        saveFavorite(aris, STOA, true);
        String[] paths = {"services/1", "branches/1", "businesses/1", "bookings/2907",
                "bookings/1", "employee_days/1_2026-12-29", "booking_requests/x", "counters/users",
                favoritesOf(aris) + "/1", favoritesOf(aris) + "/2"};
        for (TestClient client : new TestClient[]{aris, owner(), admin(), guest()}) {
            for (String path : paths) {
                assertEquals(path, 403,
                        TestEmulators.writeDocument(path, client.token, "is_published", true));
            }
        }
    }

    // ----- Βοηθητικές μέθοδοι -----

    private static TestClient.Answer changeApproval(TestClient client, String status)
            throws Exception {
        return client.post("/admin/business", new JSONObject()
                .put("business_id", RIO_BUSINESS).put("approval_status", status));
    }

    private static TestClient.Answer saveFavorite(TestClient client, int branchId, boolean saved)
            throws Exception {
        return client.post("/favorites", FavoriteJson.writeChange(branchId, saved));
    }

    private static String favoritesOf(TestClient client) {
        return "users/" + TestEmulators.uidOf(client.token) + "/favorites";
    }

    private static JSONObject businessId(int id) {
        return new JSONObject().put("integerValue", String.valueOf(id));
    }

    private static boolean isPublished(int branchId) throws Exception {
        return TestEmulators.query("branches", "branch_id", businessId(branchId), null) == 1
                || TestEmulators.readDocument("branches/" + branchId, null) == 200;
    }
}
