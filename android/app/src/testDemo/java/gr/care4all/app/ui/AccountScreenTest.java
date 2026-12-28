package gr.care4all.app.ui;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.robolectric.Shadows.shadowOf;
import static gr.care4all.app.testing.Screens.click;
import static gr.care4all.app.testing.Screens.clickDialogButton;
import static gr.care4all.app.testing.Screens.count;
import static gr.care4all.app.testing.Screens.idle;
import static gr.care4all.app.testing.Screens.isVisible;
import static gr.care4all.app.testing.Screens.nextIntent;
import static gr.care4all.app.testing.Screens.open;
import static gr.care4all.app.testing.Screens.openNext;
import static gr.care4all.app.testing.Screens.row;
import static gr.care4all.app.testing.Screens.text;
import static gr.care4all.app.testing.Screens.waitForText;
import static gr.care4all.app.testing.Screens.waitUntil;
import static gr.care4all.app.testing.TestBranches.patrasSearch;

import android.app.Activity;
import android.content.Intent;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;

import com.google.android.material.materialswitch.MaterialSwitch;
import com.google.android.material.textfield.TextInputLayout;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.shadows.ShadowDialog;

import gr.care4all.app.R;
import gr.care4all.app.data.model.User;
import gr.care4all.app.data.repository.DemoUsers;
import gr.care4all.app.data.repository.RepositoryProvider;
import gr.care4all.app.testing.TestBookings;
import gr.care4all.app.testing.TestUsers;
import gr.care4all.app.ui.account.EditProfileActivity;
import gr.care4all.app.ui.account.SignInActivity;
import gr.care4all.app.ui.bookings.BookingConfirmationActivity;
import gr.care4all.app.ui.bookings.BookingsActivity;
import gr.care4all.app.ui.checkout.CheckoutActivity;
import gr.care4all.app.ui.home.HomeActivity;
import gr.care4all.app.ui.profile.ProfileActivity;
import gr.care4all.app.ui.time.TimeSelectionActivity;

/** Σύνδεση, προφίλ και αποσύνδεση στην έκδοση demo (Robolectric, όχι κινητό). */
@RunWith(RobolectricTestRunner.class)
public class AccountScreenTest {

    private static final User ARIS = DemoUsers.ARIS;
    private static final User MARIA = DemoUsers.MARIA;
    private static final int SNACKBAR_TEXT = com.google.android.material.R.id.snackbar_text;

    // ----- Από την κράτηση στη C02 και πίσω -----

    @Test
    public void guest_returnsToSameChoicesAndMustTapAgain() {
        TimeSelectionActivity times = openTimes();
        // Ο Πέτρος στις 18:05, για να μη συμπίπτει με όσα προτείνει μόνη της η εφαρμογή.
        row(times, R.id.employeesList, 2).performClick();
        waitUntil(() -> count(times, R.id.timesList) == 6);
        row(times, R.id.timesList, 1).performClick();
        idle();
        click(times, R.id.nextButton);
        CheckoutActivity checkout = openNext(times, CheckoutActivity.class).get();
        click(checkout, R.id.payFullRadio);
        assertEquals("Δεν έχεις συνδεθεί ακόμη.", text(checkout, R.id.customerText));

        signInFrom(checkout, "Άρης Μάρκου");

        waitForText(checkout, R.id.customerText, "Κράτηση στο όνομα Άρης Μάρκου");
        waitUntil(() -> checkout.findViewById(SNACKBAR_TEXT) != null);
        assertTrue(text(checkout, SNACKBAR_TEXT).startsWith("Συνδέθηκες"));
        assertNull("Η σύνδεση δεν κλείνει μόνη της ραντεβού",
                shadowOf(checkout).peekNextStartedActivity());
        assertEquals("Τρίτη 29 Δεκ · 18:05 – 18:40", text(checkout, R.id.whenText));
        assertEquals("Πληρωμή 23 € και κράτηση", text(checkout, R.id.confirmButton));

        click(checkout, R.id.confirmButton);
        waitUntil(() -> shadowOf(checkout).peekNextStartedActivity() != null);
        openNext(checkout, BookingConfirmationActivity.class);
    }

    @Test
    public void slotTakenDuringSignIn_isNoticedBeforePaying() {
        CheckoutActivity checkout = openCheckout();
        click(checkout, R.id.confirmButton);
        Intent request = nextIntent(checkout, SignInActivity.class);
        TestBookings.confirm(MARIA, TestBookings.planAt("17:30"));

        TestUsers.signIn(ARIS);
        shadowOf(checkout).receiveResult(request, Activity.RESULT_OK, null);

        waitUntil(() -> ShadowDialog.getLatestDialog() != null);
        clickDialogButton(AlertDialog.BUTTON_POSITIVE);
        assertTrue("Γυρίζει στις ώρες", checkout.isFinishing());
    }

    @Test
    public void continueAsGuest_leavesCheckoutAsItWas() {
        CheckoutActivity checkout = openCheckout();
        click(checkout, R.id.confirmButton);
        Intent request = nextIntent(checkout, SignInActivity.class);
        SignInActivity signIn = open(SignInActivity.class, request).get();
        click(signIn, R.id.guestButton);
        assertTrue(signIn.isFinishing());
        shadowOf(checkout).receiveResult(request, shadowOf(signIn).getResultCode(), null);
        idle();

        assertEquals("Δεν έχεις συνδεθεί ακόμη.", text(checkout, R.id.customerText));
        assertNull(checkout.findViewById(SNACKBAR_TEXT));
        assertFalse(checkout.isFinishing());
    }

