package gr.care4all.app.data.repository;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static gr.care4all.app.testing.TestBranches.SUNDAY_MORNING;
import static gr.care4all.app.testing.TestBranches.TUESDAY;
import static gr.care4all.app.testing.TestPlans.SKALA;
import static gr.care4all.app.testing.TestPlans.STOA;
import static gr.care4all.app.testing.TestPlans.stoaAt;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import gr.care4all.app.booking.Actor;
import gr.care4all.app.booking.BookingError;
import gr.care4all.app.booking.BookingResult;
import gr.care4all.app.catalog.CatalogChoice;
import gr.care4all.app.data.local.Booking;
import gr.care4all.app.data.model.BookingStatus;
import gr.care4all.app.data.model.Branch;
import gr.care4all.app.data.model.BranchRating;
import gr.care4all.app.data.model.BranchReview;
import gr.care4all.app.search.BusyTime;
import gr.care4all.app.search.VisitPlan;
import gr.care4all.app.testing.Observed;
import gr.care4all.app.testing.OnlineTest;
import gr.care4all.app.testing.Screens;
import gr.care4all.app.testing.TestApplication;
import gr.care4all.app.testing.TestServer;

/**
 * Δύο ανεξάρτητα κινητά πάνω στην ίδια κεντρική βάση. Κάθε αλλαγή του ενός φτάνει στη Room του
 * άλλου χωρίς να τη ζητήσει κανείς.
 */
public class TwoPhonesTest extends OnlineTest {

    private static final String OWNER = "eleni@example.com";

    private Phone aris;
    private Phone maria;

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

    // ----- Δύο πελάτες -----

    @Test
    public void sameTimeAtTheSameMoment_isGivenToOnlyOne() {
        assertOnlyOneWins(stoaAt("18:00"), stoaAt("18:00"));
    }

    @Test
    public void partlyOverlappingTimes_areGivenToOnlyOne() {
        assertOnlyOneWins(stoaAt("18:00"), stoaAt("18:25"));
    }

    private void assertOnlyOneWins(VisitPlan first, VisitPlan second) {
        List<BookingResult> results = Collections.synchronizedList(new ArrayList<>());
        aris.startBooking(first, results::add);
        maria.startBooking(second, results::add);
        Screens.waitUntil(() -> results.size() == 2);

        BookingResult won = results.get(results.get(0).isSuccess() ? 0 : 1);
        BookingResult lost = results.get(results.get(0).isSuccess() ? 1 : 0);
        assertTrue(won.isSuccess());
        assertEquals(BookingError.SLOT_NOT_AVAILABLE, lost.getError());
        // Και στα δύο κινητά φτάνουν μόνο οι ώρες αυτού που πρόλαβε.
        for (Phone phone : Arrays.asList(aris, maria)) {
            phone.observeBusyTimes().await(won.getBooking().getBusyTimes()::equals);
        }
        int bookings = aris.observeBookings().await(list -> true).size()
                + maria.observeBookings().await(list -> true).size();
        assertEquals(1, bookings);
    }

    @Test
    public void changeAndCancellation_freeTheTimeForTheOther() {
        Observed<List<BusyTime>> busyForMaria = maria.observeBusyTimes();
        int id = aris.book(stoaAt("18:00")).getBooking().id;
        busyForMaria.await(times -> times.equals(stoaAt("18:00").getBusyTimes()));
        assertEquals(BookingError.SLOT_NOT_AVAILABLE, maria.check(stoaAt("18:20")));

        assertTrue(aris.changeTime(id, stoaAt("19:00"), Actor.CUSTOMER).isSuccess());
        busyForMaria.await(times -> times.equals(stoaAt("19:00").getBusyTimes()));
        assertNull(maria.check(stoaAt("18:20")));

        assertTrue(aris.cancel(id, Actor.CUSTOMER).isSuccess());
        busyForMaria.await(List::isEmpty);
        assertTrue(maria.book(stoaAt("19:00")).isSuccess());
        assertEquals("Δεύτερη ακύρωση, άρα και δεύτερη επιστροφή, δεν γίνεται",
                BookingError.NOT_ACTIVE, aris.cancel(id, Actor.CUSTOMER).getError());
    }

