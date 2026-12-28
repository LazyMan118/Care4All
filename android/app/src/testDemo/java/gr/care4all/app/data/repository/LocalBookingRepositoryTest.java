package gr.care4all.app.data.repository;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static gr.care4all.app.testing.TestBranches.SUNDAY_MORNING;
import static gr.care4all.app.testing.TestBranches.TUESDAY;
import static gr.care4all.app.testing.TestBranches.patrasSearch;

import android.content.Context;

import androidx.room.Room;
import androidx.test.core.app.ApplicationProvider;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import gr.care4all.app.booking.Actor;
import gr.care4all.app.booking.BookingError;
import gr.care4all.app.booking.BookingRequest;
import gr.care4all.app.booking.BookingResult;
import gr.care4all.app.catalog.CatalogChoice;
import gr.care4all.app.catalog.SampleData;
import gr.care4all.app.data.local.AppDatabase;
import gr.care4all.app.data.local.Booking;
import gr.care4all.app.data.model.BookingStatus;
import gr.care4all.app.data.model.Branch;
import gr.care4all.app.data.model.User;
import gr.care4all.app.search.Availability;
import gr.care4all.app.search.SearchEngine;
import gr.care4all.app.search.SearchResult;
import gr.care4all.app.search.VisitPlan;
import gr.care4all.app.search.VisitPlanner;
import gr.care4all.app.testing.TestClock;

/**
 * Ο κύκλος ζωής μιας κράτησης πάνω σε πραγματική Room, στη μνήμη του υπολογιστή.
 * Η βάση τρέχει με Robolectric, όχι σε κινητό.
 */
@RunWith(RobolectricTestRunner.class)
@Config(application = android.app.Application.class)
public class LocalBookingRepositoryTest {

    private static final int STOA = 1;
    private static final int SKALA = 2;
    private static final int NIKOS = 2;
    private static final int PETROS = 13;
    private static final User ARIS = DemoUsers.ARIS;

    private final TestClock clock = new TestClock(SUNDAY_MORNING);
    private final List<Branch> branches = SampleData.createBranches();
    private AppDatabase database;
    private LocalBranchRepository catalog;
    private LocalBookingRepository repository;
    private int requestCounter;

    @Before
    public void createDatabase() {
        Context context = ApplicationProvider.getApplicationContext();
        database = Room.inMemoryDatabaseBuilder(context, AppDatabase.class)
                .allowMainThreadQueries().build();
        openCatalog();
        repository = new LocalBookingRepository(
                database, catalog, clock, Runnable::run, Runnable::run);
    }

    @After
    public void closeDatabase() {
        database.close();
    }

    // ----- Επιβεβαίωση -----

    @Test
    public void confirmedBooking_keepsPricesScheduleAndTerms() {
        Booking booking = book(STOA, null, LocalTime.of(18, 0), false);

        assertEquals("CA-2907", booking.getCode());
        assertEquals(BookingStatus.CONFIRMED, booking.getStatus());
        assertEquals(TUESDAY.atTime(18, 0), booking.getStart());
        assertEquals(TUESDAY.atTime(18, 40), booking.getEnd());
        assertEquals(2100, booking.record.finalTotalCents);
        assertEquals(500, booking.record.paidCents);
        assertEquals(1600, booking.getRemainingCents());
        assertEquals(210, booking.record.lateFeeCents);
        assertEquals("Οι όροι που είδε ο πελάτης", booking.record.cancellationTerms);
        assertEquals("Στοά Barber", booking.branch.name);
        assertEquals("Ανδρικό κούρεμα", booking.getItemsInOrder().get(0).serviceName);
        assertEquals(1400, booking.getItemsInOrder().get(0).agreedPriceCents);
        assertEquals("Ανδρέας Λ.", booking.getItemsInOrder().get(1).employeeName);
    }

    @Test
    public void skala_deposit2Euros30_leaves20Euros70() {
        Booking booking = book(SKALA, null, LocalTime.of(17, 30), false);
        assertEquals(230, booking.record.paidCents);
        assertEquals(2070, booking.getRemainingCents());
    }

