package gr.care4all.app.testing;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Ένας μικρός πραγματικός server HTTP στον ίδιο υπολογιστή. Απαντά ό,τι του ορίσει το test, ώστε να
 * δοκιμάζεται η επικοινωνία χωρίς να στέλνονται αιτήματα στη δημόσια υπηρεσία.
 */
public class FakePlaceServer {

    /** Δύο αποτελέσματα στη μορφή που περιγράφουν οι οδηγίες του Nominatim (format=jsonv2). */
    public static final String TWO_PLACES = "["
            + "{\"place_id\":1,\"lat\":\"38.2481000\",\"lon\":\"21.7362000\",\"name\":\"\","
            + "\"display_name\":\"87, Μαιζώνος, Κέντρο, Πάτρα, 262 21, Ελλάς\","
            + "\"address\":{\"house_number\":\"87\",\"road\":\"Μαιζώνος\",\"suburb\":\"Κέντρο\","
            + "\"city\":\"Πάτρα\",\"postcode\":\"262 21\",\"country_code\":\"gr\"}},"
            + "{\"place_id\":2,\"lat\":\"38.2430000\",\"lon\":\"21.7290000\",\"name\":\"Ψηλαλώνια\","
            + "\"display_name\":\"Ψηλαλώνια, Πάτρα, Ελλάς\","
            + "\"address\":{\"suburb\":\"Ψηλαλώνια\",\"city\":\"Πάτρα\"}}]";

    private final ServerSocket socket;
    private final Thread thread;
    private final List<String> requests = Collections.synchronizedList(new ArrayList<>());
    private volatile int status;
    private volatile String body;
    private volatile long delayMillis;

    public FakePlaceServer() {
        try {
            socket = new ServerSocket(0, 10, InetAddress.getByName("127.0.0.1"));
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
        reset();
        thread = new Thread(this::answerRequests, "fake-place-server");
        thread.setDaemon(true);
        thread.start();
    }

    public void reset() {
        requests.clear();
        answerWith(200, "[]");
    }

    public void answerWith(int newStatus, String newBody) {
        status = newStatus;
        body = newBody;
        delayMillis = 0;
    }

    public void answerAfter(long millis) {
        delayMillis = millis;
    }

    /** Περιμένει και το νήμα του server, γιατί μπορεί να πρόλαβε να δεχτεί ένα ακόμη αίτημα. */
    public void stop() throws IOException, InterruptedException {
        socket.close();
        thread.join();
    }

    public String getAddress() {
        return "http://127.0.0.1:" + socket.getLocalPort();
    }

    /** Κάθε αίτημα που ήρθε: η πρώτη γραμμή και οι κεφαλίδες του, με τα ελληνικά αποκωδικοποιημένα. */
    public List<String> getRequests() {
        return requests;
    }

    private void answerRequests() {
        while (!socket.isClosed()) {
            try (Socket client = socket.accept()) {
                requests.add(readRequest(client));
                Thread.sleep(delayMillis);
                byte[] content = body.getBytes(StandardCharsets.UTF_8);
                OutputStream output = client.getOutputStream();
                output.write(("HTTP/1.1 " + status + " Test\r\n"
                        + "Content-Type: application/json; charset=utf-8\r\n"
                        + "Content-Length: " + content.length + "\r\n"
                        + "Connection: close\r\n\r\n").getBytes(StandardCharsets.US_ASCII));
                output.write(content);
                output.flush();
            } catch (IOException | InterruptedException e) {
                // Ο πελάτης έκλεισε τη σύνδεση ή τελείωσε το test: περιμένουμε το επόμενο αίτημα.
            }
        }
    }

    private static String readRequest(Socket client) throws IOException {
        BufferedReader reader = new BufferedReader(new InputStreamReader(
                client.getInputStream(), StandardCharsets.UTF_8));
        StringBuilder request = new StringBuilder();
        String line = reader.readLine();
        while (line != null && !line.isEmpty()) {
            request.append(line).append('\n');
            line = reader.readLine();
        }
        return URLDecoder.decode(request.toString(), "UTF-8");
    }
}
