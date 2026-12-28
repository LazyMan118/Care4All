package gr.care4all.server;

import static org.junit.Assert.assertEquals;

import org.json.JSONArray;
import org.json.JSONObject;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.Base64;

import gr.care4all.app.catalog.CatalogJson;
import gr.care4all.app.data.model.Branch;

/**
 * Μιλά απευθείας με τους emulators μέσω του REST API τους, χωρίς να περνά από τον δικό μας server.
 * Έτσι δοκιμάζονται και οι κανόνες της Firestore όπως θα τους συναντούσε ένα κινητό.
 */
final class TestEmulators {

    /** Μόνο για τους προσωρινούς λογαριασμούς των tests, που χάνονται μαζί με τον emulator. */
    static final String PASSWORD = "only-for-tests";

    /** Με αυτό ο emulator δεν εφαρμόζει τους κανόνες, όπως κάνει και για τον server. */
    private static final String ADMIN_TOKEN = "owner";
    private static final String PROJECT = "projects/" + Emulators.PROJECT_ID;
    private static final String AUTH = "http://" + System.getenv(Emulators.AUTH_HOST);
    private static final String FIRESTORE = "http://" + System.getenv(Emulators.FIRESTORE_HOST);

    private TestEmulators() {
    }

    /** Κάθε test αρχίζει χωρίς λογαριασμούς και με άδεια βάση. */
    static void clear() throws Exception {
        delete(AUTH + "/emulator/v1/" + PROJECT + "/accounts");
        delete(FIRESTORE + "/emulator/v1/" + PROJECT + "/databases/(default)/documents");
    }

    /** Επιστρέφει το ID token του νέου λογαριασμού. */
    static String signUp(String email, String password) throws Exception {
        return askAuth("signUp", email, password).getString("idToken");
    }

    static String signIn(String email, String password) throws Exception {
        return askAuth("signInWithPassword", email, password).getString("idToken");
    }

    /** Η αλλαγή κωδικού όπως τη ζητά το κινητό, με το token του χρήστη. */
    static void changePassword(String token, String newPassword) throws Exception {
        post(AUTH + "/identitytoolkit.googleapis.com/v1/accounts:update?key=demo", null,
                new JSONObject().put("idToken", token).put("password", newPassword));
    }

    /** Διαβάζει ένα έγγραφο ή μια συλλογή της βάσης σαν κινητό. Επιστρέφει τον κωδικό HTTP. */
    static int readDocument(String path, String token) throws Exception {
        return read(path, token).statusCode();
    }

    /** Το ίδιο το έγγραφο, στη μορφή που έχει στο REST API της Firestore. */
    static JSONObject readFields(String path, String token) throws Exception {
        HttpResponse<String> response = read(path, token);
        assertEquals(response.body(), 200, response.statusCode());
        return new JSONObject(response.body()).getJSONObject("fields");
    }

    /** Ένα δημοσιευμένο κατάστημα όπως το διαβάζει ο επισκέπτης. */
    static Branch readBranch(int branchId) throws Exception {
        return CatalogJson.readBranch(toPlainJson(readFields("branches/" + branchId, null)));
    }

    /** Το REST API γράφει και τον τύπο κάθε τιμής: {"integerValue": "5"} στη θέση του 5. */
    private static JSONObject toPlainJson(JSONObject fields) {
        JSONObject plain = new JSONObject();
        for (String name : fields.keySet()) {
            plain.put(name, toPlainValue(fields.getJSONObject(name)));
        }
        return plain;
    }

    private static Object toPlainValue(JSONObject typed) {
        if (typed.has("mapValue")) {
            return toPlainJson(typed.getJSONObject("mapValue").getJSONObject("fields"));
        }
        if (typed.has("arrayValue")) {
            JSONArray typedItems = typed.getJSONObject("arrayValue").optJSONArray("values");
            JSONArray items = new JSONArray();
            for (int i = 0; typedItems != null && i < typedItems.length(); i++) {
                items.put(toPlainValue(typedItems.getJSONObject(i)));
            }
            return items;
        }
        return typed.get(typed.keys().next());
    }

    static boolean readFlag(String path, String token, String field) throws Exception {
        return readFields(path, token).getJSONObject(field).getBoolean("booleanValue");
    }

