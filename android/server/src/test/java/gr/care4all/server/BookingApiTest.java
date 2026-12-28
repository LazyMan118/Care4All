package gr.care4all.server;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static gr.care4all.app.testing.TestBranches.SUNDAY_MORNING;
import static gr.care4all.app.testing.TestBranches.TUESDAY;
import static gr.care4all.app.testing.TestPlans.STOA;
import static gr.care4all.app.testing.TestPlans.rioAt;
import static gr.care4all.app.testing.TestPlans.stoaAt;

import org.json.JSONArray;
import org.json.JSONObject;
import org.junit.Before;
import org.junit.Test;

import java.util.Collections;

import gr.care4all.app.booking.Actor;
import gr.care4all.app.booking.BookingJson;
import gr.care4all.app.booking.BookingRecord;
import gr.care4all.app.booking.BookingRequest;
import gr.care4all.app.data.model.BookingStatus;
import gr.care4all.app.data.model.BranchRating;
import gr.care4all.app.review.ReviewDraft;
import gr.care4all.app.search.VisitPlan;

/** Κρατήσεις μέσω του server: οι κανόνες, οι επαναλήψεις και ποιος επιτρέπεται να κάνει τι. */
public class BookingApiTest extends ServerTest {

    private TestClient aris;
    private TestClient maria;

    @Before
    public void prepareUsers() throws Exception {
        prepareServer();
        aris = signUp("aris@example.com", "Άρης Μάρκου");
        maria = signUp("maria@example.com", "Μαρία Δήμου");
    }

    // ----- Νέα κράτηση -----

    @Test
    public void confirm_savesWhatTheServerKnows() throws Exception {
        BookingRecord booking = bookingFrom(book(aris, "a", stoaAt("18:00")));
        assertEquals(2907, booking.id);
        assertEquals("Άρης Μάρκου", booking.customerName);
        assertEquals("Ανδρέας Λ.", booking.lines.get(0).employeeName);
        assertEquals(BookingStatus.CONFIRMED, booking.status);
        assertEquals(2100, booking.totalCents);
        assertEquals(500, booking.paidCents);
        assertEquals(SUNDAY_MORNING, booking.createdAt);

        assertEquals("SLOT_NOT_AVAILABLE", book(maria, "b", stoaAt("18:20")).getError());
        assertEquals("Διαδοχικό ραντεβού", 2908,
                bookingFrom(book(maria, "c", stoaAt("18:40"))).id);
    }

    @Test
    public void wrongPriceEmployeeOrTime_isNotAccepted() throws Exception {
        JSONObject cheaper = BookingJson.writeRequest(request("a", stoaAt("18:00")));
        cheaper.getJSONObject("plan").getJSONArray("services").getJSONObject(0)
                .put("price_cents", 100);
        assertRefused("SLOT_NOT_AVAILABLE", aris.post("/bookings", cheaper));

        JSONObject otherEmployee = BookingJson.writeRequest(request("a", stoaAt("18:00")));
        otherEmployee.getJSONObject("plan").getJSONArray("services").getJSONObject(0)
                .put("employee_id", 2);
        assertRefused("SLOT_NOT_AVAILABLE", aris.post("/bookings", otherEmployee));

        assertRefused("SLOT_NOT_AVAILABLE", book(aris, "a", stoaAt("17:00")));
        assertRefused("SLOT_NOT_AVAILABLE", book(aris, "a", stoaAt("19:30")));
        assertRefused("START_PASSED", book(aris, "a", stoaAt(TUESDAY.minusDays(7), "18:00")));
        assertEquals("Δεν έμεινε τίποτα στη βάση", 0, TestEmulators.count("bookings"));
        assertEquals(0, TestEmulators.count("employee_days"));
    }

    /** Η απάντηση χάθηκε στον δρόμο και το κινητό έστειλε ξανά το ίδιο αίτημα. */
    @Test
    public void repeatedRequest_returnsTheSameBooking() throws Exception {
        int first = bookingFrom(book(aris, "a", stoaAt("18:00"))).id;
        assertEquals(first, bookingFrom(book(aris, "a", stoaAt("18:00"))).id);
        assertEquals(1, TestEmulators.count("bookings"));

        BookingRecord other = bookingFrom(book(maria, "a", stoaAt("19:00")));
        assertNotEquals("Το ίδιο κλειδί από άλλον χρήστη είναι άλλο αίτημα", first, other.id);
        assertEquals("Μαρία Δήμου", other.customerName);
    }

    @Test
    public void check_booksNothing() throws Exception {
        assertEquals(200, check(aris, stoaAt("18:00")).status);
        assertEquals(0, TestEmulators.count("bookings"));
        book(maria, "a", stoaAt("18:00"));
        assertRefused("SLOT_NOT_AVAILABLE", check(aris, stoaAt("18:00")));
    }

    // ----- Αλλαγή και ακύρωση -----

