package gr.care4all.app.ui;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.robolectric.Shadows.shadowOf;
import static gr.care4all.app.testing.Screens.click;
import static gr.care4all.app.testing.Screens.clickDialogButton;
import static gr.care4all.app.testing.Screens.count;
import static gr.care4all.app.testing.Screens.dialog;
import static gr.care4all.app.testing.Screens.idle;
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

import android.Manifest;
import android.content.Intent;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;
import androidx.core.content.IntentCompat;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.shadows.ShadowDialog;
import org.robolectric.shadows.ShadowLog;

import gr.care4all.app.R;
import gr.care4all.app.data.model.User;
import gr.care4all.app.data.repository.DemoUsers;
import gr.care4all.app.search.VisitPlan;
import gr.care4all.app.testing.TestApplication;
import gr.care4all.app.testing.TestBookings;
import gr.care4all.app.testing.TestUsers;
import gr.care4all.app.ui.bookings.BookingConfirmationActivity;
import gr.care4all.app.ui.bookings.BookingDetailsActivity;
import gr.care4all.app.ui.bookings.BookingsActivity;
import gr.care4all.app.ui.branch.BranchActivity;
import gr.care4all.app.ui.checkout.CheckoutActivity;
import gr.care4all.app.ui.common.BookingExtras;
import gr.care4all.app.ui.common.SearchExtras;
import gr.care4all.app.ui.home.HomeActivity;
import gr.care4all.app.ui.results.SearchResultsActivity;
import gr.care4all.app.ui.time.TimeSelectionActivity;

/**
 * Η διαδρομή από τα αποτελέσματα μέχρι την κράτηση, την αλλαγή ώρας και την ακύρωση.
 *
 * Τρέχουν οι πραγματικές Activities και η πραγματική Room, αλλά μέσα στο Robolectric και όχι σε
 * κινητό. Το ρολόι δείχνει Κυριακή 27/12/2026, 10:00.
 */
@RunWith(RobolectricTestRunner.class)
public class BookingFlowTest {

    private static final User ARIS = DemoUsers.ARIS;
    private static final User MARIA = DemoUsers.MARIA;

    // ----- C06 -> C08 -> C09 -> C10 -> C11 -----

    @Test
    public void fromResultsToSavedBooking() {
        shadowOf(RuntimeEnvironment.getApplication())
                .grantPermissions(Manifest.permission.POST_NOTIFICATIONS);
        TestUsers.signIn(ARIS);
        SearchResultsActivity results = openResults();
        assertEquals("Σκάλα Barber", rowText(results, R.id.resultsList, 1, R.id.nameText));
        row(results, R.id.resultsList, 1).performClick();

        BranchActivity branch = openNext(results, BranchActivity.class).get();
        waitForText(branch, R.id.nameText, "Σκάλα Barber");
        assertEquals("Τρίτη 09:00 – 14:00 / 17:30 – 21:00", text(branch, R.id.hoursText));
        assertEquals("23 €", text(branch, R.id.totalText));
        assertEquals("1 / 2", text(branch, R.id.photoCountText));
        click(branch, R.id.nextButton);

        TimeSelectionActivity times = openNext(branch, TimeSelectionActivity.class).get();
        waitForText(times, R.id.totalDetailText, "17:30 – 18:05");
        // 17:30 έως 18:25 ανά 5 λεπτά: η τελευταία επίσκεψη τελειώνει ακριβώς στις 19:00.
        assertEquals(12, count(times, R.id.timesList));
        click(times, R.id.nextButton);

        CheckoutActivity checkout = openNext(times, CheckoutActivity.class).get();
        waitForText(checkout, R.id.confirmButton, "Πληρωμή 2,30 € και κράτηση");
        assertEquals("Προκαταβολή 2,30 €\nΥπόλοιπο 20,70 € στο κατάστημα",
                text(checkout, R.id.payDepositRadio));
        click(checkout, R.id.confirmButton);
        waitUntil(() -> shadowOf(checkout).peekNextStartedActivity() != null);
        BookingConfirmationActivity confirmation =
                openNext(checkout, BookingConfirmationActivity.class).get();
        // Κάτω από την επιβεβαίωση μένει μόνο η αρχική: το CLEAR_TOP κλείνει τις ενδιάμεσες οθόνες.
        Intent home = nextIntent(checkout, HomeActivity.class);
        assertTrue((home.getFlags() & Intent.FLAG_ACTIVITY_CLEAR_TOP) != 0);
        waitForText(confirmation, R.id.whenText, "Τρίτη 29 Δεκεμβρίου στις 17:30");
        click(confirmation, R.id.myBookingsButton);

        BookingsActivity bookings = openNext(confirmation, BookingsActivity.class).get();
        waitUntil(() -> count(bookings, R.id.bookingsList) == 1);
        assertEquals("CA-2907", rowText(bookings, R.id.bookingsList, 0, R.id.codeText));
    }