    @Test
    public void sameRequestTwice_createsOneBooking() {
        BookingRequest request = request(plan(STOA, null, LocalTime.of(18, 0)), false);
        BookingResult first = confirm(request);
        BookingResult second = confirm(request);

        assertTrue(second.isSuccess());
        assertEquals(first.getBooking().id, second.getBooking().id);
        assertEquals(2, countBookings()); // αυτή και η επίσκεψη επίδειξης
    }

    @Test
    public void takenSlot_isRejectedAndNothingIsWritten() {
        VisitPlan plan = plan(STOA, null, LocalTime.of(18, 0));
        assertTrue(confirm(request(plan, false)).isSuccess());

        BookingResult second = confirm(request(plan, false));

        assertEquals(BookingError.SLOT_NOT_AVAILABLE, second.getError());
        assertEquals(2, countBookings());
    }

    @Test
    public void passedStartTime_isRejected() {
        VisitPlan plan = plan(STOA, null, LocalTime.of(18, 0));
        clock.set(TUESDAY.atTime(18, 0));
        assertEquals(BookingError.START_PASSED, confirm(request(plan, false)).getError());
    }

    @Test
    public void twoRequestsAtTheSameMoment_onlyOneSucceeds() throws Exception {
        VisitPlan plan = plan(STOA, null, LocalTime.of(18, 0));
        ExecutorService threads = Executors.newFixedThreadPool(2);
        LocalBookingRepository parallel = new LocalBookingRepository(
                database, catalog, clock, threads, Runnable::run);
        List<BookingResult> results = Collections.synchronizedList(new ArrayList<>());
        CountDownLatch finished = new CountDownLatch(2);

        for (int i = 0; i < 2; i++) {
            parallel.confirm(request(plan, false), result -> {
                results.add(result);
                finished.countDown();
            });
        }

        assertTrue(finished.await(10, TimeUnit.SECONDS));
        threads.shutdown();
        assertNotEquals(results.get(0).isSuccess(), results.get(1).isSuccess());
        assertEquals(2, countBookings());
    }

    // ----- Διαθεσιμότητα -----

    @Test
    public void booking_changesTheNextSearch_andCancellationRestoresIt() {
        assertEquals(LocalTime.of(18, 0), searchStoa().getStartTime());

        Booking booking = book(STOA, null, LocalTime.of(18, 0), false);
        assertNull(searchStoa()); // απομένει χρόνος από τις 18:40, αλλά η επίσκεψη λήγει 19:20

        cancel(booking.getId(), Actor.CUSTOMER);
        assertEquals(LocalTime.of(18, 0), searchStoa().getStartTime());
    }

    @Test
    public void sameTime_isAvailableWithOtherEmployeeAndOnOtherDate() {
        book(SKALA, NIKOS, LocalTime.of(18, 0), false);

        assertNull(plan(SKALA, NIKOS, LocalTime.of(18, 0)));
        assertTrue(confirm(request(plan(SKALA, PETROS, LocalTime.of(18, 0)), false)).isSuccess());
        assertTrue(confirm(request(plan(SKALA, NIKOS, TUESDAY.plusWeeks(1),
                LocalTime.of(18, 0)), false)).isSuccess());
    }

    @Test
    public void nextVisitCanStartExactlyWhenThePreviousOneEnds() {
        book(SKALA, NIKOS, LocalTime.of(17, 30), false); // 17:30 – 18:05
        assertNull(plan(SKALA, NIKOS, LocalTime.of(18, 0)));
        assertTrue(confirm(request(plan(SKALA, NIKOS, LocalTime.of(18, 5)), false)).isSuccess());
    }

    // ----- Ακύρωση -----

    @Test
    public void cancellationExactlyTwoHoursBefore_returnsEverything() {
        Booking booking = book(STOA, null, LocalTime.of(18, 0), false);
        clock.set(TUESDAY.atTime(16, 0));
        assertEquals(500, cancel(booking.getId(), Actor.CUSTOMER).record.refundedCents);
    }