    @Test
    public void failedChange_keepsTheOldTime() throws Exception {
        int id = bookingFrom(book(aris, "a", stoaAt("18:00"))).id;
        book(maria, "b", stoaAt("19:00"));

        assertRefused("SLOT_NOT_AVAILABLE",
                changeTime(aris, id, stoaAt("18:30"), Actor.CUSTOMER));
        assertRefused("SLOT_NOT_AVAILABLE", check(maria, stoaAt("18:00")));

        BookingRecord changed = bookingFrom(
                changeTime(aris, id, stoaAt("09:30"), Actor.CUSTOMER));
        assertEquals("Η αποτυχία δεν χρέωσε την αλλαγή", SUNDAY_MORNING, changed.changedAt);
        assertEquals(stoaAt("09:30").getBusyTimes(), changed.getBusyTimes());
        assertEquals("Η παλιά ώρα ελευθερώθηκε", 200, check(maria, stoaAt("18:00")).status);

        // Επανάληψη του ίδιου αιτήματος και μετά δεύτερη πραγματική αλλαγή.
        assertEquals(200, changeTime(aris, id, stoaAt("09:30"), Actor.CUSTOMER).status);
        assertRefused("ALREADY_CHANGED",
                changeTime(aris, id, stoaAt("18:00"), Actor.CUSTOMER));
    }

    @Test
    public void cancel_freesTheTimeAndRefundsOnce() throws Exception {
        int id = bookingFrom(book(aris, "a", stoaAt("18:00"))).id;
        BookingRecord cancelled = bookingFrom(cancel(aris, id, Actor.CUSTOMER));
        assertEquals(BookingStatus.CANCELLED, cancelled.status);
        assertEquals(500, cancelled.refundedCents);
        assertRefused("NOT_ACTIVE", cancel(aris, id, Actor.CUSTOMER));

        int next = bookingFrom(book(maria, "b", stoaAt("18:00"))).id;
        clock.set(TUESDAY.atTime(16, 0, 1));
        assertEquals("Εκπρόθεσμη: κρατιούνται 2,10 €", 290,
                bookingFrom(cancel(maria, next, Actor.CUSTOMER)).refundedCents);
    }

    // ----- Ποιος επιτρέπεται -----

    @Test
    public void customer_managesOnlyOwnBookings() throws Exception {
        int id = bookingFrom(book(aris, "a", stoaAt("18:00"))).id;
        assertEquals(403, cancel(maria, id, Actor.CUSTOMER).status);
        assertEquals(403, changeTime(maria, id, stoaAt("19:00"), Actor.CUSTOMER).status);
        assertEquals(403, review(maria, id, 5).status);
        assertEquals("Άγνωστη κράτηση", 403, cancel(aris, 9999, Actor.CUSTOMER).status);

        assertEquals("Δεν γίνεται κατάστημα επειδή το λέει", 403,
                cancel(aris, id, Actor.BRANCH).status);
        assertEquals(403, changeTime(aris, id, stoaAt("19:00"), Actor.BRANCH).status);
        assertEquals(403, changeStatus(aris, id, BookingStatus.ARRIVED).status);

        assertEquals(401, book(guest(), "b", stoaAt("19:00")).status);
        assertEquals(401, cancel(guest(), id, Actor.CUSTOMER).status);
        assertRefused("SLOT_NOT_AVAILABLE", check(maria, stoaAt("18:00")));
    }

    @Test
    public void owner_managesOnlyOwnBusinesses() throws Exception {
        TestClient owner = owner();
        int own = bookingFrom(book(aris, "a", stoaAt("18:00"))).id;
        BookingRecord moved = bookingFrom(
                changeTime(owner, own, stoaAt("19:00"), Actor.BRANCH));
        assertNull("Δεν μετρά ως αλλαγή του πελάτη", moved.changedAt);
        assertEquals("Δεν είναι ο πελάτης της", 403, cancel(owner, own, Actor.CUSTOMER).status);

        int foreign = bookingFrom(book(aris, "b", rioAt("18:00"))).id;
        assertEquals(403, cancel(owner, foreign, Actor.BRANCH).status);
        assertEquals(403, changeStatus(owner, foreign, BookingStatus.ARRIVED).status);
        assertEquals("Ούτε ο διαχειριστής", 403, cancel(admin(), foreign, Actor.BRANCH).status);

        clock.set(TUESDAY.atTime(18, 30));
        assertEquals("Το κατάστημα επιστρέφει πάντα όλο το ποσό", 500,
                bookingFrom(cancel(owner, own, Actor.BRANCH)).refundedCents);
    }

    // ----- Η επίσκεψη -----

