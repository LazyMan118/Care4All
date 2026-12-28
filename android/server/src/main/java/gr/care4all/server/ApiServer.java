package gr.care4all.server;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseAuthException;
import com.google.firebase.auth.FirebaseToken;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import org.json.JSONException;
import org.json.JSONObject;

import java.io.IOException;
import java.io.InputStream;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.DateTimeException;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Το Web Service της εφαρμογής: δέχεται HTTP με JSON και απαντά με JSON.
 *
 * Κάθε αίτημα έχει στην κεφαλίδα Authorization το ID token του χρήστη. Πρώτα ελέγχεται αυτό και
 * μετά εκτελείται η λειτουργία. Χρησιμοποιεί τον έτοιμο HttpServer του JDK, χωρίς framework.
 */
final class ApiServer {

    /** Μία λειτουργία: ποιος ρωτά και τι έστειλε. Επιστρέφει την απάντηση. */
    interface Action {
        JSONObject run(Caller caller, JSONObject body) throws Exception;
    }

    private static final int THREADS = 8;
    private static final int MAX_BODY_BYTES = 64 * 1024;
    private static final String TOKEN_PREFIX = "Bearer ";
    /** Τυχαίο αναγνωριστικό που δίνει το κινητό σε κάθε αίτημα. Το γράφει και στο Logcat του. */
    private static final String REQUEST_ID = "X-Request-Id";

    private final Map<String, Action> actions = new HashMap<>();
    private final FirebaseAuth auth;
    private final HttpServer http;
    private final ExecutorService threads = Executors.newFixedThreadPool(THREADS);

    /** @param port 0 για οποιαδήποτε ελεύθερη θύρα, όπως στα tests */
    ApiServer(FirebaseAuth auth, int port) throws IOException {
        this.auth = auth;
        // Ακούει μόνο στον ίδιο υπολογιστή. Κανείς άλλος στο δίκτυο δεν μπορεί να συνδεθεί.
        http = HttpServer.create(
                new InetSocketAddress(InetAddress.getByName("127.0.0.1"), port), 0);
        http.setExecutor(threads);
        http.createContext("/", this::handle);
    }

    /** Δηλώνει μια λειτουργία, π.χ. on("POST /account", ...). */
    void on(String methodAndPath, Action action) {
        actions.put(methodAndPath, action);
    }

    void start() {
        http.start();
    }

    void stop() {
        http.stop(0);
        threads.shutdownNow();
    }

    int getPort() {
        return http.getAddress().getPort();
    }

    // ----- Ένα αίτημα από την αρχή ως το τέλος -----

    private void handle(HttpExchange exchange) throws IOException {
        try {
            send(exchange, 200, answer(exchange));
        } catch (ApiException e) {
            send(exchange, e.getStatus(), error(e.getMessage()));
        } catch (JSONException | IllegalArgumentException | DateTimeException e) {
            // Έλειπε κάποιο πεδίο ή είχε λάθος τύπο ή τιμή.
            send(exchange, 400, error(ApiException.invalidData().getMessage()));
        } catch (Exception e) {
            log(exchange, describe(e));
            send(exchange, 500, error("UNKNOWN"));
        } finally {
            exchange.close();
        }
    }

    private JSONObject answer(HttpExchange exchange) throws Exception {
        String path = exchange.getRequestURI().getPath();
        Action action = actions.get(exchange.getRequestMethod() + " " + path);
        if (action == null) {
            throw ApiException.notFound();
        }
        Caller caller = identify(exchange.getRequestHeaders().getFirst("Authorization"));
        return action.run(caller, readBody(exchange.getRequestBody()));
    }

    /**
     * Το token το έχει υπογράψει το Firebase και λήγει σε μία ώρα. Με το true απορρίπτονται αμέσως
     * και όσα εκδόθηκαν πριν από αλλαγή κωδικού ή ανήκουν σε απενεργοποιημένο λογαριασμό.
     */
    private Caller identify(String authorization) {
        if (authorization == null || !authorization.startsWith(TOKEN_PREFIX)) {
            throw ApiException.notSignedIn();
        }
        try {
            FirebaseToken token = auth.verifyIdToken(
                    authorization.substring(TOKEN_PREFIX.length()), true);
            return new Caller(token.getUid(), token.getEmail());
        } catch (FirebaseAuthException | IllegalArgumentException e) {
            throw ApiException.notSignedIn();
        }
    }

    private static JSONObject readBody(InputStream stream) throws IOException {
        byte[] content = stream.readNBytes(MAX_BODY_BYTES + 1);
        if (content.length > MAX_BODY_BYTES) {
            throw ApiException.invalidData();
        }
        return content.length == 0 ? new JSONObject()
                : new JSONObject(new String(content, StandardCharsets.UTF_8));
    }

    private static JSONObject error(String code) {
        return new JSONObject().put("error", code);
    }

    /** Μία γραμμή στην κονσόλα, χωρίς το ποιος έστειλε το αίτημα και το τι περιείχε. */
    private static void log(HttpExchange exchange, String result) {
        String id = exchange.getRequestHeaders().getFirst(REQUEST_ID);
        // Την κεφαλίδα μπορεί να τη γράψει οποιοσδήποτε, άρα δεν τη δεχόμαστε όπως είναι.
        boolean valid = id != null && id.matches("[0-9a-f]{1,8}");
        System.out.println("Αίτημα " + (valid ? id : "?") + " " + exchange.getRequestMethod()
                + " " + exchange.getRequestURI().getRawPath() + ": " + result);
    }

    /**
     * Το είδος του σφάλματος και η γραμμή του κώδικά μας όπου φάνηκε. Το μήνυμά του δεν γράφεται,
     * γιατί μπορεί να περιέχει στοιχεία του χρήστη.
     */
    private static String describe(Exception e) {
        for (StackTraceElement line : e.getStackTrace()) {
            if (line.getClassName().startsWith(ApiServer.class.getPackageName())) {
                return e.getClass().getSimpleName() + " στο " + line;
            }
        }
        return e.getClass().getSimpleName();
    }

    private static void send(HttpExchange exchange, int status, JSONObject answer)
            throws IOException {
        log(exchange, (status + " " + answer.optString("error")).trim());
        byte[] content = answer.toString().getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
        exchange.sendResponseHeaders(status, content.length);
        exchange.getResponseBody().write(content);
    }
}