    /** Πόσα έγγραφα έχει πράγματι μια συλλογή, χωρίς να ισχύουν οι κανόνες. */
    static int count(String collection) throws Exception {
        int found = 0;
        String nextPage = "";
        do {
            JSONObject page = new JSONObject(read(collection + "?pageSize=300&pageToken="
                    + URLEncoder.encode(nextPage, StandardCharsets.UTF_8), ADMIN_TOKEN).body());
            JSONArray documents = page.optJSONArray("documents");
            found += documents == null ? 0 : documents.length();
            nextPage = page.optString("nextPageToken");
        } while (!nextPage.isEmpty());
        return found;
    }

    /**
     * Ζητά σαν κινητό όσα έγγραφα έχουν αυτή την τιμή. Επιστρέφει πόσα βρέθηκαν ή -1 αν οι κανόνες
     * απαγορεύουν την ερώτηση.
     */
    static int query(String collection, String field, JSONObject value, String token)
            throws Exception {
        JSONObject query = new JSONObject()
                .put("from", new JSONArray().put(new JSONObject().put("collectionId", collection)))
                .put("where", new JSONObject().put("fieldFilter", new JSONObject()
                        .put("field", new JSONObject().put("fieldPath", field))
                        .put("op", "EQUAL").put("value", value)));
        URI address = URI.create(FIRESTORE + "/v1/" + PROJECT
                + "/databases/(default)/documents:runQuery");
        HttpResponse<String> response = send(HttpRequest.newBuilder(address)
                .POST(HttpRequest.BodyPublishers.ofString(
                        new JSONObject().put("structuredQuery", query).toString())), token);
        if (response.statusCode() == 403) {
            return -1;
        }
        assertEquals(response.body(), 200, response.statusCode());
        int found = 0;
        for (Object row : new JSONArray(response.body())) {
            if (((JSONObject) row).has("document")) {
                found++;
            }
        }
        return found;
    }

    /** Προσπαθεί να γράψει σε ένα έγγραφο σαν κινητό. */
    static int writeDocument(String path, String token, String field, boolean value)
            throws Exception {
        JSONObject document = new JSONObject().put("fields", new JSONObject()
                .put(field, new JSONObject().put("booleanValue", value)));
        HttpRequest.Builder request = HttpRequest.newBuilder(documentAddress(path))
                .method("PATCH", HttpRequest.BodyPublishers.ofString(document.toString()));
        return send(request, token).statusCode();
    }

    /** Το uid που γράφει μέσα του ένα ID token: το δεύτερο κομμάτι του είναι JSON σε Base64. */
    static String uidOf(String token) {
        byte[] content = Base64.getUrlDecoder().decode(token.split("\\.")[1]);
        return new JSONObject(new String(content, StandardCharsets.UTF_8)).getString("user_id");
    }

    private static HttpResponse<String> read(String path, String token) throws Exception {
        return send(HttpRequest.newBuilder(documentAddress(path)).GET(), token);
    }

    private static URI documentAddress(String path) {
        return URI.create(FIRESTORE + "/v1/" + PROJECT + "/databases/(default)/documents/" + path);
    }

    private static JSONObject askAuth(String action, String email, String password)
            throws Exception {
        return post(AUTH + "/identitytoolkit.googleapis.com/v1/accounts:" + action + "?key=demo",
                null, new JSONObject().put("email", email).put("password", password)
                        .put("returnSecureToken", true));
    }

    private static JSONObject post(String address, String token, JSONObject body)
            throws Exception {
        HttpResponse<String> response = send(HttpRequest.newBuilder(URI.create(address))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(body.toString())), token);
        assertEquals(response.body(), 200, response.statusCode());
        return new JSONObject(response.body());
    }

    private static void delete(String address) throws Exception {
        assertEquals(200, send(
                HttpRequest.newBuilder(URI.create(address)).DELETE(), null).statusCode());
    }

    private static HttpResponse<String> send(HttpRequest.Builder request, String token)
            throws Exception {
        if (token != null) {
            request.header("Authorization", "Bearer " + token);
        }
        return TestClient.HTTP.send(request.build(), HttpResponse.BodyHandlers.ofString());
    }
}