    @Test
    public void visit_isCompletedByTheOwnerAndReviewedOnceByTheCustomer() throws Exception {
        TestClient owner = owner();
        int id = bookingFrom(book(aris, "a", stoaAt("18:00"))).id;
        assertRefused("TOO_EARLY", changeStatus(owner, id, BookingStatus.ARRIVED));
        clock.set(TUESDAY.atTime(17, 55));
        assertRefused("NOT_ARRIVED", changeStatus(owner, id, BookingStatus.COMPLETED));
        assertEquals(200, changeStatus(owner, id, BookingStatus.ARRIVED).status);
        assertRefused("NOT_COMPLETED", review(aris, id, 5));
        assertEquals(200, changeStatus(owner, id, BookingStatus.COMPLETED).status);

        BranchRating before = TestEmulators.readBranch(STOA).getRating();
        assertRefused("NO_RATING", review(aris, id, 6));
        BookingRecord reviewed = bookingFrom(review(aris, id, 4));
        assertEquals(4, reviewed.review.rating);
        assertEquals("Ωραία", reviewed.review.comment);
        assertRefused("ALREADY_REVIEWED", review(aris, id, 5));

        // Τη βλέπουν όλοι στη σελίδα του καταστήματος, μία φορά και χωρίς ολόκληρο το επώνυμο.
        BranchRating after = TestEmulators.readBranch(STOA).getRating();
        assertEquals(before.getCount() + 1, after.getCount());
        assertEquals((before.getAverage() * before.getCount() + 4) / after.getCount(),
                after.getAverage(), 0.0001);
        assertEquals("Άρης Μ.", after.getLatest().get(0).getAuthor());
        assertEquals("Ωραία", after.getLatest().get(0).getComment());

        prepareServer();
        BranchRating afterRestart = TestEmulators.readBranch(STOA).getRating();
        assertEquals(after.getCount(), afterRestart.getCount());
        assertEquals(after.getAverage(), afterRestart.getAverage(), 0.0001);
        assertEquals("Άρης Μ.", afterRestart.getLatest().get(0).getAuthor());
    }

    @Test
    public void noShow_keepsTenPercent() throws Exception {
        int id = bookingFrom(book(aris, "a", stoaAt("18:00"))).id;
        clock.set(TUESDAY.atTime(18, 10));
        BookingRecord missed = bookingFrom(changeStatus(owner(), id, BookingStatus.NO_SHOW));
        assertEquals(290, missed.refundedCents);
        assertTrue(missed.getBusyTimes().isEmpty());
    }

    // ----- Αιτήματα που δεν στέλνει ποτέ η εφαρμογή -----

    @Test
    public void malformedRequests_areInvalidAndNotServerErrors() throws Exception {
        assertEquals(400, aris.post("/bookings", new JSONObject()).status);
        JSONObject request = BookingJson.writeRequest(request("a", stoaAt("18:00")));
        assertEquals(400, aris.post("/bookings",
                copy(request).put("request_id", "../users/x")).status);
        assertEquals(400, aris.post("/bookings",
                copy(request).put("cancellation_terms", "ό".repeat(1001))).status);
        JSONObject empty = copy(request);
        empty.getJSONObject("plan").put("services", new JSONArray());
        assertEquals(400, aris.post("/bookings", empty).status);
        JSONObject wrongDate = copy(request);
        wrongDate.getJSONObject("plan").put("date", "29/12/2026");
        assertEquals(400, aris.post("/bookings", wrongDate).status);

        int id = bookingFrom(book(aris, "a", stoaAt("18:00"))).id;
        assertEquals(400, aris.post("/bookings/cancel", new JSONObject()
                .put("booking_id", id).put("actor", "ADMIN")).status);
        assertEquals("Άλλο κατάστημα", 400,
                changeTime(aris, id, rioAt("18:00"), Actor.CUSTOMER).status);
    }

    // ----- Βοηθητικές μέθοδοι -----

    static TestClient.Answer book(TestClient client, String requestId, VisitPlan plan)
            throws Exception {
        return client.post("/bookings", BookingJson.writeRequest(request(requestId, plan)));
    }

    static TestClient.Answer check(TestClient client, VisitPlan plan) throws Exception {
        return client.post("/bookings/check", BookingJson.writeCheck(plan));
    }

    static TestClient.Answer changeTime(TestClient client, int id, VisitPlan plan, Actor actor)
            throws Exception {
        return client.post("/bookings/time", BookingJson.writeTimeChange(id, plan, actor));
    }

    static TestClient.Answer cancel(TestClient client, int id, Actor actor) throws Exception {
        return client.post("/bookings/cancel", BookingJson.writeCancellation(id, actor));
    }

    static BookingRecord bookingFrom(TestClient.Answer answer) {
        assertEquals(answer.getError(), 200, answer.status);
        return BookingJson.read(answer.body);
    }

    static TestClient.Answer changeStatus(TestClient client, int id, BookingStatus status)
            throws Exception {
        return client.post("/bookings/status", BookingJson.writeStatusChange(id, status));
    }

    static TestClient.Answer review(TestClient client, int id, int rating) throws Exception {
        return client.post("/bookings/review", BookingJson.writeReviewDraft(
                new ReviewDraft(id, rating, "Ωραία", Collections.emptyList())));
    }

    private static BookingRequest request(String requestId, VisitPlan plan) {
        return new BookingRequest(requestId, null, plan, false, "όροι");
    }

    private static JSONObject copy(JSONObject json) {
        return new JSONObject(json.toString());
    }

    private static void assertRefused(String error, TestClient.Answer answer) {
        assertEquals(409, answer.status);
        assertNotNull(answer.getError());
        assertEquals(error, answer.getError());
    }
}