    @Test
    public void cancellationAfterTheLimit_keepsTenPercent() {
        Booking deposit = book(STOA, null, LocalTime.of(18, 0), false);
        clock.set(TUESDAY.atTime(16, 0, 1));
        assertEquals(290, cancel(deposit.getId(), Actor.CUSTOMER).record.refundedCents);

        Booking full = book(STOA, null, LocalTime.of(18, 0), true);
        assertEquals(1890, cancel(full.getId(), Actor.CUSTOMER).record.refundedCents);
    }

    @Test
    public void cancellationByTheBranch_returnsEverythingEvenLate() {
        Booking booking = book(STOA, null, LocalTime.of(18, 0), false);
        clock.set(TUESDAY.atTime(17, 50));
        Booking cancelled = cancel(booking.getId(), Actor.BRANCH);
        assertEquals(500, cancelled.record.refundedCents);
        assertEquals(Actor.BRANCH, cancelled.record.cancelledBy);
    }

    @Test
    public void secondCancellation_doesNotRefundAgain() {
        Booking booking = book(STOA, null, LocalTime.of(18, 0), false);
        cancel(booking.getId(), Actor.CUSTOMER);

        clock.set(TUESDAY.atTime(17, 0)); // τώρα θα υπολογιζόταν άλλο ποσό
        assertEquals(BookingError.NOT_ACTIVE,
                tryToCancel(booking.getId(), Actor.CUSTOMER).getError());
        assertEquals(500, find(booking.getId()).record.refundedCents);
    }

    // ----- Αλλαγή ώρας -----

    @Test
    public void change_movesTheVisitAndKeepsTheMoney() {
        Booking booking = book(SKALA, NIKOS, LocalTime.of(17, 30), false);

        BookingResult result = change(booking, plan(SKALA, NIKOS, LocalTime.of(18, 15)),
                Actor.CUSTOMER);

        assertTrue(result.isSuccess());
        Booking changed = find(booking.getId());
        assertEquals(booking.getCode(), changed.getCode());
        assertEquals(TUESDAY.atTime(18, 15), changed.getStart());
        assertEquals(TUESDAY.atTime(18, 50), changed.getEnd());
        assertEquals(230, changed.record.paidCents);
        assertEquals(2, changed.items.size());
        // Η παλιά ώρα ελευθερώθηκε.
        assertEquals(LocalTime.of(17, 30), plan(SKALA, NIKOS, LocalTime.of(17, 30)).getStart());
    }

    @Test
    public void changeCanOverlapTheOriginalTimeOfTheSameBooking() {
        Booking booking = book(SKALA, NIKOS, LocalTime.of(17, 30), false);
        VisitPlan overlapping = planIgnoring(booking.getId(), SKALA, NIKOS, LocalTime.of(17, 45));
        assertTrue(change(booking, overlapping, Actor.CUSTOMER).isSuccess());
    }

    @Test
    public void secondChangeByTheCustomer_isRejected() {
        Booking booking = book(SKALA, NIKOS, LocalTime.of(17, 30), false);
        change(booking, plan(SKALA, NIKOS, LocalTime.of(18, 15)), Actor.CUSTOMER);

        BookingResult second = change(booking, plan(SKALA, NIKOS, LocalTime.of(17, 30)),
                Actor.CUSTOMER);

        assertEquals(BookingError.ALREADY_CHANGED, second.getError());
        assertEquals(TUESDAY.atTime(18, 15), find(booking.getId()).getStart());
    }

