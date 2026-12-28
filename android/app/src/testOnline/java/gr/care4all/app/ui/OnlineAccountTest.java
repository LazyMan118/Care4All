package gr.care4all.app.ui;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.robolectric.Shadows.shadowOf;
import static gr.care4all.app.testing.Screens.click;
import static gr.care4all.app.testing.Screens.clickDialogButton;
import static gr.care4all.app.testing.Screens.isVisible;
import static gr.care4all.app.testing.Screens.nextIntent;
import static gr.care4all.app.testing.Screens.open;
import static gr.care4all.app.testing.Screens.openNext;
import static gr.care4all.app.testing.Screens.text;
import static gr.care4all.app.testing.Screens.waitForText;
import static gr.care4all.app.testing.Screens.waitUntil;

import android.app.Activity;
import android.widget.EditText;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;

import com.google.android.material.materialswitch.MaterialSwitch;
import com.google.android.material.navigation.NavigationView;
import com.google.android.material.textfield.TextInputLayout;

import org.junit.Test;
import org.robolectric.shadows.ShadowDialog;
import org.robolectric.shadows.ShadowToast;

import gr.care4all.app.R;
import gr.care4all.app.data.model.User;
import gr.care4all.app.data.repository.RepositoryProvider;
import gr.care4all.app.data.repository.SessionRepository;
import gr.care4all.app.testing.Observed;
import gr.care4all.app.testing.OnlineTest;
import gr.care4all.app.testing.TestEmulators;
import gr.care4all.app.testing.TestServer;
import gr.care4all.app.ui.account.ChangePasswordActivity;
import gr.care4all.app.ui.account.EditProfileActivity;
import gr.care4all.app.ui.account.SignInActivity;
import gr.care4all.app.ui.account.SignUpActivity;
import gr.care4all.app.ui.home.HomeActivity;
import gr.care4all.app.ui.profile.ProfileActivity;

/** Εγγραφή, σύνδεση, προφίλ και κωδικός από τις οθόνες μέχρι τον server και πίσω. */
public class OnlineAccountTest extends OnlineTest {

    private static final String ARIS = "aris@example.com";
    private static final String MARIA = "maria@example.com";
    private static final int SNACKBAR_TEXT = com.google.android.material.R.id.snackbar_text;

    // ----- C03 -----

    @Test
    public void signUp_checksFormThenCreatesOneCustomer() throws Exception {
        SignUpActivity signUp = open(SignUpActivity.class).get();
        click(signUp, R.id.createButton);
        assertEquals("Γράψε όνομα και επώνυμο.", errorOf(signUp, R.id.nameField));
        assertEquals("Γράψε ένα email, π.χ. aris@example.com.", errorOf(signUp, R.id.emailField));
        assertEquals("Ο κωδικός χρειάζεται τουλάχιστον 8 χαρακτήρες.",
                errorOf(signUp, R.id.passwordField));
        assertNull("Το τηλέφωνο είναι προαιρετικό", errorOf(signUp, R.id.phoneField));

        fillSignUp(signUp, "Άρης Μάρκου", ARIS, PASSWORD);
        type(signUp, R.id.phoneInput, "690 000 0000");
        click(signUp, R.id.offersCheck);
        signUp.findViewById(R.id.createButton).performClick();
        signUp.findViewById(R.id.createButton).performClick();
        assertFalse(signUp.findViewById(R.id.createButton).isEnabled());
        assertTrue(isVisible(signUp, R.id.progress));
        waitUntil(signUp::isFinishing);

        assertEquals(Activity.RESULT_OK, shadowOf(signUp).getResultCode());
        User aris = awaitUser(ARIS);
        assertEquals("Άρης Μάρκου", aris.getName());
        assertEquals("+306900000000", aris.getPhone());
        assertTrue(aris.hasAcceptedOffers());
        assertFalse("Η εγγραφή δημιουργεί μόνο πελάτες", aris.isOwner());
        assertEquals("Διπλό πάτημα, ένας λογαριασμός", 1, TestEmulators.countAccounts(ARIS));
    }

    @Test
    public void signUp_withUsedEmail_isExplained() {
        signUp("Άρης Μάρκου", ARIS);
        signOut();

        SignUpActivity signUp = open(SignUpActivity.class).get();
        fillSignUp(signUp, "Μαρία Δήμου", ARIS, "different-password");
        click(signUp, R.id.createButton);
        waitForText(signUp, R.id.errorText,
                "Υπάρχει ήδη λογαριασμός με αυτό το email. Πάτησε «Έχω ήδη λογαριασμό».");
        assertFalse(signUp.isFinishing());
        assertTrue("Μπορεί να δοκιμάσει ξανά",
                signUp.findViewById(R.id.createButton).isEnabled());
        assertFalse(session().isSignedIn());
    }