    /** Οι ώρες είναι δημόσιες. Το ποιος τις έκλεισε, όχι. */
    @Test
    public void otherCustomersBooking_neverReachesThePhone() {
        int id = aris.book(stoaAt("18:00")).getBooking().id;
        maria.observeBusyTimes().await(times -> !times.isEmpty());
        assertNull(maria.observeBooking(id).get());
        assertEquals(BookingError.REFUSED, maria.cancel(id, Actor.CUSTOMER).getError());
        assertNull(maria.observeBooking(id).get());
    }

    // ----- Πελάτης και επιχείρηση -----

    @Test
    public void customerAndOwner_followTheSameBooking() throws Exception {
        maria.backend.getAccountRepository().signOut();
        Phone eleni = maria.signIn(OWNER, TestServer.PASSWORD);
        Observed<List<Booking>> calendar = new Observed<>(eleni.backend.getBookingRepository()
                .getBranchBookings(Arrays.asList(STOA, SKALA)));
        calendar.await(List::isEmpty);

        int id = aris.book(stoaAt("18:00")).getBooking().id;
        Observed<Booking> customerView = aris.observeBooking(id);
        Booking inCalendar = calendar.await(list -> list.size() == 1).get(0);
        assertEquals("Άρης Μάρκου", inCalendar.record.customerName);
        assertEquals("Στοά Barber", inCalendar.branch.name);

        assertTrue(eleni.changeTime(id, stoaAt("19:00"), Actor.BRANCH).isSuccess());
        customerView.await(booking -> booking.getStart().getHour() == 19);
        assertNull("Η αλλαγή του καταστήματος δεν μετρά", customerView.get().record.changedAt);

        startAgainAt(TUESDAY.atTime(18, 55));
        assertTrue(eleni.changeStatus(id, BookingStatus.ARRIVED).isSuccess());
        customerView.await(booking -> booking.getStatus() == BookingStatus.ARRIVED);
        assertTrue(eleni.changeStatus(id, BookingStatus.COMPLETED).isSuccess());
        customerView.await(booking -> booking.getStatus() == BookingStatus.COMPLETED);

        assertNull(aris.review(id, 5, "Εξαιρετικά!"));
        calendar.await(list -> list.get(0).review != null);
        assertEquals("Εξαιρετικά!", calendar.get().get(0).review.record.comment);
        assertEquals("Μία κράτηση, όσες αλλαγές κι αν έγιναν", 1, calendar.get().size());
        assertEquals(2, calendar.get().get(0).items.size());
    }

    /** Και σε ένα τρίτο κινητό, όπου δεν έχει συνδεθεί κανείς. */
    @Test
    public void review_isAddedToTheBranchForEveryone() throws Exception {
        maria.backend.getAccountRepository().signOut();
        Phone eleni = maria.signIn(OWNER, TestServer.PASSWORD);
        Phone guest = new Phone();
        Observed<List<Branch>> branches = guest.observeBranches();
        branches.await(list -> !list.isEmpty());
        int before = ratingOfStoa(branches.get()).getCount();

        int id = aris.book(stoaAt("18:00")).getBooking().id;
        startAgainAt(TUESDAY.atTime(18, 45));
        eleni.changeStatus(id, BookingStatus.ARRIVED);
        eleni.changeStatus(id, BookingStatus.COMPLETED);
        aris.observeBooking(id).await(booking -> booking.getStatus() == BookingStatus.COMPLETED);
        assertNull(aris.review(id, 5, "Εξαιρετικά!"));

        branches.await(list -> ratingOfStoa(list).getCount() == before + 1);
        BranchReview latest = ratingOfStoa(branches.get()).getLatest().get(0);
        assertEquals("Άρης Μ.", latest.getAuthor());
        assertEquals("Εξαιρετικά!", latest.getComment());
        guest.close();
    }

    private static BranchRating ratingOfStoa(List<Branch> branches) {
        for (Branch branch : branches) {
            if (branch.getId() == STOA) {
                return branch.getRating();
            }
        }
        throw new AssertionError("Λείπει η Στοά");
    }

    /** Ο ίδιος server με άλλη ώρα. Η βάση και τα κινητά μένουν όπως ήταν. */
    private static void startAgainAt(LocalDateTime now) throws Exception {
        TestServer.stop();
        TestServer.start(CatalogChoice.BASIC, now);
        TestApplication.getClock().set(now);
    }

