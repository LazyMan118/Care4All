package gr.care4all.app.data.repository;

import static org.junit.Assert.assertNull;

import android.content.Context;

import androidx.lifecycle.Transformations;
import androidx.test.core.app.ApplicationProvider;

import com.google.firebase.FirebaseApp;
import com.google.firebase.FirebaseOptions;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.Collections;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;

import gr.care4all.app.account.AccountError;
import gr.care4all.app.account.ProfileForm;
import gr.care4all.app.account.SignUpForm;
import gr.care4all.app.booking.Actor;
import gr.care4all.app.booking.BookingError;
import gr.care4all.app.booking.BookingRequest;
import gr.care4all.app.booking.BookingResult;
import gr.care4all.app.data.local.Booking;
import gr.care4all.app.data.model.BookingStatus;
import gr.care4all.app.data.model.Branch;
import gr.care4all.app.data.model.Service;
import gr.care4all.app.data.model.User;
import gr.care4all.app.review.ReviewDraft;
import gr.care4all.app.review.ReviewError;
import gr.care4all.app.search.BusyTime;
import gr.care4all.app.search.VisitPlan;
import gr.care4all.app.testing.Observed;
import gr.care4all.app.testing.Screens;

/**
 * Ένα ακόμη κινητό, ανεξάρτητο από την εφαρμογή που ανοίγει το Robolectric: δική του Room, δικές
 * του ρυθμίσεις και δική του σύνδεση με το Firebase. Δεν έχει οθόνες, αλλά τα repositories είναι τα
 * πραγματικά. Κάθε ενέργεια επιστρέφει αφού απαντήσει ο server.
 */
public final class Phone {

    private static int count;

    final Device device;
    final OnlineBackend backend;
    private final FirebaseApp firebase;

    public Phone() {
        Context context = ApplicationProvider.getApplicationContext();
        String name = "phone-" + (++count);
        device = new Device(context, RepositoryProvider.getClock(), name + ".db", name);
        firebase = FirebaseApp.initializeApp(context, new FirebaseOptions.Builder()
                .setProjectId("demo-care4all")
                .setApplicationId("1:1:android:1")
                .setApiKey(name)
                .build(), name);
        backend = new OnlineBackend(device, firebase);
    }

    /** Σταματά και τους listeners της Firestore. */
    public void close() {
        firebase.delete();
    }

    /** Σαν να μπήκε ή να βγήκε το κινητό από τη λειτουργία πτήσης, μόνο για τη Firestore. */
    public void setConnected(boolean connected) {
        FirebaseFirestore firestore = FirebaseFirestore.getInstance(firebase);
        if (connected) {
            firestore.enableNetwork();
        } else {
            firestore.disableNetwork();
        }
    }

    // ----- Λογαριασμός -----

    public Phone signUp(String name, String email, String password) {
        SignUpForm form = new SignUpForm(email, password, new ProfileForm(name, "", false));
        assertNull(this.<AccountError>answerOf(onResult ->
                backend.getAccountRepository().signUp(form, onResult)));
        return this;
    }

    public Phone signIn(String email, String password) {
        assertNull(this.<AccountError>answerOf(onResult ->
                backend.getAccountRepository().signIn(email, password, onResult)));
        return this;
    }

    public User getUser() {
        return new Observed<>(device.session.getUser()).await(user -> true);
    }

    // ----- Κρατήσεις -----

    public BookingResult book(VisitPlan plan) {
        return answerOf(onResult -> startBooking(plan, onResult));
    }

    /** Για δύο κινητά που πατούν το κουμπί την ίδια στιγμή: δεν περιμένει την απάντηση. */
    public void startBooking(VisitPlan plan, Consumer<BookingResult> onResult) {
        backend.getBookingRepository().confirm(new BookingRequest(
                UUID.randomUUID().toString(), getUser(), plan, false, "Οι όροι"), onResult);
    }

    public BookingError check(VisitPlan plan) {
        return answerOf(onResult -> backend.getBookingRepository().check(plan, onResult));
    }

    public BookingResult changeTime(int bookingId, VisitPlan newPlan, Actor actor) {
        return answerOf(onResult -> backend.getBookingRepository()
                .changeTime(bookingId, newPlan, actor, onResult));
    }

    public BookingResult cancel(int bookingId, Actor actor) {
        return answerOf(onResult -> backend.getBookingRepository()
                .cancel(bookingId, actor, onResult));
    }

    public BookingResult changeStatus(int bookingId, BookingStatus newStatus) {
        return answerOf(onResult -> backend.getBookingRepository()
                .changeStatus(bookingId, newStatus, onResult));
    }

    public ReviewError review(int bookingId, int rating, String comment) {
        return answerOf(onResult -> backend.getReviewRepository().submit(
                new ReviewDraft(bookingId, rating, comment, Collections.emptyList()), onResult));
    }

    // ----- Ό,τι θα έδειχναν οι οθόνες -----

    public Observed<List<Booking>> observeBookings() {
        return new Observed<>(Transformations.switchMap(device.session.getUserId(),
                backend.getBookingRepository()::getBookings));
    }

    public Observed<Booking> observeBooking(int bookingId) {
        return new Observed<>(backend.getBookingRepository().getBooking(bookingId));
    }

    public Observed<List<BusyTime>> observeBusyTimes() {
        return new Observed<>(backend.getBookingRepository().getBusyTimes());
    }

    public Observed<List<Service>> observeServices() {
        return new Observed<>(backend.getBranchRepository().getServices());
    }

    public Observed<List<Branch>> observeBranches() {
        return new Observed<>(backend.getBranchRepository().getBranches());
    }

    public Observed<List<Integer>> observeFavorites() {
        return new Observed<>(backend.getFavoriteRepository().getBranchIds());
    }

    public Observed<SyncStatus> observeSyncStatus() {
        return new Observed<>(backend.getSyncStatus());
    }

    // ----- Βοηθητικές μέθοδοι -----

    private <T> T answerOf(Consumer<Consumer<T>> action) {
        AtomicReference<T> answer = new AtomicReference<>();
        boolean[] answered = {false};
        action.accept(result -> {
            answer.set(result);
            answered[0] = true;
        });
        Screens.waitUntil(() -> answered[0]);
        return answer.get();
    }
}