    /** Το Firebase πρόλαβε να δημιουργήσει τον λογαριασμό, αλλά ο δικός μας server δεν απάντησε. */
    @Test
    public void signUp_interruptedHalfway_continuesWithNextTap() throws Exception {
        TestServer.stop();
        SignUpActivity signUp = open(SignUpActivity.class).get();
        fillSignUp(signUp, "Άρης Μάρκου", ARIS, PASSWORD);
        click(signUp, R.id.createButton);
        waitForText(signUp, R.id.errorText,
                "Δεν υπάρχει απάντηση από τον server. Δες τη σύνδεσή σου και δοκίμασε ξανά.");
        assertEquals(1, TestEmulators.countAccounts(ARIS));
        assertFalse(session().isSignedIn());

        TestServer.start();
        SignInActivity signIn = open(SignInActivity.class).get();
        fillSignIn(signIn, ARIS, PASSWORD);
        waitForText(signIn, R.id.errorText, "Η εγγραφή σου δεν είχε ολοκληρωθεί."
                + " Κάνε ξανά εγγραφή με το ίδιο email και τον ίδιο κωδικό.");

        click(signUp, R.id.createButton);
        waitUntil(signUp::isFinishing);
        assertEquals("Άρης Μάρκου", awaitUser(ARIS).getName());
        assertEquals(1, TestEmulators.countAccounts(ARIS));
    }

    // ----- C02 -----

    @Test
    public void signIn_acceptsOnlyTheRightPassword() {
        signUp("Άρης Μάρκου", ARIS);
        signOut();

        SignInActivity signIn = open(SignInActivity.class).get();
        assertTrue(isVisible(signIn, R.id.formSection));
        assertFalse(isVisible(signIn, R.id.demoSection));
        fillSignIn(signIn, ARIS, "wrong-password");
        waitForText(signIn, R.id.errorText, "Το email ή ο κωδικός δεν είναι σωστά.");
        // Ίδιο μήνυμα και για άγνωστο email.
        fillSignIn(signIn, "nobody@example.com", PASSWORD);
        waitUntil(() -> signIn.findViewById(R.id.signInButton).isEnabled());
        assertEquals("Το email ή ο κωδικός δεν είναι σωστά.", text(signIn, R.id.errorText));
        assertFalse(session().isSignedIn());

        fillSignIn(signIn, ARIS, PASSWORD);
        waitUntil(signIn::isFinishing);
        assertEquals(Activity.RESULT_OK, shadowOf(signIn).getResultCode());
        assertEquals("Άρης Μάρκου", awaitUser(ARIS).getName());
    }

    @Test
    public void forgottenPassword_isReplacedThroughTheLink() throws Exception {
        signUp("Άρης Μάρκου", ARIS);
        signOut();

        SignInActivity signIn = open(SignInActivity.class).get();
        click(signIn, R.id.forgotButton);
        assertEquals("Γράψε ένα email, π.χ. aris@example.com.", errorOf(signIn, R.id.emailField));
        type(signIn, R.id.emailInput, ARIS);
        click(signIn, R.id.forgotButton);
        waitUntil(() -> ShadowDialog.getLatestDialog() != null);
        clickDialogButton(AlertDialog.BUTTON_POSITIVE);
        TestEmulators.followResetLink(ARIS, "password-from-link");

        fillSignIn(signIn, ARIS, PASSWORD);
        waitForText(signIn, R.id.errorText, "Το email ή ο κωδικός δεν είναι σωστά.");
        fillSignIn(signIn, ARIS, "password-from-link");
        waitUntil(signIn::isFinishing);
    }

    /** Διαφορετική απάντηση θα έδειχνε σε οποιονδήποτε ποια email έχουν λογαριασμό. */
    @Test
    public void resetForUnknownEmail_getsTheSameAnswer() {
        SignInActivity signIn = open(SignInActivity.class).get();
        type(signIn, R.id.emailInput, "nobody@example.com");
        click(signIn, R.id.forgotButton);
        waitUntil(() -> ShadowDialog.getLatestDialog() != null);
        assertFalse(isVisible(signIn, R.id.errorText));
    }

    // ----- C17 -----

    @Test
    public void profile_isSavedByTheServer() {
        signUp("Άρης Μάρκου", ARIS);
        int id = awaitUser(ARIS).getId();
        EditProfileActivity edit = open(EditProfileActivity.class).get();
        waitUntil(() -> "Άρης Μάρκου".equals(text(edit, R.id.nameInput)));
        type(edit, R.id.nameInput, "Άρης Δήμου");
        click(edit, R.id.saveButton);
        waitUntil(edit::isFinishing);

        // Αποσύνδεση και νέα σύνδεση: το κινητό δεν έχει πια αντίγραφο, άρα απαντά ο server.
        signOut();
        signIn(ARIS, PASSWORD);
        assertEquals("Άρης Δήμου", awaitUser(ARIS).getName());
        assertEquals(id, awaitUser(ARIS).getId());
    }

