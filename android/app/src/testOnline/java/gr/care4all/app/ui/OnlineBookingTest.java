package gr.care4all.app.ui;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.robolectric.Shadows.shadowOf;
import static gr.care4all.app.testing.Screens.click;
import static gr.care4all.app.testing.Screens.clickDialogButton;
import static gr.care4all.app.testing.Screens.count;
import static gr.care4all.app.testing.Screens.dialog;
import static gr.care4all.app.testing.Screens.isVisible;
import static gr.care4all.app.testing.Screens.nextIntent;
import static gr.care4all.app.testing.Screens.open;
import static gr.care4all.app.testing.Screens.openNext;
import static gr.care4all.app.testing.Screens.row;
import static gr.care4all.app.testing.Screens.rowText;
import static gr.care4all.app.testing.Screens.text;
import static gr.care4all.app.testing.Screens.waitForText;
import static gr.care4all.app.testing.Screens.waitUntil;
import static gr.care4all.app.testing.TestBranches.TUESDAY;
import static gr.care4all.app.testing.TestBranches.patrasSearch;
import static gr.care4all.app.testing.TestPlans.SKALA;
import static gr.care4all.app.testing.TestPlans.STOA;
import static gr.care4all.app.testing.TestPlans.stoaAt;

import android.app.Activity;
import android.content.Intent;
import android.widget.EditText;
import android.widget.RatingBar;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;

import com.google.firebase.firestore.FirebaseFirestore;

import org.junit.After;
import org.junit.Test;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.shadows.ShadowDialog;
import org.robolectric.shadows.ShadowLog;
import org.robolectric.shadows.ShadowToast;

import java.time.LocalDateTime;

import gr.care4all.app.R;
import gr.care4all.app.booking.Actor;
import gr.care4all.app.catalog.CatalogChoice;
import gr.care4all.app.data.model.BookingStatus;
import gr.care4all.app.data.repository.Phone;
import gr.care4all.app.data.repository.RepositoryProvider;
import gr.care4all.app.search.VisitPlan;
import gr.care4all.app.testing.OnlineTest;
import gr.care4all.app.testing.TestApplication;
import gr.care4all.app.testing.TestEmulators;
import gr.care4all.app.testing.TestServer;
import gr.care4all.app.ui.account.SignInActivity;
import gr.care4all.app.ui.account.SignUpActivity;
import gr.care4all.app.ui.bookings.BookingConfirmationActivity;
import gr.care4all.app.ui.bookings.BookingDetailsActivity;
import gr.care4all.app.ui.bookings.BookingsActivity;
import gr.care4all.app.ui.bookings.ReviewActivity;
import gr.care4all.app.ui.checkout.CheckoutActivity;
import gr.care4all.app.ui.common.BookingExtras;
import gr.care4all.app.ui.common.SearchExtras;
import gr.care4all.app.ui.favorites.FavoritesActivity;
import gr.care4all.app.ui.home.HomeActivity;
import gr.care4all.app.ui.results.SearchResultsActivity;
import gr.care4all.app.ui.time.TimeSelectionActivity;

/** Η κράτηση της έκδοσης online από τις οθόνες, με δεύτερο κινητό που δρα την ίδια ώρα. */
public class OnlineBookingTest extends OnlineTest {

    private static final String ARIS = "aris@example.com";
    private static final String OWNER = "eleni@example.com";
    private static final LocalDateTime AFTER_VISIT = TUESDAY.atTime(18, 45);

    private Phone other;

    @After
    public void closeOtherPhone() {
        if (other != null) {
            other.close();
        }
    }

    // ----- Επισκέπτης -> εγγραφή -> κράτηση -----