    /** Χωρίς server δεν υπάρχει ποιος να ελέγξει κωδικό, άρα η επίδειξη δεν ζητά κανέναν. */
    @Test
    public void demo_neverAsksForPassword() {
        SignInActivity signIn = open(SignInActivity.class).get();
        assertTrue(isVisible(signIn, R.id.demoSection));
        assertFalse(isVisible(signIn, R.id.formSection));

        TestUsers.signIn(ARIS);
        ProfileActivity profile = open(ProfileActivity.class).get();
        waitForText(profile, R.id.userName, "Άρης Μάρκου");
        assertFalse(isVisible(profile, R.id.changePasswordButton));
    }

    // ----- C17 -----

    @Test
    public void profile_isEditedAfterChecks() {
        TestUsers.signIn(ARIS);
        ProfileActivity profile = open(ProfileActivity.class).get();
        waitForText(profile, R.id.userName, "Άρης Μάρκου");
        click(profile, R.id.editButton);

        ActivityController<EditProfileActivity> controller =
                openNext(profile, EditProfileActivity.class);
        EditText name = controller.get().findViewById(R.id.nameInput);
        waitUntil(() -> "Άρης Μάρκου".contentEquals(name.getText()));
        name.setText("Άρης");
        ((EditText) controller.get().findViewById(R.id.phoneInput)).setText("691");
        click(controller.get(), R.id.saveButton);
        assertEquals("Γράψε όνομα και επώνυμο.", errorOf(controller.get(), R.id.nameField));
        assertEquals("Γράψε 10 ψηφία ή άφησέ το κενό.",
                errorOf(controller.get(), R.id.phoneField));
        assertFalse(controller.get().isFinishing());

        controller.recreate();
        EditText nameAgain = controller.get().findViewById(R.id.nameInput);
        assertEquals("Μένει ό,τι γράφτηκε", "Άρης", nameAgain.getText().toString());
        nameAgain.setText("  Άρης   Μάρκου  Δήμου ");
        ((EditText) controller.get().findViewById(R.id.phoneInput)).setText("690 000 0000");
        click(controller.get(), R.id.saveButton);
        waitUntil(controller.get()::isFinishing);

        waitForText(profile, R.id.userName, "Άρης Μάρκου Δήμου");
        User saved = RepositoryProvider.getSessionRepository().getUser().getValue();
        assertEquals("+306900000000", saved.getPhone());
    }

    @Test
    public void offers_areChosenSeparatelyByEachUser() {
        TestUsers.signIn(ARIS);
        ProfileActivity profile = open(ProfileActivity.class).get();
        waitForText(profile, R.id.userName, "Άρης Μάρκου");
        MaterialSwitch offers = profile.findViewById(R.id.offersSwitch);
        assertFalse("Χωρίς συγκατάθεση από πριν", offers.isChecked());
        offers.performClick();
        waitUntil(() -> RepositoryProvider.getSessionRepository().getUser()
                .getValue().hasAcceptedOffers());

        TestUsers.signIn(MARIA);
        waitUntil(() -> !offers.isChecked());
        TestUsers.signIn(ARIS);
        waitUntil(offers::isChecked);
    }

    // ----- Αποσύνδεση -----

    @Test
    public void signOut_startsFreshAsGuest() {
        TestBookings.book(ARIS, "17:30");
        ProfileActivity profile = open(ProfileActivity.class).get();
        waitForText(profile, R.id.userName, "Άρης Μάρκου");
        click(profile, R.id.signOutButton);

        Intent home = nextIntent(profile, HomeActivity.class);
        int freshStart = Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK;
        assertEquals("Κλείνουν όλες οι προηγούμενες οθόνες",
                freshStart, home.getFlags() & freshStart);
        waitForText(profile, R.id.userName, "Επισκέπτης");
        assertTrue(isVisible(profile, R.id.signInButton));
        assertFalse(isVisible(profile, R.id.accountSection));

        BookingsActivity bookings = open(BookingsActivity.class).get();
        waitForText(bookings, R.id.emptyTitle, "Συνδέσου για να δεις τις κρατήσεις σου");
        assertEquals(0, count(bookings, R.id.bookingsList));
    }

    // ----- Βοηθητικές μέθοδοι -----

    /** Πατά το κουμπί της πληρωμής ως επισκέπτης και διαλέγει χρήστη στη C02 που ανοίγει. */
    private static void signInFrom(CheckoutActivity checkout, String name) {
        click(checkout, R.id.confirmButton);
        Intent request = nextIntent(checkout, SignInActivity.class);
        SignInActivity signIn = open(SignInActivity.class, request).get();
        ViewGroup users = signIn.findViewById(R.id.demoUsers);
        waitUntil(() -> users.getChildCount() > 0);
        for (int i = 0; i < users.getChildCount(); i++) {
            TextView userName = users.getChildAt(i).findViewById(R.id.nameText);
            if (name.contentEquals(userName.getText())) {
                users.getChildAt(i).performClick();
            }
        }
        assertTrue(signIn.isFinishing());
        shadowOf(checkout).receiveResult(request, shadowOf(signIn).getResultCode(), null);
    }

    private static TimeSelectionActivity openTimes() {
        TimeSelectionActivity times = open(TimeSelectionActivity.class,
                TimeSelectionActivity.createIntent(RuntimeEnvironment.getApplication(),
                        TestBookings.SKALA, patrasSearch())).get();
        waitUntil(() -> count(times, R.id.timesList) > 0);
        return times;
    }

    private static CheckoutActivity openCheckout() {
        return open(CheckoutActivity.class, CheckoutActivity.createIntent(
                RuntimeEnvironment.getApplication(), TestBookings.planAt("17:30"))).get();
    }

    private static CharSequence errorOf(Activity activity, int fieldId) {
        TextInputLayout field = activity.findViewById(fieldId);
        return field.getError();
    }
}