    @Test
    public void profileChangeWithoutServer_isNotSavedOnThePhoneEither() throws Exception {
        signUp("Άρης Μάρκου", ARIS);
        awaitUser(ARIS);
        ProfileActivity profile = open(ProfileActivity.class).get();
        waitForText(profile, R.id.userName, "Άρης Μάρκου");
        MaterialSwitch offers = profile.findViewById(R.id.offersSwitch);

        TestServer.stop();
        offers.performClick();
        waitUntil(() -> profile.findViewById(SNACKBAR_TEXT) != null);
        assertEquals("Δεν υπάρχει απάντηση από τον server. Δες τη σύνδεσή σου και δοκίμασε ξανά.",
                text(profile, SNACKBAR_TEXT));
        assertFalse("Ο διακόπτης γυρίζει σε ό,τι ισχύει", offers.isChecked());

        TestServer.start();
        offers.performClick();
        waitUntil(() -> awaitUser(ARIS).hasAcceptedOffers());
    }

    @Test
    public void passwordChange_needsTheCurrentOne() {
        signUp("Άρης Μάρκου", ARIS);
        awaitUser(ARIS);
        ProfileActivity profile = open(ProfileActivity.class).get();
        waitUntil(() -> isVisible(profile, R.id.accountSection));
        click(profile, R.id.changePasswordButton);
        ChangePasswordActivity change = openNext(profile, ChangePasswordActivity.class).get();
        type(change, R.id.currentPasswordInput, "wrong-password");
        type(change, R.id.newPasswordInput, "another-password");
        click(change, R.id.saveButton);
        waitUntil(() -> "Ο τωρινός κωδικός δεν είναι σωστός."
                .contentEquals(String.valueOf(errorOf(change, R.id.currentPasswordField))));

        type(change, R.id.currentPasswordInput, PASSWORD);
        click(change, R.id.saveButton);
        waitUntil(change::isFinishing);
        assertTrue("Μένει συνδεδεμένος", session().isSignedIn());

        signOut();
        signIn(ARIS, "another-password");
    }

    // ----- Λήξη και διατήρηση της σύνδεσης -----

    @Test
    public void passwordChangedElsewhere_endsThisSession() throws Exception {
        signUp("Άρης Μάρκου", ARIS);
        awaitUser(ARIS);
        ProfileActivity profile = open(ProfileActivity.class).get();
        waitForText(profile, R.id.userName, "Άρης Μάρκου");
        // Το Firebase σημειώνει τη στιγμή της αλλαγής με ακρίβεια δευτερολέπτου.
        Thread.sleep(1100);
        TestEmulators.changePasswordElsewhere(ARIS, PASSWORD, "another-password");

        profile.findViewById(R.id.offersSwitch).performClick();
        waitForText(profile, R.id.userName, "Επισκέπτης");
        assertEquals("Η σύνδεσή σου έληξε. Συνδέσου ξανά.", ShadowToast.getTextOfLatestToast());
        assertFalse(session().isSignedIn());
    }

    // ----- Αλλαγή χρήστη στην ίδια συσκευή -----

    @Test
    public void nextUser_findsNothingFromThePreviousOne() {
        signUp("Άρης Μάρκου", ARIS);
        int aris = awaitUser(ARIS).getId();
        ProfileActivity profile = open(ProfileActivity.class).get();
        waitForText(profile, R.id.userName, "Άρης Μάρκου");
        click(profile, R.id.signOutButton);
        nextIntent(profile, HomeActivity.class);
        waitForText(profile, R.id.userName, "Επισκέπτης");

        signUp("Μαρία Δήμου", MARIA);
        assertNotEquals(aris, awaitUser(MARIA).getId());
        HomeActivity home = open(HomeActivity.class).get();
        NavigationView drawer = home.findViewById(R.id.drawer);
        TextView name = drawer.getHeaderView(0).findViewById(R.id.userName);
        waitUntil(() -> "Μαρία Δήμου".contentEquals(name.getText()));
    }

    // ----- Βοηθητικές μέθοδοι -----

    private static void signIn(String email, String password) {
        SignInActivity screen = open(SignInActivity.class).get();
        fillSignIn(screen, email, password);
        waitUntil(screen::isFinishing);
    }

    private static void signOut() {
        RepositoryProvider.getAccountRepository().signOut();
        waitUntil(() -> !session().isSignedIn());
    }

    private static void fillSignUp(SignUpActivity screen, String name, String email,
                                   String password) {
        type(screen, R.id.nameInput, name);
        type(screen, R.id.emailInput, email);
        type(screen, R.id.passwordInput, password);
    }

    /** Συμπληρώνει τη φόρμα και πατά το κουμπί. */
    private static void fillSignIn(SignInActivity screen, String email, String password) {
        type(screen, R.id.emailInput, email);
        type(screen, R.id.passwordInput, password);
        click(screen, R.id.signInButton);
    }

    private static void type(Activity screen, int inputId, String text) {
        ((EditText) screen.findViewById(inputId)).setText(text);
    }

    private static CharSequence errorOf(Activity screen, int fieldId) {
        TextInputLayout field = screen.findViewById(fieldId);
        return field.getError();
    }

    /** Ο συνδεδεμένος χρήστης, αφού διαβαστεί από τη Room. */
    private static User awaitUser(String email) {
        return new Observed<>(session().getUser()).await(user -> email.equals(user.getEmail()));
    }

    private static SessionRepository session() {
        return RepositoryProvider.getSessionRepository();
    }
}
