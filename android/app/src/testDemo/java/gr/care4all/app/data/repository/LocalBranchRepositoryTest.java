package gr.care4all.app.data.repository;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static gr.care4all.app.testing.TestBranches.SUNDAY_MORNING;
import static gr.care4all.app.testing.TestBranches.TUESDAY;
import static gr.care4all.app.testing.TestBranches.patrasSearch;

import android.app.Application;

import androidx.room.Room;
import androidx.test.core.app.ApplicationProvider;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import gr.care4all.app.booking.Actor;
import gr.care4all.app.booking.BookingError;
import gr.care4all.app.booking.BookingRequest;
import gr.care4all.app.booking.BookingResult;
import gr.care4all.app.catalog.CatalogChoice;
import gr.care4all.app.catalog.CatalogData;
import gr.care4all.app.data.local.AppDatabase;
import gr.care4all.app.data.local.Booking;
import gr.care4all.app.data.local.ReviewEntity;
import gr.care4all.app.data.local.UserEntity;
import gr.care4all.app.data.model.BookingStatus;
import gr.care4all.app.data.model.Branch;
import gr.care4all.app.data.model.BranchRating;
import gr.care4all.app.review.ReviewRecord;
import gr.care4all.app.search.Availability;
import gr.care4all.app.search.BusyTime;
import gr.care4all.app.search.SearchCriteria;
import gr.care4all.app.search.VisitPlan;
import gr.care4all.app.search.VisitPlanner;
import gr.care4all.app.testing.Observed;
import gr.care4all.app.testing.TestClock;

/** Τα έτοιμα στοιχεία της επίδειξης γράφονται ξανά και ξανά, οι κρατήσεις των χρηστών μένουν. */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class)
public class LocalBranchRepositoryTest {

    private static final int SKALA = 2;
    /** Κατάστημα που υπάρχει μόνο στον εμπλουτισμένο κατάλογο. */
    private static final int KOURDISTO = 12;
    private static final int VISITS = 275;

    private final TestClock clock = new TestClock(SUNDAY_MORNING);
    private AppDatabase database;
    private LocalBranchRepository catalog;
    private LocalBookingRepository bookings;

    @Before
    public void startApp() {
        if (database == null) {
            database = Room.inMemoryDatabaseBuilder(
                    ApplicationProvider.getApplicationContext(), AppDatabase.class)
                    .allowMainThreadQueries().build();
            database.userDao().addMissing(Collections.singletonList(
                    UserEntity.from(DemoUsers.ARIS, SUNDAY_MORNING)));
        }
        catalog = new LocalBranchRepository(database, clock, Runnable::run, Runnable::run);
        catalog.open(CatalogChoice.PATRAS);
        bookings = new LocalBookingRepository(
                database, catalog, clock, Runnable::run, Runnable::run);
    }

    @After
    public void closeDatabase() {
        database.close();
    }

    @Test
    public void everyStart_writesTheSameVisitsWithoutDuplicates() {
        int appointments = count("cached_busy_times");
        assertEquals("Μαζί με την επίσκεψη του Άρη", VISITS + 1, count("cached_bookings"));
        assertEquals(VISITS, count("cached_reviews"));

        startApp();
        assertEquals(VISITS + 1, count("cached_bookings"));
        assertEquals(VISITS, count("cached_reviews"));
        assertEquals(45, count("cached_branches"));
        assertEquals(appointments, count("cached_busy_times"));
    }

    @Test
    public void userBooking_staysThroughRestartAndChangeOfCatalogue() {
        int id = book(KOURDISTO, TUESDAY);
        assertEquals("Η πρώτη κράτηση χρήστη", 2907, id);

        startApp();
        catalog.open(CatalogChoice.BASIC);
        assertEquals(2, count("cached_bookings"));
        assertEquals(0, count("cached_reviews"));
        assertEquals(0, count("cached_busy_times"));
        assertEquals("Κουρδιστό Παραλία", find(id).branch.name);
        assertEquals("razor_on_blue", find(id).branch.photo);

        // Σε κατάστημα που δεν εμφανίζεται πια δεν αλλάζει η ώρα, αλλά η ακύρωση γίνεται.
        VisitPlan later = plans(KOURDISTO, TUESDAY.plusDays(1)).get(0);
        assertEquals(BookingError.SLOT_NOT_AVAILABLE, changeTime(id, later).getError());
        assertEquals(TUESDAY, find(id).getStart().toLocalDate());
        bookings.cancel(id, Actor.CUSTOMER, result -> assertTrue(result.isSuccess()));

        catalog.open(CatalogChoice.PATRAS);
        assertEquals(VISITS + 2, count("cached_bookings"));
        assertEquals(BookingStatus.CANCELLED, find(id).getStatus());
    }

