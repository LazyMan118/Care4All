package gr.care4all.app.data.repository;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static gr.care4all.app.testing.TestBranches.SUNDAY_MORNING;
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

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import io.reactivex.rxjava3.schedulers.Schedulers;

import gr.care4all.app.booking.Actor;
import gr.care4all.app.booking.BookingRequest;
import gr.care4all.app.booking.BookingResult;
import gr.care4all.app.catalog.CatalogChoice;
import gr.care4all.app.catalog.SampleData;
import gr.care4all.app.data.local.AppDatabase;
import gr.care4all.app.data.local.Booking;
import gr.care4all.app.data.local.PreferencesStore;
import gr.care4all.app.data.model.AppTheme;
import gr.care4all.app.data.model.BookingStatus;
import gr.care4all.app.data.model.Branch;
import gr.care4all.app.data.model.User;
import gr.care4all.app.search.Availability;
import gr.care4all.app.search.SearchEngine;
import gr.care4all.app.search.VisitPlan;
import gr.care4all.app.search.VisitPlanner;
import gr.care4all.app.testing.Observed;
import gr.care4all.app.testing.TestClock;

/**
 * Κλείνουμε και ανοίγουμε ξανά τα πραγματικά αρχεία της Room και της DataStore, όπως γίνεται όταν
 * το Android τερματίζει την εφαρμογή (Robolectric, όχι κινητό).
 */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class)
public class RestartTest {

    private static final int STOA = 1;
    private static final int SKALA = 2;
    private static final User ARIS = DemoUsers.ARIS;
    private static final User MARIA = DemoUsers.MARIA;

    private final TestClock clock = new TestClock(SUNDAY_MORNING);
    private final List<Branch> branches = SampleData.createBranches();
    private AppDatabase database;
    private PreferencesStore preferences;
    private LocalBookingRepository bookings;
    private FavoriteRepository favorites;
    private RecentSearchRepository searches;
    private SettingsRepository settings;
    private SessionRepository session;

    @Before
    public void startApp() {
        Context context = ApplicationProvider.getApplicationContext();
        database = Room.databaseBuilder(context, AppDatabase.class, AppDatabase.FILE_NAME)
                .allowMainThreadQueries().build();
        preferences = new PreferencesStore(new RxPreferenceDataStoreBuilder(context, "settings")
                .setIoScheduler(Schedulers.single()).build());
        settings = new SettingsRepository(preferences, CatalogChoice.BASIC);
        session = new SessionRepository(preferences, database.userDao());
        LocalBranchRepository catalog = new LocalBranchRepository(
                database, clock, Runnable::run, Runnable::run);
        catalog.open(CatalogChoice.BASIC);
        bookings = new LocalBookingRepository(
                database, catalog, clock, Runnable::run, Runnable::run);
        favorites = new FavoriteRepository(
                database.favoriteDao(), session, clock, Runnable::run);
        searches = new RecentSearchRepository(
                database.recentSearchDao(), session, clock, Runnable::run);
    }

    @After
    public void stopApp() {
        database.close();
        preferences.close();
    }

    private void restartApp() {
        stopApp();
        startApp();
    }

    @Test
    public void bookings_surviveRestart_withoutSecondDemoVisit() {
        int kept = book(STOA);
        int cancelled = book(SKALA);
        bookings.cancel(cancelled, Actor.CUSTOMER, result -> assertTrue(result.isSuccess()));

        restartApp();

        assertEquals("CA-2906, CA-2907 και CA-2908", 3, count("cached_bookings"));
        assertEquals(BookingStatus.CONFIRMED, find(kept).getStatus());
        assertEquals(2, find(kept).items.size());
        assertEquals("Οι όροι", find(kept).record.cancellationTerms);
        assertEquals(BookingStatus.CANCELLED, find(cancelled).getStatus());
        assertEquals(230, find(cancelled).record.refundedCents);

        // Η αναζήτηση βλέπει τη δεσμευμένη Στοά και την ελεύθερη ξανά Σκάλα.
        LocalDateTime now = LocalDateTime.now(clock);
        Availability availability = new Availability(now, database.bookingDao().findBusyTimes(now));
        VisitPlanner planner = new VisitPlanner();
        assertEquals(18, planner.findFirstPlan(branches.get(0), patrasSearch(),
                new Availability(now, Collections.emptyList())).getStart().getHour());
        assertNull(planner.findFirstPlan(branches.get(0), patrasSearch(), availability));
        assertEquals("17:30", planner.findFirstPlan(
                branches.get(1), patrasSearch(), availability).getStart().toString());
        assertEquals(1, new SearchEngine().search(
                branches, patrasSearch(), availability).getResults().size());
    }