    @Test
    public void guest_signsUpAndReturnsToTheSameChoice() throws Exception {
        TimeSelectionActivity times = openTimes();
        waitForText(times, R.id.totalDetailText, "18:00 – 18:40");
        click(times, R.id.nextButton);
        CheckoutActivity checkout = openNext(times, CheckoutActivity.class).get();
        waitForText(checkout, R.id.customerText, "Δεν έχεις συνδεθεί ακόμη.");

        click(checkout, R.id.confirmButton);
        Intent signInIntent = nextIntent(checkout, SignInActivity.class);
        SignInActivity signIn = open(SignInActivity.class, signInIntent).get();
        click(signIn, R.id.signUpButton);
        Intent signUpIntent = nextIntent(signIn, SignUpActivity.class);
        signUp("Άρης Μάρκου", ARIS);
        shadowOf(signIn).receiveResult(signUpIntent, Activity.RESULT_OK, null);
        waitUntil(signIn::isFinishing);
        shadowOf(checkout).receiveResult(signInIntent, Activity.RESULT_OK, null);

        waitForText(checkout, R.id.customerText, "Κράτηση στο όνομα Άρης Μάρκου");
        waitUntil(() -> checkout.findViewById(
                com.google.android.material.R.id.snackbar_text) != null);
        assertEquals("Η σύνδεση δεν κλείνει μόνη της ραντεβού", 0,
                TestEmulators.count("bookings"));

        click(checkout, R.id.confirmButton);
        waitForConfirmation(checkout);
        BookingConfirmationActivity confirmation =
                openNext(checkout, BookingConfirmationActivity.class).get();
        waitForText(confirmation, R.id.titleText, "Το ραντεβού κλείστηκε!");
        assertEquals(1, TestEmulators.count("bookings"));

        BookingsActivity bookings = open(BookingsActivity.class).get();
        waitUntil(() -> count(bookings, R.id.bookingsList) == 1);
        assertEquals("Στοά Barber", rowText(bookings, R.id.bookingsList, 0, R.id.summaryName));
    }

    // ----- Ο άλλος πελάτης -----

    @Test
    public void timeTakenByAnother_disappearsFromTheOpenScreen() {
        TimeSelectionActivity times = openTimes();
        waitForText(times, R.id.totalDetailText, "18:00 – 18:40");
        other = new Phone().signUp("Μαρία Δήμου", "maria@example.com", PASSWORD);
        int id = other.book(stoaAt("18:00")).getBooking().id;

        waitUntil(() -> !times.findViewById(R.id.nextButton).isEnabled());
        assertTrue(isVisible(times, R.id.messageText));
        other.cancel(id, Actor.CUSTOMER);
        waitUntil(() -> times.findViewById(R.id.nextButton).isEnabled());
        assertEquals("18:00 – 18:40", text(times, R.id.totalDetailText));
    }

    @Test
    public void search_followsTheBookingsOfOthers() {
        SearchResultsActivity results = open(SearchResultsActivity.class,
                new Intent(RuntimeEnvironment.getApplication(), SearchResultsActivity.class)
                        .putExtra(SearchExtras.CRITERIA, patrasSearch())).get();
        waitForText(results, R.id.countText, "2 από 5 διαθέσιμα");
        other = new Phone().signUp("Μαρία Δήμου", "maria@example.com", PASSWORD);
        other.book(stoaAt("18:00"));
        waitForText(results, R.id.countText, "1 από 5 διαθέσιμα");
    }

    // ----- Χωρίς server ή χωρίς σύνδεση -----

    @Test
    public void withoutServer_theBookingIsNotInvented_andOneRetryIsEnough() throws Exception {
        signUp("Άρης Μάρκου", ARIS);
        CheckoutActivity checkout = openCheckout();
        TestServer.stop();
        click(checkout, R.id.confirmButton);
        waitUntil(() -> ShadowDialog.getLatestDialog() != null);
        TextView title = dialog().findViewById(androidx.appcompat.R.id.alertTitle);
        assertEquals("Η κράτηση δεν επιβεβαιώθηκε", title.getText().toString());
        clickDialogButton(AlertDialog.BUTTON_POSITIVE);
        assertFalse("Η σύνοψη μένει ανοιχτή", checkout.isFinishing());
        assertTrue(checkout.findViewById(R.id.confirmButton).isEnabled());
        assertEquals(0, TestEmulators.count("bookings"));

        TestServer.start();
        click(checkout, R.id.confirmButton);
        waitForConfirmation(checkout);
        assertEquals(1, TestEmulators.count("bookings"));
    }