    // ----- Ο ίδιος χρήστης σε δύο κινητά -----

    @Test
    public void favorites_followTheUser() {
        maria.backend.getAccountRepository().signOut();
        Phone second = maria.signIn("aris@example.com", PASSWORD);
        Observed<List<Integer>> here = aris.observeFavorites();
        Observed<List<Integer>> there = second.observeFavorites();
        FavoriteRepository favorites = aris.backend.getFavoriteRepository();

        assertTrue(favorites.setFavorite(STOA, true));
        assertTrue(favorites.setFavorite(STOA, true));
        there.await(ids -> ids.equals(Collections.singletonList(STOA)));
        assertTrue(second.backend.getFavoriteRepository().setFavorite(SKALA, true));
        here.await(ids -> ids.size() == 2);

        assertTrue(second.backend.getFavoriteRepository().setFavorite(STOA, false));
        here.await(ids -> ids.equals(Collections.singletonList(SKALA)));
    }

    @Test
    public void nextUserOfThePhone_findsNothing_butTheDataIsNotLost() {
        int id = aris.book(stoaAt("18:00")).getBooking().id;
        aris.backend.getFavoriteRepository().setFavorite(STOA, true);
        Observed<List<Booking>> bookings = aris.observeBookings();
        Observed<List<Integer>> favorites = aris.observeFavorites();
        Observed<Booking> booking = aris.observeBooking(id);
        favorites.await(ids -> ids.size() == 1);

        aris.backend.getAccountRepository().signOut();
        aris.signUp("Νέος Χρήστης", "new@example.com", PASSWORD);
        bookings.await(List::isEmpty);
        favorites.await(List::isEmpty);
        // Δεν κρύφτηκε απλώς από τη λίστα: δεν υπάρχει πια στη Room.
        Screens.waitUntil(() -> booking.get() == null);
        aris.observeBusyTimes().await(times -> times.size() == 2);

        aris.backend.getAccountRepository().signOut();
        aris.signIn("aris@example.com", PASSWORD);
        bookings.await(list -> list.size() == 1 && list.get(0).getId() == id);
        favorites.await(ids -> ids.equals(Collections.singletonList(STOA)));
    }

    // ----- Χωρίς σύνδεση -----

    @Test
    public void offlinePhone_showsTheLastCopy_andCatchesUpLater() {
        int id = aris.book(stoaAt("18:00")).getBooking().id;
        Observed<SyncStatus> status = aris.observeSyncStatus();
        Observed<List<BusyTime>> busyTimes = aris.observeBusyTimes();
        Observed<List<Branch>> branches = aris.observeBranches();
        status.await(value -> value.state == SyncStatus.State.UP_TO_DATE);
        busyTimes.await(times -> times.size() == 2);
        int published = branches.await(list -> !list.isEmpty()).size();

        aris.setConnected(false);
        TestApplication.getClock().set(SUNDAY_MORNING.plusMinutes(30));
        status.await(value -> value.state == SyncStatus.State.OFFLINE);
        assertFalse(status.get().lastUpdate.isBefore(SUNDAY_MORNING));
        assertTrue(maria.book(stoaAt("19:00")).isSuccess());
        maria.observeBusyTimes().await(times -> times.size() == 4);
        assertEquals("Δεν το ξέρει ακόμη", 2, busyTimes.get().size());
        assertEquals("Ο κατάλογος και η κράτηση μένουν", published, branches.get().size());
        assertNotNull(aris.observeBooking(id).await(booking -> true));

        aris.setConnected(true);
        status.await(value -> value.state == SyncStatus.State.UP_TO_DATE);
        busyTimes.await(times -> times.size() == 4);
    }

    @Test
    public void deadServer_neverProducesALocalBooking() throws Exception {
        TestServer.stop();
        assertEquals(BookingError.NO_CONNECTION, aris.book(stoaAt("18:00")).getError());
        assertEquals(0, aris.observeBookings().await(list -> true).size());
        assertTrue(aris.observeBusyTimes().await(times -> true).isEmpty());

        TestServer.start();
        assertTrue(aris.book(stoaAt("18:00")).isSuccess());
        assertEquals(1, aris.observeBookings().await(list -> !list.isEmpty()).size());
    }
}
