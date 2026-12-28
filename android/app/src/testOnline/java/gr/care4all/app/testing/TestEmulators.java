package gr.care4all.app.testing;

import static org.junit.Assert.assertEquals;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

/** Μιλά με τους emulators του Firebase έξω από την εφαρμογή, μέσω του REST API τους. */
public final class TestEmulators {

    private static final String AUTH = "http://" + System.getenv("FIREBASE_AUTH_EMULATOR_HOST");
    private static final String FIRESTORE = "http://" + System.getenv("FIRESTORE_EMULATOR_HOST");
    private static final String PROJECT = "/emulator/v1/projects/demo-care4all";

    private TestEmulators() {
    }

    public static boolean areRunning() {
        return System.getenv("FIREBASE_AUTH_EMULATOR_HOST") != null
                && System.getenv("FIRESTORE_EMULATOR_HOST") != null;
    }

    /** Σβήνει όλους τους λογαριασμούς και τη βάση. */
    public static void clear() throws Exception {
        send("DELETE", AUTH + PROJECT + "/accounts");
        send("DELETE", FIRESTORE + PROJECT + "/databases/(default)/documents");
    }

    /** Πόσοι λογαριασμοί υπάρχουν με αυτό το email. */
    public static int countAccounts(String email) throws Exception {
        HttpURLConnection connection = open("POST",
                AUTH + "/identitytoolkit.googleapis.com/v1/projects/demo-care4all/accounts:query");
        // Η λίστα των λογαριασμών δίνεται μόνο σε διαχειριστή του Firebase.
        connection.setRequestProperty("Authorization", "Bearer owner");
        JSONArray accounts = post(connection, new JSONObject()).optJSONArray("userInfo");
        int count = 0;
        for (int i = 0; accounts != null && i < accounts.length(); i++) {
            if (email.equals(accounts.getJSONObject(i).optString("email"))) {
                count++;
            }
        }
        return count;
    }

    /** Πόσα έγγραφα έχει μια συλλογή της κεντρικής βάσης, όποιος κι αν τα έγραψε. */
    public static int count(String collection) throws Exception {
        HttpURLConnection connection = open("GET", FIRESTORE
                + "/v1/projects/demo-care4all/databases/(default)/documents/" + collection);
        connection.setRequestProperty("Authorization", "Bearer owner");
        JSONArray documents = read(connection).optJSONArray("documents");
        return documents == null ? 0 : documents.length();
    }

    /** Σαν να άλλαξε ο χρήστης τον κωδικό του από άλλη συσκευή. */
    public static void changePasswordElsewhere(String email, String oldPassword,
                                               String newPassword) throws Exception {
        String accounts = AUTH + "/identitytoolkit.googleapis.com/v1/accounts:";
        JSONObject signedIn = post(open("POST", accounts + "signInWithPassword?key=demo"),
                new JSONObject().put("email", email).put("password", oldPassword)
                        .put("returnSecureToken", true));
        post(open("POST", accounts + "update?key=demo"), new JSONObject()
                .put("idToken", signedIn.getString("idToken")).put("password", newPassword));
    }

    /** Ανοίγει τον σύνδεσμο που θα έφτανε με email και ορίζει νέο κωδικό. */
    public static void followResetLink(String email, String newPassword) throws Exception {
        JSONArray codes = send("GET", AUTH + PROJECT + "/oobCodes").getJSONArray("oobCodes");
        JSONObject last = codes.getJSONObject(codes.length() - 1);
        assertEquals(email, last.getString("email"));
        send("GET", last.getString("oobLink") + "&newPassword=" + newPassword);
    }

    private static JSONObject send(String method, String address) throws Exception {
        return read(open(method, address));
    }

    private static JSONObject post(HttpURLConnection connection, JSONObject body)
            throws Exception {
        connection.setRequestProperty("Content-Type", "application/json");
        connection.setDoOutput(true);
        connection.getOutputStream().write(body.toString().getBytes(StandardCharsets.UTF_8));
        return read(connection);
    }

    private static HttpURLConnection open(String method, String address) throws Exception {
        HttpURLConnection connection = (HttpURLConnection) new URL(address).openConnection();
        connection.setRequestMethod(method);
        return connection;
    }

    private static JSONObject read(HttpURLConnection connection) throws Exception {
        assertEquals(200, connection.getResponseCode());
        ByteArrayOutputStream content = new ByteArrayOutputStream();
        byte[] buffer = new byte[4096];
        int count;
        while ((count = connection.getInputStream().read(buffer)) != -1) {
            content.write(buffer, 0, count);
        }
        return new JSONObject(content.toString("UTF-8"));
    }
}