    /** Η αλλαγή έγινε αλλά χάθηκε η απάντηση. Η οθόνη το μαθαίνει όταν επιστρέψει η σύνδεση. */
    @Test
    public void lostAnswerToAChange_isCompletedByTheSync() throws Exception {
        signUp("Άρης Μάρκου", ARIS);
        BookingDetailsActivity details = openDetails(bookStoa());
        click(details, R.id.changeTimeButton);
        TimeSelectionActivity times = openNext(details, TimeSelectionActivity.class).get();
        waitUntil(() -> count(times, R.id.timesList) > 0);
        FirebaseFirestore.getInstance().disableNetwork();
        TestServer.stop();
        click(times, R.id.nextButton);
        VisitPlan newPlan = stoaAt(text(times, R.id.totalDetailText).substring(0, 5));
        clickDialogButton(AlertDialog.BUTTON_POSITIVE);
        waitForDialog("Η αλλαγή δεν επιβεβαιώθηκε");
        clickDialogButton(AlertDialog.BUTTON_POSITIVE);
        assertFalse("Μπορεί να δοκιμάσει ξανά", times.isFinishing());
        assertTrue(times.findViewById(R.id.nextButton).isEnabled());

        // Το αίτημα το εκτελεί ο server για λογαριασμό του ίδιου χρήστη, σαν να είχε φτάσει.
        TestServer.start();
        other = new Phone().signIn(ARIS, PASSWORD);
        int id = other.observeBookings().await(list -> list.size() == 1).get(0).getId();
        assertTrue(other.changeTime(id, newPlan, Actor.CUSTOMER).isSuccess());
        FirebaseFirestore.getInstance().enableNetwork();
        waitUntil(() -> shadowOf(times).peekNextStartedActivity() != null);
        openNext(times, BookingConfirmationActivity.class);
    }

    @Test
    public void cancelWithoutServer_isNotCalledFailed_andOneRetryIsEnough() throws Exception {
        signUp("Άρης Μάρκου", ARIS);
        BookingDetailsActivity details = openDetails(bookStoa());
        TestServer.stop();
        click(details, R.id.cancelButton);
        clickDialogButton(AlertDialog.BUTTON_POSITIVE);
        waitForDialog("Η ακύρωση δεν επιβεβαιώθηκε");
        clickDialogButton(AlertDialog.BUTTON_POSITIVE);
        assertEquals("Επιβεβαιωμένη", text(details, R.id.statusText));

        TestServer.start();
        click(details, R.id.cancelButton);
        clickDialogButton(AlertDialog.BUTTON_POSITIVE);
        waitForText(details, R.id.statusText, "Ακυρώθηκε");
    }

    @Test
    public void reviewWithoutServer_keepsWhatTheCustomerWrote() throws Exception {
        signUp("Άρης Μάρκου", ARIS);
        int id = bookStoa();
        completeVisit(id);
        ReviewActivity review = open(ReviewActivity.class, ReviewActivity.createIntent(
                RuntimeEnvironment.getApplication(), id)).get();
        waitUntil(() -> isVisible(review, R.id.submitButton));
        ((RatingBar) review.findViewById(R.id.ratingBar)).setRating(4);
        ((EditText) review.findViewById(R.id.commentInput)).setText("Πολύ καλή δουλειά");

        TestServer.stop();
        click(review, R.id.submitButton);
        waitForDialog("Η αξιολόγηση δεν επιβεβαιώθηκε");
        clickDialogButton(AlertDialog.BUTTON_POSITIVE);
        assertEquals("Πολύ καλή δουλειά", text(review, R.id.commentInput));

        TestServer.start(CatalogChoice.BASIC, AFTER_VISIT);
        click(review, R.id.submitButton);
        waitUntil(review::isFinishing);
        assertEquals("Ευχαριστούμε! Η αξιολόγηση αποθηκεύτηκε.",
                ShadowToast.getTextOfLatestToast());
    }