    @Test
    public void failedChange_keepsTheOriginalTimeAndTheRightToChange() {
        Booking booking = book(SKALA, NIKOS, LocalTime.of(17, 30), false);
        VisitPlan wanted = plan(SKALA, NIKOS, LocalTime.of(18, 15));
        book(SKALA, NIKOS, LocalTime.of(18, 15), false); // το πρόλαβε άλλος

        assertEquals(BookingError.SLOT_NOT_AVAILABLE,
                change(booking, wanted, Actor.CUSTOMER).getError());
        Booking unchanged = find(booking.getId());
        assertEquals(TUESDAY.atTime(17, 30), unchanged.getStart());
        assertEquals(2, unchanged.items.size());
        assertNull(unchanged.record.changedAt);

        assertTrue(change(booking, plan(SKALA, PETROS, LocalTime.of(18, 15)),
                Actor.CUSTOMER).isSuccess());
    }

    @Test
    public void changeAfterTheLimit_isRejected() {
        Booking booking = book(SKALA, NIKOS, LocalTime.of(17, 30), false);
        VisitPlan later = plan(SKALA, NIKOS, LocalTime.of(18, 15));
        clock.set(TUESDAY.atTime(15, 30, 1));
        assertEquals(BookingError.TOO_LATE_TO_CHANGE,
                change(booking, later, Actor.CUSTOMER).getError());
        clock.set(TUESDAY.atTime(15, 30));
        assertTrue(change(booking, later, Actor.CUSTOMER).isSuccess());
    }

    @Test
    public void changeByTheBranch_doesNotCountForTheCustomer() {
        Booking booking = book(SKALA, NIKOS, LocalTime.of(17, 30), false);
        change(booking, plan(SKALA, NIKOS, LocalTime.of(18, 15)), Actor.BRANCH);

        assertNull(find(booking.getId()).record.changedAt);
        assertTrue(change(booking, plan(SKALA, NIKOS, LocalTime.of(17, 30)),
                Actor.CUSTOMER).isSuccess());
    }

    // ----- Δηλώσεις του καταστήματος -----

    @Test
    public void arrivalAndCompletion_changeOnlyTheStatusOfTheSameBooking() {
        Booking booking = book(SKALA, NIKOS, LocalTime.of(17, 30), false);
        clock.set(TUESDAY.atTime(17, 25));

        assertEquals(BookingError.NOT_ARRIVED,
                declare(booking, BookingStatus.COMPLETED).getError());
        assertTrue(declare(booking, BookingStatus.ARRIVED).isSuccess());
        assertEquals("Η επίσκεψη άρχισε και δεν ακυρώνεται πια", BookingError.NOT_ACTIVE,
                tryToCancel(booking.getId(), Actor.BRANCH).getError());
        assertTrue(declare(booking, BookingStatus.COMPLETED).isSuccess());

        Booking completed = find(booking.getId());
        assertEquals(BookingStatus.COMPLETED, completed.getStatus());
        assertEquals(booking.getCode(), completed.getCode());
        assertEquals(booking.getStart(), completed.getStart());
        assertEquals(230, completed.record.paidCents);
        assertEquals(0, completed.record.refundedCents);
    }

    @Test
    public void noShow_keepsTheFeeOnceAndFreesTheTime() {
        Booking booking = book(STOA, null, LocalTime.of(18, 0), false);
        clock.set(TUESDAY.atTime(18, 5));
        assertNull(plan(STOA, null, LocalTime.of(18, 10)));

        assertTrue(declare(booking, BookingStatus.NO_SHOW).isSuccess());
        assertEquals(290, find(booking.getId()).record.refundedCents);
        assertNotNull(plan(STOA, null, LocalTime.of(18, 10)));

        assertEquals(BookingError.NOT_ACTIVE,
                declare(booking, BookingStatus.NO_SHOW).getError());
        assertEquals(290, find(booking.getId()).record.refundedCents);
    }

    // ----- Επίδειξη -----

    @Test
    public void demoVisit_isWrittenOnlyOnce() {
        LocalDateTime firstStart = find(DemoVisit.BOOKING_ID).getStart();
        clock.set(SUNDAY_MORNING.plusMonths(2));
        openCatalog();

        assertEquals(1, countBookings());
        assertEquals(firstStart, find(DemoVisit.BOOKING_ID).getStart());
        assertEquals(LocalDate.of(2026, 12, 1), firstStart.toLocalDate());
    }

