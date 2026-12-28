package gr.care4all.server;

import static org.junit.Assert.assertEquals;
import static org.junit.Assume.assumeTrue;

import org.junit.After;
import org.junit.Before;
import org.junit.BeforeClass;

import gr.care4all.app.account.ProfileForm;
import gr.care4all.app.account.UserJson;
import gr.care4all.app.catalog.CatalogChoice;
import gr.care4all.app.testing.TestBranches;
import gr.care4all.app.testing.TestClock;

/**
 * Κοινή αρχή για τα tests του server. Τρέχουν μέσα από HTTP, με πραγματικό server και πραγματικούς
 * emulators του Firebase, άρα χρειάζονται την εντολή emulators:exec που περιγράφει το README. Με
 * σκέτο «gradlew test» παραλείπονται και το Gradle τα δείχνει ως skipped.
 */
public abstract class ServerTest {

    private static int serverCount;

    /** Ο server πιστεύει ότι είναι Κυριακή 27/12/2026, 10:00, μέχρι να το αλλάξει ένα test. */
    protected final TestClock clock = new TestClock(TestBranches.SUNDAY_MORNING);
    protected Care4AllServer server;

    @BeforeClass
    public static void requireEmulators() {
        assumeTrue("Δεν τρέχουν οι emulators του Firebase", Emulators.areConfigured());
    }

    @Before
    public void startServer() throws Exception {
        TestEmulators.clear();
        serverCount++;
        server = new Care4AllServer("test-" + serverCount, 0, clock);
        server.start();
    }

    @After
    public void stopServer() {
        if (server != null) {
            server.stop();
        }
    }

    /** Ο βασικός κατάλογος, που αρκεί για τα περισσότερα tests. */
    protected void prepareServer() throws Exception {
        prepareServer(CatalogChoice.BASIC);
    }

    /** Ο κατάλογος και οι έτοιμοι λογαριασμοί, όπως μετά την κανονική εκκίνηση του server. */
    protected void prepareServer(CatalogChoice choice) throws Exception {
        server.prepareCatalog(choice);
        server.prepareTestAccounts(TestEmulators.PASSWORD);
    }

    protected TestClient owner() throws Exception {
        return signIn(TestAccounts.OWNER.getEmail(), TestEmulators.PASSWORD);
    }

    protected TestClient admin() throws Exception {
        return signIn(TestAccounts.ADMIN.getEmail(), TestEmulators.PASSWORD);
    }

    protected TestClient guest() {
        return new TestClient(server.getPort(), null);
    }

    protected TestClient signIn(String email, String password) throws Exception {
        return new TestClient(server.getPort(), TestEmulators.signIn(email, password));
    }

    /** Νέος λογαριασμός με προφίλ, όπως μετά από μια επιτυχημένη εγγραφή. */
    protected TestClient signUp(String email, String fullName) throws Exception {
        TestClient client = new TestClient(server.getPort(),
                TestEmulators.signUp(email, TestEmulators.PASSWORD));
        TestClient.Answer answer = client.post("/account", UserJson.writeForm(
                new ProfileForm(fullName, "", false)));
        assertEquals(200, answer.status);
        return client;
    }
}
