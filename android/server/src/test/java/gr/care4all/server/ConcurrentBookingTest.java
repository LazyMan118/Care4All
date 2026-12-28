package gr.care4all.server;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static gr.care4all.app.testing.TestBranches.TUESDAY;
import static gr.care4all.app.testing.TestPlans.NIKOS;
import static gr.care4all.app.testing.TestPlans.PETROS;
import static gr.care4all.app.testing.TestPlans.STOA;
import static gr.care4all.app.testing.TestPlans.rioAt;
import static gr.care4all.app.testing.TestPlans.skalaAt;
import static gr.care4all.app.testing.TestPlans.stoaAt;

import org.junit.Before;
import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.Callable;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import gr.care4all.app.booking.Actor;
import gr.care4all.app.booking.BookingRecord;
import gr.care4all.app.data.model.BookingStatus;
import gr.care4all.app.data.model.BranchRating;

/**
 * Πολλά κινητά την ίδια στιγμή. Κάθε αίτημα φεύγει από δικό του νήμα και όλα περιμένουν το ένα το
 * άλλο πριν ξεκινήσουν, ώστε οι συναλλαγές στη Firestore να πέσουν πραγματικά η μία πάνω στην άλλη.
 */
public class ConcurrentBookingTest extends ServerTest {

    private static final int CLIENTS = 6;

    private final List<TestClient> clients = new ArrayList<>();

    @Before
    public void prepareClients() throws Exception {
        prepareServer();
        for (int i = 0; i < CLIENTS; i++) {
            clients.add(signUp("client" + i + "@example.com", "Πελάτης Δοκιμής"));
        }
    }

    @Test
    public void sameSlot_isGivenToOnlyOne() throws Exception {
        List<TestClient.Answer> answers = atOnce(CLIENTS,
                i -> BookingApiTest.book(clients.get(i), "a", stoaAt("18:00")));
        assertOneWinner(answers);
    }

    /** 18:00–18:40, 18:05–18:45 ... 18:25–19:05: όλα επικαλύπτονται μεταξύ τους, αλλά μερικώς. */
    @Test
    public void partlyOverlappingSlots_areGivenToOnlyOne() throws Exception {
        List<TestClient.Answer> answers = atOnce(CLIENTS,
                i -> BookingApiTest.book(clients.get(i), "a", stoaAt("18:" + twoDigits(5 * i))));
        assertOneWinner(answers);
    }

    /** Η προστασία δεν πρέπει να διώχνει όσους δεν ενοχλούν ο ένας τον άλλον. */
    @Test
    public void differentEmployeesOrTimes_areAllAccepted() throws Exception {
        List<Callable<TestClient.Answer>> requests = Arrays.asList(
                () -> BookingApiTest.book(clients.get(0), "a", stoaAt("18:00")),
                () -> BookingApiTest.book(clients.get(1), "a", stoaAt("18:40")),
                () -> BookingApiTest.book(clients.get(2), "a", stoaAt("19:20")),
                () -> BookingApiTest.book(clients.get(3), "a", skalaAt("18:00", NIKOS)),
                () -> BookingApiTest.book(clients.get(4), "a", skalaAt("18:00", PETROS)),
                () -> BookingApiTest.book(clients.get(5), "a", rioAt("18:00")));
        Set<Integer> ids = new HashSet<>();
        for (TestClient.Answer answer : atOnce(requests.size(), i -> requests.get(i).call())) {
            ids.add(BookingApiTest.bookingFrom(answer).id);
        }
        assertEquals("Κάθε κράτηση έχει δικό της αριθμό", requests.size(), ids.size());
    }

    /** Διπλό πάτημα ή επανάληψη ενώ το πρώτο αίτημα δεν έχει τελειώσει ακόμη. */
    @Test
    public void sameRequestManyTimes_createsOneBooking() throws Exception {
        TestClient aris = clients.get(0);
        Set<Integer> ids = new HashSet<>();
        for (TestClient.Answer answer : atOnce(CLIENTS,
                i -> BookingApiTest.book(aris, "same", stoaAt("18:00")))) {
            ids.add(BookingApiTest.bookingFrom(answer).id);
        }
        assertEquals(1, ids.size());
        assertEquals(1, TestEmulators.count("bookings"));
    }

    @Test
    public void manyCancellations_refundOnce() throws Exception {
        TestClient aris = clients.get(0);
        int id = BookingApiTest.bookingFrom(
                BookingApiTest.book(aris, "a", stoaAt("18:00"))).id;
        int refunds = 0;
        for (TestClient.Answer answer : atOnce(CLIENTS,
                i -> BookingApiTest.cancel(aris, id, Actor.CUSTOMER))) {
            if (answer.status == 200) {
                refunds += BookingApiTest.bookingFrom(answer).refundedCents;
            } else {
                assertEquals("NOT_ACTIVE", answer.getError());
            }
        }
        assertEquals(500, refunds);
        assertEquals(200, BookingApiTest.check(clients.get(1), stoaAt("18:00")).status);
    }

