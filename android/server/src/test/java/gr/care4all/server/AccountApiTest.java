package gr.care4all.server;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.json.JSONArray;
import org.json.JSONObject;
import org.junit.Test;

import java.util.Set;

import gr.care4all.app.account.ProfileForm;
import gr.care4all.app.account.UserJson;
import gr.care4all.app.data.model.User;

/** Εγγραφή, προφίλ και δικαιώματα κάθε ρόλου, από την πλευρά του server. */
public class AccountApiTest extends ServerTest {

    private static final String ARIS = "aris@example.com";
    private static final String MARIA = "maria@example.com";

    // ----- Εγγραφή -----

    @Test
    public void signUp_createsProfileWithOwnNumber() throws Exception {
        User aris = profileOf(signUp(ARIS, "  Άρης   Μάρκου "));
        assertEquals("Άρης", aris.getFirstName());
        assertEquals("Μάρκου", aris.getLastName());
        assertEquals("Το email το λέει το Firebase και όχι η φόρμα", ARIS, aris.getEmail());
        assertNull(aris.getPhone());
        assertFalse(aris.hasAcceptedOffers());

        User maria = profileOf(signUp(MARIA, "Μαρία Δήμου"));
        assertNotEquals(aris.getId(), maria.getId());
    }

    /** Η απάντηση μπορεί να χαθεί στον δρόμο και το κινητό να ξαναστείλει το ίδιο αίτημα. */
    @Test
    public void repeatedSignUp_returnsSameProfile() throws Exception {
        TestClient aris = signUp(ARIS, "Άρης Μάρκου");
        TestClient.Answer again = aris.post("/account", form("Άλλο Όνομα", ""));
        assertEquals(200, again.status);
        assertEquals(profileOf(aris).getId(), UserJson.read(again.body).getId());
        assertEquals("Άρης Μάρκου", UserJson.read(again.body).getName());
    }

    @Test
    public void signUp_cannotAskForMoreThanCustomer() throws Exception {
        TestClient client = new TestClient(server.getPort(),
                TestEmulators.signUp(ARIS, TestEmulators.PASSWORD));
        client.post("/account", form("Άρης Μάρκου", "")
                .put("is_admin", true)
                .put("business_ids", new JSONArray().put(1))
                .put("user_id", 3));

        User aris = profileOf(client);
        assertFalse(aris.isOwner());
        assertNotEquals(TestAccounts.OWNER.getId(), aris.getId());
        assertFalse(isAdmin(client));
    }

    @Test
    public void invalidForm_isRejectedByServerToo() throws Exception {
        TestClient client = new TestClient(server.getPort(),
                TestEmulators.signUp(ARIS, TestEmulators.PASSWORD));
        assertEquals(400, client.post("/account", form("Άρης", "")).status);
        assertEquals(400, client.post("/account", form("Άρης Μάρκου", "123")).status);
        assertEquals("Λείπουν πεδία", 400, client.post("/account", new JSONObject()).status);
        assertEquals("Δεν δημιουργήθηκε προφίλ", 404, client.get("/account").status);
    }

    // ----- Επεξεργασία -----

    @Test
    public void update_changesOnlyOwnContactDetails() throws Exception {
        TestClient aris = signUp(ARIS, "Άρης Μάρκου");
        TestClient maria = signUp(MARIA, "Μαρία Δήμου");
        int id = profileOf(aris).getId();

        TestClient.Answer answer = aris.post("/account/update",
                new JSONObject().put("full_name", "Άρης Μάρκου Δήμου").put("phone", "6900000000")
                        .put("marketing_opt_in", true)
                        .put("email", "other@example.com").put("is_admin", true));
        assertEquals(200, answer.status);

        User changed = profileOf(aris);
        assertEquals("Άρης Μάρκου Δήμου", changed.getName());
        assertEquals("+306900000000", changed.getPhone());
        assertTrue(changed.hasAcceptedOffers());
        assertEquals(ARIS, changed.getEmail());
        assertEquals(id, changed.getId());
        assertFalse(isAdmin(aris));
        assertEquals("Μαρία Δήμου", profileOf(maria).getName());
    }

    // ----- Ποιος επιτρέπεται να ρωτήσει -----

    @Test
    public void withoutValidToken_nothingIsAnswered() throws Exception {
        assertEquals(401, guest().get("/account").status);
        assertEquals(401, new TestClient(server.getPort(), "nothing").get("/account").status);
        assertEquals(401, new TestClient(server.getPort(), "a.b.c").get("/account").status);
        assertEquals("Άγνωστη λειτουργία", 404, signUp(ARIS, "Άρης Μάρκου").get("/users").status);
    }

    @Test
    public void passwordChange_endsOlderSessions() throws Exception {
        TestClient phone = signUp(ARIS, "Άρης Μάρκου");
        // Το Firebase σημειώνει τη στιγμή της αλλαγής με ακρίβεια δευτερολέπτου.
        Thread.sleep(1100);
        TestEmulators.changePassword(
                TestEmulators.signIn(ARIS, TestEmulators.PASSWORD), "another-for-tests");

        assertEquals(401, phone.get("/account").status);
        assertEquals(200, signIn(ARIS, "another-for-tests").get("/account").status);
    }

    @Test
    public void ownerAndAdmin_existOnlyThroughTheServer() throws Exception {
        server.prepareTestAccounts(TestEmulators.PASSWORD);
        // Δεύτερη εκκίνηση με άλλον κωδικό: ισχύει ο πρώτος, άρα δεν λήγει καμία σύνδεση.
        server.prepareTestAccounts("another-for-tests");

        assertEquals(Set.of(1, 2, 6), profileOf(owner()).getBusinessIds());
        assertFalse(isAdmin(owner()));
        assertFalse(profileOf(admin()).isOwner());
        assertTrue(isAdmin(admin()));
    }

    // ----- Οι κανόνες της Firestore, αν ένα κινητό τη ρωτήσει απευθείας -----

    @Test
    public void rules_protectEveryProfile() throws Exception {
        TestClient aris = signUp(ARIS, "Άρης Μάρκου");
        TestClient maria = signUp(MARIA, "Μαρία Δήμου");
        String path = "users/" + TestEmulators.uidOf(aris.token);

        assertEquals("Το δικό του", 200, TestEmulators.readDocument(path, aris.token));
        assertEquals("Άλλου χρήστη", 403, TestEmulators.readDocument(path, maria.token));
        assertEquals("Επισκέπτης", 403, TestEmulators.readDocument(path, null));
        assertEquals("Όλοι οι χρήστες", 403, TestEmulators.readDocument("users", aris.token));

        assertEquals("Κανείς δεν γίνεται διαχειριστής μόνος του", 403,
                TestEmulators.writeDocument(path, aris.token, "is_admin", true));
        assertEquals(403, TestEmulators.writeDocument(
                "counters/users", aris.token, "last", false));
    }

    // ----- Βοηθητικές μέθοδοι -----

    private static JSONObject form(String fullName, String phone) {
        return UserJson.writeForm(new ProfileForm(fullName, phone, false));
    }

    private static User profileOf(TestClient client) throws Exception {
        TestClient.Answer answer = client.get("/account");
        assertEquals(200, answer.status);
        return UserJson.read(answer.body);
    }

    private static boolean isAdmin(TestClient client) throws Exception {
        return TestEmulators.readFlag(
                "users/" + TestEmulators.uidOf(client.token), client.token, "is_admin");
    }
}
