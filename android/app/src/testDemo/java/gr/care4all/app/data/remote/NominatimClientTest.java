package gr.care4all.app.data.remote;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import org.junit.After;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;

import java.io.IOException;
import java.net.SocketTimeoutException;
import java.util.List;

import gr.care4all.app.data.model.Place;
import gr.care4all.app.testing.FakePlaceServer;

/**
 * Η επικοινωνία HTTP και η ανάγνωση του JSON, με τοπικό server.
 * Η ζωντανή υπηρεσία του OpenStreetMap ΔΕΝ δοκιμάζεται εδώ.
 */
@RunWith(RobolectricTestRunner.class)
public class NominatimClientTest {

    private final FakePlaceServer server = new FakePlaceServer();
    private final NominatimClient client = new NominatimClient(server.getAddress(), 5000);

    @After
    public void stopServer() throws Exception {
        server.stop();
    }

    @Test
    public void request_asksOnlyForPatrasAndNamesTheApp() throws IOException {
        client.search("Μαιζώνος 87");

        String request = server.getRequests().get(0);
        assertTrue(request, request.startsWith("GET /search?q=Μαιζώνος 87&format=jsonv2"));
        assertTrue(request, request.contains("viewbox=21.62,38.35,21.88,38.13&bounded=1"));
        assertTrue(request, request.contains("User-Agent: " + OpenStreetMap.USER_AGENT + "\n"));
        assertTrue(OpenStreetMap.USER_AGENT, OpenStreetMap.USER_AGENT.startsWith("Care4All/"));
        assertFalse("Δεν στέλνουμε από ποια σελίδα ήρθαμε", request.contains("Referer"));
    }

    @Test
    public void answer_becomesPlaces() throws IOException {
        server.answerWith(200, FakePlaceServer.TWO_PLACES);
        List<Place> places = client.search("Πάτρα");

        assertEquals(2, places.size());
        assertEquals("Μαιζώνος 87", places.get(0).getName());
        assertEquals("Κέντρο, Πάτρα, 262 21", places.get(0).getDetails());
        assertEquals(38.2481, places.get(0).getLocation().getLatitude(), 0.00001);
        assertEquals(21.7362, places.get(0).getLocation().getLongitude(), 0.00001);
        assertEquals("Ψηλαλώνια", places.get(1).getName());
        assertEquals("Ψηλαλώνια, Πάτρα", places.get(1).getDetails());
    }

    @Test
    public void answerWithoutResults_isNotAnError() throws IOException {
        assertTrue(client.search("άγνωστη οδός").isEmpty());
    }

    @Test
    public void serverErrors_differFromMissingConnection() throws Exception {
        server.answerWith(503, "Service Unavailable");
        assertThrows(ServiceException.class, () -> client.search("Ρίο"));

        server.answerWith(200, "<html>Όχι JSON</html>");
        assertThrows(ServiceException.class, () -> client.search("Ρίο"));

        server.stop();
        IOException noConnection = assertThrows(IOException.class, () -> client.search("Ρίο"));
        assertFalse(noConnection instanceof ServiceException);
    }

    @Test
    public void slowServer_doesNotKeepUserWaiting() {
        server.answerAfter(2000);
        NominatimClient impatient = new NominatimClient(server.getAddress(), 100);
        assertThrows(SocketTimeoutException.class, () -> impatient.search("Ρίο"));
    }
}