    @Test
    public void favorites_belongToOneUser() {
        Observed<List<Integer>> ids = new Observed<>(favorites.getBranchIds());
        ids.await(List::isEmpty);
        assertFalse("Ο επισκέπτης δεν αποθηκεύει", favorites.setFavorite(SKALA, true));

        session.start(ARIS.getId());
        assertTrue(favorites.setFavorite(STOA, true));
        clock.set(SUNDAY_MORNING.plusMinutes(1));
        favorites.setFavorite(SKALA, true);
        favorites.setFavorite(SKALA, true);
        ids.await(value -> value.equals(Arrays.asList(SKALA, STOA)));

        session.start(MARIA.getId());
        ids.await(List::isEmpty);
        favorites.setFavorite(STOA, true);
        favorites.setFavorite(STOA, false);

        restartApp();
        assertEquals(2, count("local_favorites"));
        Observed<List<Integer>> idsAfterRestart = new Observed<>(favorites.getBranchIds());
        idsAfterRestart.await(List::isEmpty);
        session.start(ARIS.getId());
        idsAfterRestart.await(value -> value.equals(Arrays.asList(SKALA, STOA)));
    }

    @Test
    public void recentSearches_areSeparateForGuestAndUser() {
        Observed<List<String>> texts = new Observed<>(searches.getTexts());
        searches.save("κούρεμα");
        searches.save("γένια");
        searches.save("κούρεμα");
        texts.await(value -> value.equals(Arrays.asList("κούρεμα", "γένια")));

        session.start(ARIS.getId());
        texts.await(List::isEmpty);
        searches.save("μανικιούρ");
        texts.await(value -> value.equals(Collections.singletonList("μανικιούρ")));
        searches.clear();
        texts.await(List::isEmpty);

        restartApp();
        session.end();
        new Observed<>(searches.getTexts())
                .await(value -> value.equals(Arrays.asList("κούρεμα", "γένια")));
    }

    @Test
    public void settingsAndSession_surviveRestart() {
        assertEquals(AppTheme.SYSTEM, settings.getTheme());
        assertEquals(3, (int) settings.getDefaultRadiusKm().getValue());
        assertFalse(session.isSignedIn());

        settings.setTheme(AppTheme.DARK);
        settings.setDefaultRadiusKm(5);
        settings.setDefaultRadiusKm(8);
        session.start(ARIS.getId());
        session.start(MARIA.getId());
        assertEquals(MARIA.getId(), session.getCurrentUserId());

        restartApp();
        assertEquals(AppTheme.DARK, settings.getTheme());
        assertEquals(8, (int) settings.getDefaultRadiusKm().getValue());
        assertEquals(MARIA.getId(), session.getCurrentUserId());
    }

    // ----- Βοηθητικές μέθοδοι -----

    private int book(int branchId) {
        VisitPlan plan = new VisitPlanner().findFirstPlan(branches.get(branchId - 1),
                patrasSearch(), new Availability(SUNDAY_MORNING, Collections.emptyList()));
        List<BookingResult> results = new ArrayList<>();
        bookings.confirm(new BookingRequest("request-" + branchId, ARIS, plan, false,
                "Οι όροι"), results::add);
        assertTrue(results.get(0).isSuccess());
        return results.get(0).getBooking().id;
    }

    private Booking find(int bookingId) {
        return database.bookingDao().findBooking(bookingId);
    }

    private int count(String table) {
        return database.query("SELECT * FROM " + table, null).getCount();
    }
}
