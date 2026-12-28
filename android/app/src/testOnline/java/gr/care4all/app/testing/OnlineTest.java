package gr.care4all.app.testing;

import static org.junit.Assume.assumeTrue;

import android.widget.EditText;

import com.google.firebase.FirebaseApp;

import org.junit.After;
import org.junit.Before;
import org.junit.BeforeClass;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import gr.care4all.app.R;
import gr.care4all.app.catalog.CatalogChoice;
import gr.care4all.app.ui.account.SignUpActivity;

/**
 * Κοινή αρχή για τα tests της έκδοσης online. Η εφαρμογή τρέχει μέσα στο Robolectric και όχι σε
 * κινητό, αλλά οι emulators του Firebase και ο server είναι τα πραγματικά προγράμματα, στον ίδιο
 * υπολογιστή. Χωρίς αυτά τα tests παραλείπονται (βλ. README).
 */
@RunWith(RobolectricTestRunner.class)
@Config(application = OnlineTestApplication.class)
public abstract class OnlineTest {

    /** Μόνο για λογαριασμούς που ζουν όσο ένα test. */
    protected static final String PASSWORD = "only-for-tests";

    @BeforeClass
    public static void requireEmulators() {
        assumeTrue("Δεν τρέχουν οι emulators του Firebase", TestEmulators.areRunning());
    }

    /** Ο server ξεκινά από την αρχή, γιατί τότε γράφει τον κατάλογο στην άδεια βάση. */
    @Before
    public void startServer() throws Exception {
        TestServer.stop();
        TestEmulators.clear();
        TestServer.start(getCatalog(), TestBranches.SUNDAY_MORNING);
    }

    /** Τα 11 καταστήματα αρκούν, εκτός αν το test αφορά τον μεγάλο κατάλογο. */
    protected CatalogChoice getCatalog() {
        return CatalogChoice.BASIC;
    }

    /** Εγγραφή από την οθόνη της εφαρμογής. Ο χρήστης μένει συνδεδεμένος. */
    protected static void signUp(String name, String email) {
        SignUpActivity screen = Screens.open(SignUpActivity.class).get();
        ((EditText) screen.findViewById(R.id.nameInput)).setText(name);
        ((EditText) screen.findViewById(R.id.emailInput)).setText(email);
        ((EditText) screen.findViewById(R.id.passwordInput)).setText(PASSWORD);
        Screens.click(screen, R.id.createButton);
        Screens.waitUntil(screen::isFinishing);
    }

    /** Το επόμενο test είναι σαν νέα εγκατάσταση και δεν πρέπει να βρει αυτή τη σύνδεση. */
    @After
    public void closeFirebase() {
        FirebaseApp.getInstance().delete();
    }
}