    @Test
    public void offlineScreens_showTheCopyAndSayHowOldItIs() {
        signUp("Άρης Μάρκου", ARIS);
        CheckoutActivity checkout = openCheckout();
        click(checkout, R.id.confirmButton);
        waitForConfirmation(checkout);

        BookingsActivity bookings = open(BookingsActivity.class).get();
        waitUntil(() -> count(bookings, R.id.bookingsList) == 1);
        waitUntil(() -> !isVisible(bookings, R.id.syncBanner));
        FirebaseFirestore.getInstance().disableNetwork();
        waitForText(bookings, R.id.syncBanner, "Χωρίς σύνδεση. Τελευταία ενημέρωση:"
                + " Κυριακή 27 Δεκ στις 10:00. Δεν γίνονται κρατήσεις ή αλλαγές.");
        assertTrue(isVisible(bookings, R.id.syncBanner));
        assertEquals(1, count(bookings, R.id.bookingsList));

        FirebaseFirestore.getInstance().enableNetwork();
        waitUntil(() -> !isVisible(bookings, R.id.syncBanner));
    }

    @Test
    public void expiredSession_leavesTheCheckoutOpenForSignIn() throws Exception {
        signUp("Άρης Μάρκου", ARIS);
        CheckoutActivity checkout = openCheckout();
        waitForText(checkout, R.id.customerText, "Κράτηση στο όνομα Άρης Μάρκου");
        // Το Firebase σημειώνει τη στιγμή της αλλαγής με ακρίβεια δευτερολέπτου.
        Thread.sleep(1100);
        TestEmulators.changePasswordElsewhere(ARIS, PASSWORD, "another-password");

        click(checkout, R.id.confirmButton);
        waitForText(checkout, R.id.customerText, "Δεν έχεις συνδεθεί ακόμη.");
        assertEquals("Η σύνδεσή σου έληξε. Συνδέσου ξανά.", ShadowToast.getTextOfLatestToast());
        assertFalse(checkout.isFinishing());
        assertEquals(0, TestEmulators.count("bookings"));
        click(checkout, R.id.confirmButton);
        nextIntent(checkout, SignInActivity.class);
    }

    // ----- Διάγνωση -----

    /** Το κινητό και ο server γράφουν την ίδια γραμμή, χωρίς να λένε ποιος ήταν ο πελάτης. */
    @Test
    public void refusedBooking_isFoundInBothLogs() {
        signUp("Άρης Μάρκου", ARIS);
        CheckoutActivity checkout = openCheckout();
        other = new Phone().signUp("Μαρία Δήμου", "maria@example.com", PASSWORD);
        assertTrue(other.book(stoaAt("18:00")).isSuccess());
        click(checkout, R.id.confirmButton);
        waitForDialog("Η κράτηση δεν έγινε");

        StringBuilder logcat = new StringBuilder();
        String refusal = "";
        for (ShadowLog.LogItem line : ShadowLog.getLogsForTag("Care4All")) {
            logcat.append(line.msg).append('\n');
            if (line.msg.endsWith("POST /bookings: 409 SLOT_NOT_AVAILABLE")) {
                refusal = line.msg;
            }
        }
        assertTrue(logcat.toString(), refusal.startsWith("Αίτημα "));
        assertTrue(TestServer.getConsole(), TestServer.getConsole().contains(refusal));
        for (String personal : new String[] {"example.com", "Άρης", "Μαρία", PASSWORD}) {
            assertFalse(logcat.toString().contains(personal));
            assertFalse(TestServer.getConsole().contains(personal));
        }
    }

    // ----- Αγαπημένα -----

