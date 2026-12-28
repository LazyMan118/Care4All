package gr.care4all.app.data.repository;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static gr.care4all.app.testing.TestBranches.SUNDAY_MORNING;
import static gr.care4all.app.testing.TestBranches.busy;
import static gr.care4all.app.testing.TestBranches.TUESDAY;
import static gr.care4all.app.testing.TestPlans.SKALA;
import static gr.care4all.app.testing.TestPlans.STOA;
import static gr.care4all.app.testing.TestPlans.stoaAt;

import android.app.Application;

import androidx.test.core.app.ApplicationProvider;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import gr.care4all.app.booking.BookingLine;
import gr.care4all.app.booking.BookingRecord;
import gr.care4all.app.catalog.SampleData;
import gr.care4all.app.data.local.Booking;
import gr.care4all.app.data.local.BranchEntity;
import gr.care4all.app.data.local.FavoriteEntity;
import gr.care4all.app.data.local.RecentSearchEntity;
import gr.care4all.app.data.model.BookingStatus;
import gr.care4all.app.data.model.Branch;
import gr.care4all.app.data.model.User;
import gr.care4all.app.review.ReviewRecord;
import gr.care4all.app.search.PlannedService;
import gr.care4all.app.search.VisitPlan;
import gr.care4all.app.testing.Observed;
import gr.care4all.app.testing.Screens;
import gr.care4all.app.testing.TestClock;

/** Τι γράφεται στη Room από όσα έρχονται. Δεν χρειάζεται ούτε server ούτε emulators. */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class)
public class LocalCopyTest {

    private static final int ARIS = 5;
    private static final int MARIA = 6;
    private static final int BOOKING = 2907;

    private Device device;
    private LocalCopy copy;

    @Before
    public void createDevice() {
        device = new Device(ApplicationProvider.getApplicationContext(),
                new TestClock(SUNDAY_MORNING), "copy.db", "copy");
        copy = new LocalCopy(device);
        device.session.start(ARIS);
    }

    @Test
    public void olderAnswer_neverReplacesANewerOne() {
        BookingRecord first = booking(1, "18:00");
        BookingRecord changed = booking(2, "19:00");
        run(() -> save(ARIS, changed));
        run(() -> save(ARIS, first));
        assertEquals("19:00", timeOf(find()));

        BookingRecord cancelled = booking(3, "19:00");
        cancelled.status = BookingStatus.CANCELLED;
        run(() -> save(ARIS, cancelled));
        run(() -> save(ARIS, changed));
        assertEquals(BookingStatus.CANCELLED, find().getStatus());
    }

    @Test
    public void sameBookingFromTwoWays_isStoredOnce() {
        BookingRecord booking = booking(4, "18:00");
        booking.review = new ReviewRecord(5, "Ωραία", SUNDAY_MORNING);
        run(() -> copy.saveBooking(ARIS, booking));
        run(() -> save(ARIS, booking));
        run(() -> save(ARIS, booking));

        assertEquals(1, count("cached_bookings"));
        assertEquals(2, find().items.size());
        assertEquals(1, count("cached_reviews"));
        assertEquals(5, find().review.record.rating);
    }

    /** Στο κινητό του καταστήματος φτάνουν κρατήσεις πολλών πελατών. */
    @Test
    public void sameRequestIdFromTwoCustomers_keepsBothBookings() {
        BookingRecord other = booking(1, "19:00");
        other.id = BOOKING + 1;
        other.customerId = MARIA;
        run(() -> save(ARIS, booking(1, "18:00")));
        run(() -> save(ARIS, other));
        assertEquals(2, count("cached_bookings"));
        assertEquals(4, count("cached_items"));
    }

    /** Το αγαπημένο φτάνει πρώτο, χωρίς όνομα, και το κατάστημα δεν δημοσιεύεται πια. */
    @Test
    public void bookingInHiddenBranch_stillShowsItsName() {
        run(() -> copy.saveFavorites(ARIS, Collections.singletonList(
                FavoriteEntity.create(ARIS, STOA, SUNDAY_MORNING))));
        run(() -> save(ARIS, booking(1, "18:00")));
        assertEquals("Στοά Barber", find().branch.name);
        assertNull(find().branch.details);
    }

    @Test
    public void branchThatLeavesTheCatalog_isHiddenButNotDeleted() {
        Observed<List<Branch>> branches = new Observed<>(
                new OnlineBranchRepository(device.database.catalogDao()).getBranches());
        List<Branch> all = SampleData.createBranches();
        run(() -> copy.saveBranches(all));
        run(() -> save(ARIS, booking(1, "18:00")));
        branches.await(list -> list.size() == all.size());

        run(() -> copy.saveBranches(all.subList(1, all.size())));
        branches.await(list -> list.size() == all.size() - 1);
        assertEquals("Στοά Barber", find().branch.name);

        run(() -> copy.saveBranches(all));
        branches.await(list -> list.size() == all.size());
        assertNotNull(find().branch.details);
    }

    /** Μετά από αναβάθμιση το αντίγραφο έχει ακόμη την παλιά μορφή, χωρίς φωτογραφίες. */
    @Test
    public void copyOfAnOlderVersion_isSkippedUntilTheNextSync() {
        Observed<List<Branch>> branches = new Observed<>(
                new OnlineBranchRepository(device.database.catalogDao()).getBranches());
        List<Branch> all = SampleData.createBranches();
        run(() -> copy.saveBranches(all));
        branches.await(list -> list.size() == all.size());

        run(() -> device.database.runInTransaction(() -> device.database.getOpenHelper()
                .getWritableDatabase().execSQL("UPDATE cached_branches"
                        + " SET details_json = '{\"branch_id\":1,\"rating\":4.8}'"
                        + " WHERE branch_id = 1")));
        branches.await(list -> list.size() == all.size() - 1);

        run(() -> copy.saveBranches(all));
        branches.await(list -> list.size() == all.size());
    }