    /** Ο χρήστης κλείνει σε ημέρα που δεν έχει γεμίσει ακόμη. Ούτε αργότερα μπαίνει κάτι πάνω. */
    @Test
    public void phoneAppointments_neverOverlapUserBookings() {
        LocalDate farAway = TUESDAY.plusWeeks(4);
        int id = book(KOURDISTO, farAway);
        List<BusyTime> own = find(id).toRecord().getBusyTimes();
        int employeeId = own.get(0).getEmployeeId();

        clock.set(farAway.minusDays(3).atTime(9, 0));
        startApp();
        List<BusyTime> sameDay = new ArrayList<>();
        for (BusyTime busy : database.bookingDao().findBusyTimes(farAway.atStartOfDay())) {
            if (busy.getEmployeeId() == employeeId
                    && busy.getStart().toLocalDate().equals(farAway)) {
                sameDay.add(busy);
            }
        }
        assertEquals("Μόνο η κράτηση του χρήστη", own, sameDay);
        assertTrue("Οι άλλες ημέρες γέμισαν", count("cached_busy_times") > 1000);
    }

    @Test
    public void phoneAppointment_cannotBeBooked() {
        BusyTime taken = null;
        for (BusyTime busy : catalog.getCurrent().createPhoneAppointments(TUESDAY)) {
            if (busy.getEmployeeId() == employeeOf(KOURDISTO)) {
                taken = busy;
                break;
            }
        }
        LocalTime start = taken.getStart().toLocalTime();
        for (VisitPlan plan : plansWhenEmpty(KOURDISTO, taken.getStart().toLocalDate())) {
            if (plan.getStart().equals(start)) {
                assertEquals(BookingError.SLOT_NOT_AVAILABLE, confirm(plan).getError());
                return;
            }
        }
        throw new AssertionError("Δεν βρέθηκε πρόγραμμα στις " + start);
    }

    /** Η αξιολόγηση του Άρη μετρά αμέσως στον μέσο όρο και φαίνεται με σύντομο όνομα. */
    @Test
    public void reviewOfUser_changesTheRatingOfItsBranch() {
        Observed<Branch> skala = new Observed<>(catalog.getBranch(SKALA));
        BranchRating before = skala.await(branch -> true).getRating();
        assertEquals(10, before.getCount());

        ReviewEntity review = ReviewEntity.from(DemoVisit.BOOKING_ID,
                new ReviewRecord(1, "Περίμενα πολύ.", SUNDAY_MORNING));
        database.reviewDao().insertReview(review);

        BranchRating after = skala.await(branch -> branch.getRating().getCount() == 11)
                .getRating();
        assertEquals((before.getAverage() * 10 + 1) / 11, after.getAverage(), 0.0001);
        assertEquals("Άρης Μ.", after.getLatest().get(0).getAuthor());
        assertEquals("Περίμενα πολύ.", after.getLatest().get(0).getComment());

        // Στην επόμενη εκκίνηση η αξιολόγηση υπάρχει ακόμη, μία φορά.
        startApp();
        new Observed<>(catalog.getBranch(SKALA))
                .await(branch -> branch.getRating().getCount() == 11);
        assertEquals(VISITS + 1, count("cached_reviews"));
    }

    @Test
    public void businessWithoutApproval_isNotShown() {
        List<Branch> branches = new Observed<>(catalog.getBranches()).await(list -> true);
        assertEquals(44, branches.size());
        assertNull(new Observed<>(catalog.getBranch(45)).get());
        assertFalse(branches.get(0).getPhotos().isEmpty());
    }

    // ----- Βοηθητικές μέθοδοι -----

    private int book(int branchId, LocalDate date) {
        BookingResult result = confirm(plans(branchId, date).get(0));
        assertTrue(result.isSuccess());
        return result.getBooking().id;
    }

    private BookingResult confirm(VisitPlan plan) {
        List<BookingResult> results = new ArrayList<>();
        bookings.confirm(new BookingRequest("request-" + plan.getDate() + plan.getStart(),
                DemoUsers.ARIS, plan, false, "Οι όροι"), results::add);
        return results.get(0);
    }

    private BookingResult changeTime(int bookingId, VisitPlan plan) {
        List<BookingResult> results = new ArrayList<>();
        bookings.changeTime(bookingId, plan, Actor.CUSTOMER, results::add);
        return results.get(0);
    }

    /** Όσα προγράμματα για κούρεμα και γένια χωρούν ακόμη. */
    private List<VisitPlan> plans(int branchId, LocalDate date) {
        return new VisitPlanner().findPlans(branch(branchId), wholeDay(date), null,
                new Availability(SUNDAY_MORNING,
                        database.bookingDao().findBusyTimes(SUNDAY_MORNING)));
    }

    /** Όσα θα χωρούσαν αν δεν υπήρχε κανένα άλλο ραντεβού. */
    private List<VisitPlan> plansWhenEmpty(int branchId, LocalDate date) {
        return new VisitPlanner().findPlans(branch(branchId), wholeDay(date),
                employeeOf(branchId), new Availability(SUNDAY_MORNING, new ArrayList<>()));
    }

    private static SearchCriteria wholeDay(LocalDate date) {
        return patrasSearch().withDate(date)
                .withStartTime(LocalTime.of(8, 0)).withEndTime(LocalTime.of(22, 0));
    }

    private static int employeeOf(int branchId) {
        return branch(branchId).getEmployees().get(0).getId();
    }

    private static Branch branch(int id) {
        return CatalogData.load(CatalogChoice.PATRAS).getBranches().get(id - 1);
    }

    private Booking find(int bookingId) {
        return database.bookingDao().findBooking(bookingId);
    }

    private int count(String table) {
        return database.query("SELECT * FROM " + table, null).getCount();
    }
}
