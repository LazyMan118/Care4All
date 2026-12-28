package gr.care4all.server;

import org.json.JSONObject;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

/** Στέλνει αιτήματα στον server όπως το κινητό ενός χρήστη. */
final class TestClient {

    /** Ο κωδικός HTTP και το JSON που επέστρεψε ο server. */
    static final class Answer {
        final int status;
        final JSONObject body;

        Answer(HttpResponse<String> response) {
            status = response.statusCode();
            body = new JSONObject(response.body());
        }

        String getError() {
            return body.optString("error", null);
        }
    }

    static final HttpClient HTTP = HttpClient.newHttpClient();

    private final String server;
    /** Αυτό που δίνει το Firebase μετά τη σύνδεση ή null για τον επισκέπτη. */
    final String token;

    TestClient(int port, String token) {
        this.server = "http://127.0.0.1:" + port;
        this.token = token;
    }

    Answer get(String path) throws Exception {
        return send(request(path).GET());
    }

    Answer post(String path, JSONObject body) throws Exception {
        return send(request(path).POST(
                HttpRequest.BodyPublishers.ofString(body.toString())));
    }

    private HttpRequest.Builder request(String path) {
        HttpRequest.Builder request = HttpRequest.newBuilder(URI.create(server + path));
        return token == null ? request : request.header("Authorization", "Bearer " + token);
    }

    private static Answer send(HttpRequest.Builder request) throws Exception {
        return new Answer(HTTP.send(request.build(), HttpResponse.BodyHandlers.ofString()));
    }
}