    /** Δύο κρατήσεις μετακινούνται στην ίδια ώρα: η μία πετυχαίνει και η άλλη μένει όπου ήταν. */
    @Test
    public void twoChangesToTheSameSlot_moveOnlyOne() throws Exception {
        List<String> oldTimes = Arrays.asList("18:00", "18:40");
        List<Integer> ids = new ArrayList<>();
        for (int i = 0; i < 2; i++) {
            ids.add(BookingApiTest.bookingFrom(BookingApiTest.book(
                    clients.get(i), "a", stoaAt(oldTimes.get(i)))).id);
        }
        List<TestClient.Answer> answers = atOnce(2, i -> BookingApiTest.changeTime(
                clients.get(i), ids.get(i), stoaAt("19:20"), Actor.CUSTOMER));
        int winner = assertOneWinner(answers);

        TestClient other = clients.get(5);
        assertEquals("Η ώρα του νικητή ελευθερώθηκε", 200,
                BookingApiTest.check(other, stoaAt(oldTimes.get(winner))).status);
        assertEquals("Η ώρα του άλλου είναι ακόμη δική του", 409,
                BookingApiTest.check(other, stoaAt(oldTimes.get(1 - winner))).status);
    }

    /** Έξι πελάτες του ίδιου καταστήματος: στον μέσο όρο πρέπει να μετρήσουν όλοι. */
    @Test
    public void reviewsOfTheSameBranch_areAllCounted() throws Exception {
        BranchRating before = TestEmulators.readBranch(STOA).getRating();
        List<String> times = Arrays.asList("09:30", "10:10", "10:50", "18:00", "18:40", "19:20");
        List<Integer> ids = new ArrayList<>();
        for (int i = 0; i < CLIENTS; i++) {
            ids.add(BookingApiTest.bookingFrom(BookingApiTest.book(
                    clients.get(i), "a", stoaAt(times.get(i)))).id);
        }
        clock.set(TUESDAY.atTime(20, 0));
        TestClient owner = owner();
        for (int id : ids) {
            for (BookingStatus status
                    : new BookingStatus[]{BookingStatus.ARRIVED, BookingStatus.COMPLETED}) {
                assertEquals(200, BookingApiTest.changeStatus(owner, id, status).status);
            }
        }

        for (TestClient.Answer answer : atOnce(CLIENTS,
                i -> BookingApiTest.review(clients.get(i), ids.get(i), 1))) {
            assertEquals(200, answer.status);
        }
        BranchRating after = TestEmulators.readBranch(STOA).getRating();
        assertEquals(before.getCount() + CLIENTS, after.getCount());
        assertEquals((before.getAverage() * before.getCount() + CLIENTS) / after.getCount(),
                after.getAverage(), 0.0001);
    }

    // ----- Βοηθητικές μέθοδοι -----

    private interface Request {
        TestClient.Answer send(int index) throws Exception;
    }

    private static List<TestClient.Answer> atOnce(int count, Request request) throws Exception {
        ExecutorService threads = Executors.newFixedThreadPool(count);
        CyclicBarrier start = new CyclicBarrier(count);
        List<Future<TestClient.Answer>> futures = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            int index = i;
            futures.add(threads.submit(() -> {
                start.await();
                return request.send(index);
            }));
        }
        List<TestClient.Answer> answers = new ArrayList<>();
        for (Future<TestClient.Answer> future : futures) {
            answers.add(future.get());
        }
        threads.shutdown();
        return answers;
    }

    /** Επιστρέφει τη θέση εκείνου που πέτυχε, αφού ελέγξει ότι όλοι οι άλλοι απορρίφθηκαν. */
    private static int assertOneWinner(List<TestClient.Answer> answers) {
        int winner = -1;
        for (int i = 0; i < answers.size(); i++) {
            TestClient.Answer answer = answers.get(i);
            if (answer.status == 200) {
                assertEquals("Δύο κρατήσεις για την ίδια ώρα", -1, winner);
                winner = i;
                BookingRecord booking = BookingApiTest.bookingFrom(answer);
                assertEquals(2, booking.getBusyTimes().size());
            } else {
                assertEquals("SLOT_NOT_AVAILABLE", answer.getError());
            }
        }
        assertTrue("Δεν πέτυχε κανείς", winner >= 0);
        return winner;
    }

    private static String twoDigits(int number) {
        return number < 10 ? "0" + number : String.valueOf(number);
    }
}
