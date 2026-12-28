package gr.care4all.app.data.repository;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import android.os.SystemClock;

import androidx.lifecycle.LiveData;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;

import gr.care4all.app.data.remote.NominatimClient;
import gr.care4all.app.data.repository.PlaceSearch.Status;
import gr.care4all.app.testing.FakePlaceServer;
import gr.care4all.app.testing.Screens;

/** Οι όροι χρήσης της υπηρεσίας και οι καταστάσεις που βλέπει η οθόνη. */
@RunWith(RobolectricTestRunner.class)
public class PlaceRepositoryTest {

    private final FakePlaceServer server = new FakePlaceServer();
    private PlaceRepository places;

    @Before
    public void setUp() {
        // Στο ίδιο νήμα, ώστε κάθε αναζήτηση να έχει τελειώσει πριν συνεχίσει το test.
        places = new PlaceRepository(
                new NominatimClient(server.getAddress(), 200), Runnable::run);
    }

    @After
    public void stopServer() throws Exception {
        server.stop();
    }

    @Test
    public void sameText_isAskedOnce() {
        server.answerWith(200, FakePlaceServer.TWO_PLACES);
        assertEquals(2, search("Μαιζώνος").getPlaces().size());
        assertEquals(2, search("  μαιζώνος ").getPlaces().size());
        assertEquals(1, server.getRequests().size());
    }

    /** Το Robolectric έχει δικό του ρολόι, οπότε το δευτερόλεπτο της αναμονής περνά αμέσως. */
    @Test
    public void differentTexts_areAskedOneSecondApart() {
        search("Ρίο");
        long afterFirst = SystemClock.elapsedRealtime();
        search("Ψηλαλώνια");
        assertTrue(SystemClock.elapsedRealtime() - afterFirst >= 1000);
        assertEquals(2, server.getRequests().size());
    }

    @Test
    public void everyProblem_hasItsOwnStatus() throws Exception {
        assertEquals(Status.NO_RESULTS, search("αβγ").getStatus());
        server.answerWith(429, "Too Many Requests");
        assertEquals(Status.SERVICE_ERROR, search("Ρίο").getStatus());
        server.answerAfter(1000);
        assertEquals(Status.TIMEOUT, search("Ρίο").getStatus());
        server.stop();
        assertEquals(Status.OFFLINE, search("Ρίο").getStatus());
    }

    @Test
    public void failure_isNotRemembered() {
        server.answerWith(503, "");
        assertEquals(Status.SERVICE_ERROR, search("Ρίο").getStatus());
        server.answerWith(200, FakePlaceServer.TWO_PLACES);
        assertEquals(Status.FOUND, search("Ρίο").getStatus());
    }

    private PlaceSearch search(String text) {
        LiveData<PlaceSearch> search = places.search(text);
        Screens.idle();
        return search.getValue();
    }
}