    @Test
    public void doubleTap_createsOneBooking() {
        TestUsers.signIn(ARIS);
        ActivityController<CheckoutActivity> controller = openCheckout();
        CheckoutActivity checkout = controller.get();
        checkout.findViewById(R.id.confirmButton).performClick();
        checkout.findViewById(R.id.confirmButton).performClick();
        waitUntil(() -> shadowOf(checkout).peekNextStartedActivity() != null);
        assertFalse(checkout.findViewById(R.id.confirmButton).isEnabled());

        BookingsActivity bookings = open(BookingsActivity.class).get();
        waitUntil(() -> count(bookings, R.id.bookingsList) > 0);
        assertEquals(1, count(bookings, R.id.bookingsList));
    }

    @Test
    public void fullPayment_isRememberedAfterRotation() {
        ActivityController<CheckoutActivity> controller = openCheckout();
        click(controller.get(), R.id.payFullRadio);
        assertEquals("Πληρωμή 23 € και κράτηση", text(controller.get(), R.id.confirmButton));

        controller.recreate();
        idle();

        assertEquals("Πληρωμή 23 € και κράτηση", text(controller.get(), R.id.confirmButton));
    }

    // ----- Επιλογές στην C09 -----

    @Test
    public void chosenEmployeeAndTime_surviveRotation() {
        ActivityController<TimeSelectionActivity> controller = openTimes();
        waitForText(controller.get(), R.id.totalDetailText, "17:30 – 18:05");

        // Ο Πέτρος αρχίζει στις 18:00, άρα η ώρα 17:30 δεν ισχύει πια.
        row(controller.get(), R.id.employeesList, 2).performClick();
        waitUntil(() -> count(controller.get(), R.id.timesList) == 6);
        assertTrue(isVisible(controller.get(), R.id.messageText));
        assertFalse(controller.get().findViewById(R.id.nextButton).isEnabled());

        row(controller.get(), R.id.timesList, 1).performClick();
        idle();
        assertEquals("18:05 – 18:40", text(controller.get(), R.id.totalDetailText));

        controller.recreate();
        waitForText(controller.get(), R.id.totalDetailText, "18:05 – 18:40");
        assertEquals(6, count(controller.get(), R.id.timesList));
    }

    @Test
    public void lostSlot_keepsChoicesAndShowsAlternatives() {
        TimeSelectionActivity times = openTimes().get();
        row(times, R.id.employeesList, 2).performClick();
        waitUntil(() -> count(times, R.id.timesList) == 6);
        row(times, R.id.timesList, 0).performClick();
        idle();
        click(times, R.id.nextButton);
        TestUsers.signIn(ARIS);
        CheckoutActivity checkout = openNext(times, CheckoutActivity.class).get();

        // Στο μεταξύ η Μαρία κλείνει τον Πέτρο 18:00 – 18:35.
        VisitPlan samePlan = IntentCompat.getSerializableExtra(
                checkout.getIntent(), BookingExtras.PLAN, VisitPlan.class);
        assertTrue(TestBookings.confirm(MARIA, samePlan).isSuccess());

        waitUntil(() -> checkout.findViewById(R.id.confirmButton).isEnabled());
        click(checkout, R.id.confirmButton);
        waitUntil(() -> ShadowDialog.getLatestDialog() != null);
        TextView title = dialog().findViewById(androidx.appcompat.R.id.alertTitle);
        assertEquals("Η κράτηση δεν έγινε", title.getText().toString());
        assertEquals("Ο λόγος μένει και στο Logcat", "CheckoutActivity: SLOT_NOT_AVAILABLE",
                ShadowLog.getLogsForTag("Care4All").get(0).msg);
        clickDialogButton(AlertDialog.BUTTON_POSITIVE);
        assertTrue(checkout.isFinishing());

        // Μένει ο Πέτρος και από τις 6 ώρες έναρξης δεν χωρά πια καμία ως τις 19:00.
        waitUntil(() -> count(times, R.id.timesList) == 0);
        assertTrue(isVisible(times, R.id.messageText));
        // Χωρίς προτίμηση ο Νίκος μπορεί ακόμη την αρχική ώρα.
        row(times, R.id.employeesList, 0).performClick();
        waitForText(times, R.id.totalDetailText, "18:00 – 18:35");
    }

