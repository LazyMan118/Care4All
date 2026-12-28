package gr.care4all.app.data.remote;

import com.google.android.gms.tasks.Tasks;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

import org.json.JSONException;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.TimeUnit;

import gr.care4all.app.data.Diagnostics;

/**
 * Στέλνει αιτήματα στον δικό μας server, σε μορφή JSON. Μαζί στέλνει το ID token του χρήστη, από το
 * οποίο ο server καταλαβαίνει ποιος ρωτά. Οι μέθοδοι περιμένουν την απάντηση, άρα καλούνται μόνο
 * από νήμα παρασκηνίου.
 */
public class ServerClient {

    private static final int TIMEOUT_MILLIS = 10_000;

    private final String server;
    private final FirebaseAuth auth;

    public ServerClient(String host, FirebaseAuth auth) {
        this.server = "http://" + host + ":" + DevelopmentHost.SERVER_PORT;
        this.auth = auth;
    }

    public JSONObject get(String path) throws Exception {
        return send("GET", path, null);
    }

    public JSONObject post(String path, JSONObject body) throws Exception {
        return send("POST", path, body);
    }

    /**
     * Κάθε αίτημα έχει ένα τυχαίο αναγνωριστικό. Το γράφει και ο server στην κονσόλα του, οπότε μια
     * αποτυχία που φαίνεται στο Logcat εντοπίζεται και στην άλλη πλευρά.
     *
     * @throws ServerException αν ο server αρνήθηκε
     * @throws IOException     αν δεν απάντησε
     */
    private JSONObject send(String method, String path, JSONObject body) throws Exception {
        String id = Integer.toHexString(ThreadLocalRandom.current().nextInt());
        try {
            return exchange(id, method, path, body);
        } catch (Exception e) {
            Diagnostics.report("Αίτημα " + id + " " + method + " " + path,
                    e instanceof ServerException
                            ? ((ServerException) e).describe() : Diagnostics.nameOf(e));
            throw e;
        }
    }

    private JSONObject exchange(String id, String method, String path, JSONObject body)
            throws Exception {
        String token = readToken();
        HttpURLConnection connection =
                (HttpURLConnection) new URL(server + path).openConnection();
        try {
            connection.setRequestMethod(method);
            connection.setConnectTimeout(TIMEOUT_MILLIS);
            connection.setReadTimeout(TIMEOUT_MILLIS);
            connection.setRequestProperty("Authorization", "Bearer " + token);
            connection.setRequestProperty("X-Request-Id", id);
            if (body != null) {
                connection.setDoOutput(true);
                connection.setRequestProperty("Content-Type", "application/json; charset=utf-8");
                try (OutputStream output = connection.getOutputStream()) {
                    output.write(body.toString().getBytes(StandardCharsets.UTF_8));
                }
            }
            int status = connection.getResponseCode();
            if (status != HttpURLConnection.HTTP_OK) {
                JSONObject answer = readJson(connection.getErrorStream());
                throw new ServerException(status, answer.optString("error"));
            }
            return readJson(connection.getInputStream());
        } finally {
            connection.disconnect();
        }
    }

    /** @throws ServerException αν δεν έχει συνδεθεί κανείς, όπως θα απαντούσε και ο server */
    public FirebaseUser requireUser() throws ServerException {
        FirebaseUser user = auth.getCurrentUser();
        if (user == null) {
            throw new ServerException(HttpURLConnection.HTTP_UNAUTHORIZED, "NOT_SIGNED_IN");
        }
        return user;
    }

    /** Το token λήγει κάθε μία ώρα. Το Firebase το ανανεώνει μόνο του όταν χρειάζεται. */
    private String readToken() throws Exception {
        return Tasks.await(requireUser().getIdToken(false),
                TIMEOUT_MILLIS, TimeUnit.MILLISECONDS).getToken();
    }

    private static JSONObject readJson(InputStream stream) throws IOException, JSONException {
        ByteArrayOutputStream content = new ByteArrayOutputStream();
        byte[] buffer = new byte[4096];
        int count;
        while ((count = stream.read(buffer)) != -1) {
            content.write(buffer, 0, count);
        }
        return new JSONObject(content.toString("UTF-8"));
    }
}