    @Test
    public void favorite_leavesTheListOnlyAfterTheServerAgrees() throws Exception {
        signUp("Άρης Μάρκου", ARIS);
        RepositoryProvider.getFavoriteRepository().setFavorite(SKALA, true);
        FavoritesActivity favorites = open(FavoritesActivity.class).get();
        waitUntil(() -> count(favorites, R.id.favoritesList) == 1);

        TestServer.stop();
        clickHeart(favorites);
        waitUntil(() -> ShadowToast.getLatestToast() != null);
        assertEquals("Το αγαπημένο δεν αποθηκεύτηκε. Δες τη σύνδεσή σου και δοκίμασε ξανά.",
                ShadowToast.getTextOfLatestToast());
        assertEquals(1, count(favorites, R.id.favoritesList));

        TestServer.start();
        clickHeart(favorites);
        waitUntil(() -> count(favorites, R.id.favoritesList) == 0);
        assertEquals("Αφαιρέθηκε: Σκάλα Barber",
                text(favorites, com.google.android.material.R.id.snackbar_text));
    }

    // ----- Βοηθητικές μέθοδοι -----

    private static TimeSelectionActivity openTimes() {
        return open(TimeSelectionActivity.class, TimeSelectionActivity.createIntent(
                RuntimeEnvironment.getApplication(), STOA, patrasSearch())).get();
    }

    private static CheckoutActivity openCheckout() {
        CheckoutActivity checkout = open(CheckoutActivity.class, CheckoutActivity.createIntent(
                RuntimeEnvironment.getApplication(), stoaAt("18:00"))).get();
        waitForText(checkout, R.id.confirmButton, "Πληρωμή 5 € και κράτηση");
        return checkout;
    }

    /** Κράτηση του συνδεδεμένου χρήστη στη Στοά, Τρίτη 18:00. Επιστρέφει το id της. */
    private static int bookStoa() {
        CheckoutActivity checkout = openCheckout();
        click(checkout, R.id.confirmButton);
        waitForConfirmation(checkout);
        int id = nextIntent(checkout, BookingConfirmationActivity.class)
                .getIntExtra(BookingExtras.BOOKING_ID, 0);
        nextIntent(checkout, HomeActivity.class); // Μένει κάτω από την επιβεβαίωση.
        return id;
    }

    private static BookingDetailsActivity openDetails(int bookingId) {
        BookingDetailsActivity details = open(BookingDetailsActivity.class,
                BookingDetailsActivity.createIntent(
                        RuntimeEnvironment.getApplication(), bookingId)).get();
        waitForText(details, R.id.codeText, "Κράτηση CA-" + bookingId);
        return details;
    }

    /** Η ώρα του ραντεβού πέρασε και η ιδιοκτήτρια δηλώνει ότι η επίσκεψη ολοκληρώθηκε. */
    private void completeVisit(int bookingId) throws Exception {
        TestServer.stop();
        TestServer.start(CatalogChoice.BASIC, AFTER_VISIT);
        TestApplication.getClock().set(AFTER_VISIT);
        other = new Phone().signIn(OWNER, TestServer.PASSWORD);
        assertTrue(other.changeStatus(bookingId, BookingStatus.ARRIVED).isSuccess());
        assertTrue(other.changeStatus(bookingId, BookingStatus.COMPLETED).isSuccess());
    }

    private static void waitForDialog(String title) {
        waitUntil(() -> {
            AlertDialog dialog = (AlertDialog) ShadowDialog.getLatestDialog();
            TextView view = dialog == null ? null
                    : dialog.findViewById(androidx.appcompat.R.id.alertTitle);
            return view != null && title.contentEquals(view.getText());
        });
    }

    /** Η σύνοψη ζητά την επόμενη οθόνη μόνο αφού ο server επιστρέψει την κράτηση. */
    private static void waitForConfirmation(CheckoutActivity checkout) {
        waitUntil(() -> shadowOf(checkout).peekNextStartedActivity() != null);
    }

    private static void clickHeart(FavoritesActivity favorites) {
        row(favorites, R.id.favoritesList, 0).findViewById(R.id.favoriteButton).performClick();
    }
}