    // ----- Διαχείριση κράτησης -----

    @Test
    public void changeTime_movesBookingOnce() {
        BookingDetailsActivity details = openDetails(bookSkala());
        click(details, R.id.changeTimeButton);

        TimeSelectionActivity times = openNext(details, TimeSelectionActivity.class).get();
        waitUntil(() -> count(times, R.id.timesList) > 0);
        times.findViewById(R.id.nextButton).performClick();
        String newTime = text(times, R.id.totalDetailText);
        clickDialogButton(AlertDialog.BUTTON_POSITIVE);
        waitUntil(() -> shadowOf(times).peekNextStartedActivity() != null);

        // Η C26 είναι ακόμη ανοιχτή από κάτω και ενημερώνεται μόνη της από τη Room.
        waitUntil(() -> text(details, R.id.whenText).endsWith(newTime));
        assertFalse(isVisible(details, R.id.changeTimeButton));
        assertTrue(isVisible(details, R.id.cancelButton));
        assertEquals("Η ώρα έχει αλλάξει ήδη μία φορά. Δεύτερη αλλαγή δεν επιτρέπεται.",
                text(details, R.id.statusNoteText));
    }

    @Test
    public void cancel_updatesResultsThatAreAlreadyOpen() {
        SearchResultsActivity results = openResults();
        assertEquals("17:30 – 18:05", rowText(results, R.id.resultsList, 1, R.id.timeText));

        // Ο Νίκος έκλεισε. Ο επόμενος ελεύθερος είναι ο Πέτρος, από τις 18:00.
        int bookingId = bookSkala();
        waitUntil(() -> rowText(results, R.id.resultsList, 1, R.id.timeText)
                .equals("18:00 – 18:35"));

        BookingDetailsActivity details = openDetails(bookingId);
        click(details, R.id.cancelButton);
        clickDialogButton(AlertDialog.BUTTON_POSITIVE);
        waitForText(details, R.id.statusText, "Ακυρώθηκε");
        assertFalse(isVisible(details, R.id.cancelButton));
        assertTrue(isVisible(details, R.id.repeatButton));
        waitUntil(() -> rowText(results, R.id.resultsList, 1, R.id.timeText)
                .equals("17:30 – 18:05"));
    }

    @Test
    public void lateCustomer_canOnlyCancelWithFee() {
        int bookingId = bookSkala();
        TestApplication.getClock().set(TUESDAY.atTime(15, 30, 1));
        BookingDetailsActivity details = openDetails(bookingId);

        assertFalse(isVisible(details, R.id.changeTimeButton));
        click(details, R.id.cancelButton);
        TextView message = dialog().findViewById(android.R.id.message);
        assertEquals("Το όριο για δωρεάν ακύρωση έχει περάσει."
                + " Κρατούνται 2,30 € και θα επιστραφούν 0 €.", text(message));
    }

    // ----- Βοηθητικές μέθοδοι -----

    private static SearchResultsActivity openResults() {
        SearchResultsActivity results = open(SearchResultsActivity.class,
                new Intent(RuntimeEnvironment.getApplication(), SearchResultsActivity.class)
                        .putExtra(SearchExtras.CRITERIA, patrasSearch())).get();
        waitForText(results, R.id.countText, "2 από 5 διαθέσιμα");
        return results;
    }

    private static ActivityController<TimeSelectionActivity> openTimes() {
        ActivityController<TimeSelectionActivity> controller = open(TimeSelectionActivity.class,
                TimeSelectionActivity.createIntent(
                        RuntimeEnvironment.getApplication(), TestBookings.SKALA, patrasSearch()));
        waitUntil(() -> count(controller.get(), R.id.timesList) > 0);
        return controller;
    }

    private static ActivityController<CheckoutActivity> openCheckout() {
        return open(CheckoutActivity.class, CheckoutActivity.createIntent(
                RuntimeEnvironment.getApplication(), TestBookings.planAt("17:30")));
    }

    private static BookingDetailsActivity openDetails(int bookingId) {
        BookingDetailsActivity details = open(BookingDetailsActivity.class,
                BookingDetailsActivity.createIntent(
                        RuntimeEnvironment.getApplication(), bookingId)).get();
        waitForText(details, R.id.codeText, "Κράτηση CA-" + bookingId);
        return details;
    }

    /** Κράτηση του Άρη στη Σκάλα, Τρίτη 17:30. */
    private static int bookSkala() {
        return TestBookings.book(ARIS, "17:30");
    }
}
