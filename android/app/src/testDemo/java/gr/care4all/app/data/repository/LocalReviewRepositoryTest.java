package gr.care4all.app.data.repository;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static gr.care4all.app.testing.TestBranches.SUNDAY_MORNING;
import static gr.care4all.app.testing.TestBranches.noBookings;
import static gr.care4all.app.testing.TestBranches.patrasSearch;

import android.app.Application;
import android.content.Context;

import androidx.datastore.preferences.rxjava3.RxPreferenceDataStoreBuilder;
import androidx.room.Room;
import androidx.test.core.app.ApplicationProvider;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.util.Collections;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import io.reactivex.rxjava3.schedulers.Schedulers;

import gr.care4all.app.booking.BookingRequest;
import gr.care4all.app.booking.BookingResult;
import gr.care4all.app.catalog.CatalogChoice;
import gr.care4all.app.catalog.SampleData;
import gr.care4all.app.data.local.AppDatabase;
import gr.care4all.app.data.local.PreferencesStore;
import gr.care4all.app.data.local.Review;
import gr.care4all.app.data.local.ReviewPhotoStore;
import gr.care4all.app.data.model.Branch;
import gr.care4all.app.data.model.User;
import gr.care4all.app.review.ReviewDraft;
import gr.care4all.app.review.ReviewError;
import gr.care4all.app.search.VisitPlanner;
import gr.care4all.app.testing.TestClock;

/** Οι έλεγχοι που γίνονται τη στιγμή της αποθήκευσης, πάνω στη Room (Robolectric, όχι κινητό). */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class)
public class LocalReviewRepositoryTest {

    private static final int DEMO_VISIT = DemoVisit.BOOKING_ID;
    private static final User ARIS = DemoUsers.ARIS;
    private static final User MARIA = DemoUsers.MARIA;

    private final TestClock clock = new TestClock(SUNDAY_MORNING);
    private final List<Branch> branches = SampleData.createBranches();
    private AppDatabase database;
    private PreferencesStore preferences;
    private SessionRepository session;
    private LocalBookingRepository bookings;
    private ReviewRepository reviews;

    @Before
    public void setUp() {
        Context context = ApplicationProvider.getApplicationContext();
        database = Room.inMemoryDatabaseBuilder(context, AppDatabase.class)
                .allowMainThreadQueries().build();
        preferences = new PreferencesStore(new RxPreferenceDataStoreBuilder(context, "settings")
                .setIoScheduler(Schedulers.single()).build());
        session = new SessionRepository(preferences, database.userDao());
        LocalBranchRepository catalog = new LocalBranchRepository(
                database, clock, Runnable::run, Runnable::run);
        catalog.open(CatalogChoice.BASIC);
        bookings = new LocalBookingRepository(
                database, catalog, clock, Runnable::run, Runnable::run);
        reviews = new LocalReviewRepository(database,
                new ReviewPhotoStore(context, Runnable::run, Runnable::run),
                session, clock, Runnable::run, Runnable::run);
    }

    @After
    public void tearDown() {
        database.close();
        preferences.close();
    }

    @Test
    public void completedVisit_isReviewedOnlyOnce() {
        session.start(ARIS.getId());
        assertNull(submit(DEMO_VISIT, 4, "Στην ώρα τους."));
        assertEquals(ReviewError.ALREADY_REVIEWED, submit(DEMO_VISIT, 1, "Δεύτερη"));

        Review saved = findReview(DEMO_VISIT);
        assertEquals(4, saved.record.rating);
        assertEquals("Στην ώρα τους.", saved.record.comment);
        assertEquals(SUNDAY_MORNING, saved.record.createdAt);
        assertEquals(0, saved.getPhotoNames().size());
    }

    @Test
    public void onlyItsCustomer_reviewsVisit() {
        assertEquals("Επισκέπτης", ReviewError.NOT_YOUR_VISIT, submit(DEMO_VISIT, 5, ""));
        session.start(MARIA.getId());
        assertEquals(ReviewError.NOT_YOUR_VISIT, submit(DEMO_VISIT, 5, ""));
        assertNull(findReview(DEMO_VISIT));
    }

    @Test
    public void bookingThatIsNotCompleted_isNotReviewed() {
        session.start(ARIS.getId());
        AtomicReference<BookingResult> booked = new AtomicReference<>();
        bookings.confirm(new BookingRequest("request", ARIS,
                new VisitPlanner().findFirstPlan(branches.get(0), patrasSearch(), noBookings()),
                false, "Οι όροι"), booked::set);
        int bookingId = booked.get().getBooking().id;

        assertEquals(ReviewError.NOT_COMPLETED, submit(bookingId, 5, ""));
        // Ούτε αφού περάσει η ώρα: την ολοκλήρωση τη δηλώνει το κατάστημα.
        clock.set(SUNDAY_MORNING.plusDays(7));
        assertEquals(ReviewError.NOT_COMPLETED, submit(bookingId, 5, ""));
        assertNull(findReview(bookingId));
    }

    @Test
    public void reviewWithoutStars_isNotSaved() {
        session.start(ARIS.getId());
        assertEquals(ReviewError.NO_RATING, submit(DEMO_VISIT, 0, "Μόνο σχόλιο"));
        assertNull(findReview(DEMO_VISIT));
    }

    private ReviewError submit(int bookingId, int rating, String comment) {
        AtomicReference<ReviewError> error = new AtomicReference<>();
        reviews.submit(new ReviewDraft(bookingId, rating, comment, Collections.emptyList()),
                error::set);
        return error.get();
    }

    private Review findReview(int bookingId) {
        return database.bookingDao().findBooking(bookingId).review;
    }
}
