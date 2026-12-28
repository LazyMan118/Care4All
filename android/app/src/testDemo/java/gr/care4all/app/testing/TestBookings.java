package gr.care4all.app.testing;

import static org.junit.Assert.assertTrue;

import java.time.LocalTime;
import java.util.concurrent.atomic.AtomicReference;

import gr.care4all.app.booking.Actor;
import gr.care4all.app.booking.BookingRequest;
import gr.care4all.app.booking.BookingResult;
import gr.care4all.app.catalog.SampleData;
import gr.care4all.app.data.model.Branch;
import gr.care4all.app.data.model.User;
import gr.care4all.app.data.repository.RepositoryProvider;
import gr.care4all.app.search.VisitPlan;
import gr.care4all.app.search.VisitPlanner;

/** Κρατήσεις στη Σκάλα Barber την Τρίτη των δοκιμών, με το repository της εφαρμογής. */
public final class TestBookings {

    public static final int SKALA = 2;

    private TestBookings() {
    }

    /** Συνδέει τον χρήστη, κλείνει κούρεμα και γένια και επιστρέφει το id της κράτησης. */
    public static int book(User user, String start) {
        TestUsers.signIn(user);
        BookingResult result = confirm(user, planAt(start));
        assertTrue(result.isSuccess());
        return result.getBooking().id;
    }

    public static BookingResult confirm(User user, VisitPlan plan) {
        AtomicReference<BookingResult> answer = new AtomicReference<>();
        RepositoryProvider.getBookingRepository().confirm(new BookingRequest(
                "test-" + user.getId() + plan.getStart(), user, plan, false, "όροι"),
                answer::set);
        return await(answer);
    }

    public static void changeTime(int bookingId, String newStart) {
        AtomicReference<BookingResult> answer = new AtomicReference<>();
        RepositoryProvider.getBookingRepository().changeTime(
                bookingId, planAt(newStart), Actor.CUSTOMER, answer::set);
        assertTrue(await(answer).isSuccess());
    }

    public static void cancel(int bookingId, Actor actor) {
        AtomicReference<BookingResult> answer = new AtomicReference<>();
        RepositoryProvider.getBookingRepository().cancel(bookingId, actor, answer::set);
        assertTrue(await(answer).isSuccess());
    }

    /** Το πρόγραμμα που αρχίζει την ώρα αυτή όταν το κατάστημα είναι άδειο. */
    public static VisitPlan planAt(String start) {
        for (Branch branch : SampleData.createBranches()) {
            if (branch.getId() == SKALA) {
                for (VisitPlan plan : new VisitPlanner().findPlans(branch,
                        TestBranches.patrasSearch(), null, TestBranches.noBookings())) {
                    if (plan.getStart().equals(LocalTime.parse(start))) {
                        return plan;
                    }
                }
            }
        }
        throw new AssertionError("Δεν υπάρχει ώρα " + start);
    }

    private static BookingResult await(AtomicReference<BookingResult> answer) {
        Screens.waitUntil(() -> answer.get() != null);
        return answer.get();
    }
}