    @Test
    public void everySnapshot_replacesThePreviousOne() {
        run(() -> copy.saveServices(SampleData.createServices()));
        run(() -> copy.saveServices(SampleData.createServices().subList(0, 3)));
        assertEquals(3, count("cached_services"));

        run(() -> copy.saveBusyTimes(Arrays.asList(
                busy(1, TUESDAY, "18:00", "18:25"), busy(1, TUESDAY, "18:25", "18:40"))));
        run(() -> copy.saveBusyTimes(Collections.singletonList(
                busy(1, TUESDAY, "18:00", "18:25"))));
        assertEquals(1, count("cached_busy_times"));
    }

    /** Η απάντηση για τον Άρη φτάνει αφού έχει αποσυνδεθεί ή αφού έχει συνδεθεί άλλος. */
    @Test
    public void answerForPreviousUser_isIgnored() {
        device.session.end();
        run(() -> save(ARIS, booking(1, "18:00")));
        device.session.start(MARIA);
        run(() -> copy.saveBooking(ARIS, booking(1, "18:00")));
        run(() -> copy.saveFavorites(ARIS, Collections.singletonList(
                FavoriteEntity.create(ARIS, SKALA, SUNDAY_MORNING))));
        run(() -> copy.updateUser(ARIS, user(ARIS)));

        assertEquals(0, count("cached_bookings"));
        assertEquals(0, count("local_favorites"));
        assertEquals(0, count("cached_users"));
    }

    @Test
    public void signOut_keepsOnlyWhatIsPublic() {
        run(() -> {
            copy.saveBranches(SampleData.createBranches());
            copy.saveServices(SampleData.createServices());
            copy.saveUser(user(ARIS));
            copy.saveFavorites(ARIS, Collections.singletonList(
                    FavoriteEntity.create(ARIS, SKALA, SUNDAY_MORNING)));
            BookingRecord reviewed = booking(1, "18:00");
            reviewed.review = new ReviewRecord(4, "", SUNDAY_MORNING);
            save(ARIS, reviewed);
            saveSearch(ARIS, "κούρεμα");
            saveSearch(SessionRepository.GUEST, "μανικιούρ");
        });
        device.session.end();
        run(copy::deletePersonalData);

        for (String table : new String[]{"cached_users", "cached_bookings", "cached_items",
                "cached_reviews", "local_favorites"}) {
            assertEquals(table, 0, count(table));
        }
        assertEquals("Μόνο του επισκέπτη", 1, count("recent_searches"));
        assertTrue(count("cached_branches") > 0);
        assertTrue(count("cached_services") > 0);
    }

    // ----- Βοηθητικές μέθοδοι -----

    /** Η Room δεν επιτρέπει εγγραφές στο κύριο νήμα, όπου τρέχουν τα tests. */
    private void run(Runnable write) {
        boolean[] done = {false};
        device.diskExecutor.execute(() -> {
            write.run();
            device.mainExecutor.execute(() -> done[0] = true);
        });
        Screens.waitUntil(() -> done[0]);
    }

    private void save(int userId, BookingRecord booking) {
        BranchEntity summary = new BranchEntity();
        summary.branchId = booking.branchId;
        summary.name = "Στοά Barber";
        copy.saveBookings(userId, Collections.singletonList(booking),
                Collections.singletonList(summary));
    }

    private void saveSearch(int userId, String text) {
        RecentSearchEntity search = new RecentSearchEntity();
        search.userId = userId == SessionRepository.GUEST ? null : userId;
        search.searchText = text;
        search.searchedAt = SUNDAY_MORNING;
        device.database.recentSearchDao().save(search);
    }

    private static User user(int id) {
        return new User(id, "Άρης", "Μάρκου", "aris@example.com", null, false,
                Collections.emptySet());
    }

    private static BookingRecord booking(int version, String start) {
        VisitPlan plan = stoaAt(start);
        BookingRecord booking = new BookingRecord();
        booking.id = BOOKING;
        booking.version = version;
        booking.requestId = "request";
        booking.customerId = ARIS;
        booking.customerName = "Άρης Μάρκου";
        booking.branchId = plan.getBranchId();
        booking.totalCents = plan.getTotalPriceCents();
        booking.terms = "Οι όροι";
        booking.createdAt = SUNDAY_MORNING;
        for (PlannedService planned : plan.getServices()) {
            booking.lines.add(new BookingLine(planned.getServiceId(), "Υπηρεσία",
                    planned.getEmployeeId(), planned.getEmployeeName(),
                    plan.getDate().atTime(planned.getStart()),
                    plan.getDate().atTime(planned.getEnd()), planned.getPriceCents()));
        }
        return booking;
    }

    private Booking find() {
        return new Observed<>(device.database.bookingDao().observeBooking(BOOKING))
                .await(booking -> true);
    }

    private static String timeOf(Booking booking) {
        return booking.getStart().toLocalTime().toString();
    }

    private int count(String table) {
        int[] rows = {0};
        run(() -> rows[0] = device.database.query("SELECT * FROM " + table, null).getCount());
        return rows[0];
    }
}