    // ----- Βοηθητικές μέθοδοι -----

    /** Όπως σε κάθε εκκίνηση. Όλα εκτελούνται αμέσως, στο νήμα του test. */
    private void openCatalog() {
        catalog = new LocalBranchRepository(database, clock, Runnable::run, Runnable::run);
        catalog.open(CatalogChoice.BASIC);
    }

    private Booking book(int branchId, Integer employeeId, LocalTime start, boolean payInFull) {
        BookingResult result = confirm(request(plan(branchId, employeeId, start), payInFull));
        assertTrue("Η κράτηση απέτυχε: " + result.getError(), result.isSuccess());
        return find(result.getBooking().id);
    }

    private BookingRequest request(VisitPlan plan, boolean payInFull) {
        return new BookingRequest("request-" + requestCounter++, ARIS, plan, payInFull,
                "Οι όροι που είδε ο πελάτης");
    }

    private BookingResult confirm(BookingRequest request) {
        List<BookingResult> results = new ArrayList<>();
        repository.confirm(request, results::add);
        return results.get(0);
    }

    private BookingResult change(Booking booking, VisitPlan plan, Actor actor) {
        List<BookingResult> results = new ArrayList<>();
        repository.changeTime(booking.getId(), plan, actor, results::add);
        return results.get(0);
    }

    private Booking cancel(int bookingId, Actor actor) {
        assertTrue(tryToCancel(bookingId, actor).isSuccess());
        return find(bookingId);
    }

    private BookingResult tryToCancel(int bookingId, Actor actor) {
        List<BookingResult> results = new ArrayList<>();
        repository.cancel(bookingId, actor, results::add);
        return results.get(0);
    }

    private BookingResult declare(Booking booking, BookingStatus status) {
        List<BookingResult> results = new ArrayList<>();
        repository.changeStatus(booking.getId(), status, results::add);
        return results.get(0);
    }

    private Booking find(int bookingId) {
        return database.bookingDao().findBooking(bookingId);
    }

    private int countBookings() {
        return database.query("SELECT * FROM cached_bookings", null).getCount();
    }

    private Availability currentAvailability() {
        LocalDateTime now = LocalDateTime.now(clock);
        return new Availability(now, database.bookingDao().findBusyTimes(now));
    }

    /** Το πρόγραμμα για κούρεμα και γένια αυτή την ώρα ή null αν δεν είναι διαθέσιμο. */
    private VisitPlan plan(int branchId, Integer employeeId, LocalTime start) {
        return plan(branchId, employeeId, TUESDAY, start);
    }

    private VisitPlan plan(int branchId, Integer employeeId, LocalDate date, LocalTime start) {
        return findPlan(branchId, employeeId, date, start, currentAvailability());
    }

    private VisitPlan planIgnoring(int bookingId, int branchId, Integer employeeId,
                                   LocalTime start) {
        return findPlan(branchId, employeeId, TUESDAY, start,
                currentAvailability().without(find(bookingId).toRecord().getBusyTimes()));
    }

    private VisitPlan findPlan(int branchId, Integer employeeId, LocalDate date, LocalTime start,
                               Availability availability) {
        for (VisitPlan plan : new VisitPlanner().findPlans(branches.get(branchId - 1),
                patrasSearch().withDate(date).withEndTime(LocalTime.of(21, 0)),
                employeeId, availability)) {
            if (plan.getStart().equals(start)) {
                return plan;
            }
        }
        return null;
    }

    /** Το αποτέλεσμα της Στοάς στην αναζήτηση 17:00 – 19:00 ή null αν δεν εμφανίζεται. */
    private SearchResult searchStoa() {
        for (SearchResult result : new SearchEngine().search(
                branches, patrasSearch(), currentAvailability()).getResults()) {
            if (result.getBranch().getId() == STOA) {
                return result;
            }
        }
        return null;
    }
}
