package gr.care4all.app.data.repository;

import android.os.SystemClock;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import java.io.IOException;
import java.net.SocketTimeoutException;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.Executor;

import gr.care4all.app.data.model.Place;
import gr.care4all.app.data.remote.NominatimClient;
import gr.care4all.app.data.remote.ServiceException;

/**
 * Αναζήτηση διευθύνσεων. Τηρεί δύο όρους της υπηρεσίας: το πολύ ένα αίτημα το δευτερόλεπτο και
 * κανένα δεύτερο αίτημα για κείμενο που έχει ήδη απαντηθεί.
 */
public class PlaceRepository {

    static final long MIN_INTERVAL_MILLIS = 1000;

    private final NominatimClient client;
    /** Ένα μόνο νήμα: τα αιτήματα γίνονται με τη σειρά, άρα δεν πειράζουν μαζί τα παρακάτω πεδία. */
    private final Executor networkExecutor;
    private final Map<String, List<Place>> answers = new HashMap<>();
    private long nextAllowedRequest;

    public PlaceRepository(NominatimClient client, Executor networkExecutor) {
        this.client = client;
        this.networkExecutor = networkExecutor;
    }

    /** Επιστρέφει αμέσως «φορτώνει» και αργότερα, από το ίδιο LiveData, το αποτέλεσμα. */
    public LiveData<PlaceSearch> search(String text) {
        MutableLiveData<PlaceSearch> search = new MutableLiveData<>(PlaceSearch.loading());
        networkExecutor.execute(() -> search.postValue(searchNow(text)));
        return search;
    }

    private PlaceSearch searchNow(String text) {
        String key = text.trim().toLowerCase(Locale.ROOT);
        List<Place> known = answers.get(key);
        if (known != null) {
            return PlaceSearch.finished(known);
        }
        waitForTurn();
        try {
            List<Place> places = client.search(text.trim());
            answers.put(key, places);
            return PlaceSearch.finished(places);
        } catch (SocketTimeoutException e) {
            return PlaceSearch.failed(PlaceSearch.Status.TIMEOUT);
        } catch (ServiceException e) {
            return PlaceSearch.failed(PlaceSearch.Status.SERVICE_ERROR);
        } catch (IOException e) {
            return PlaceSearch.failed(PlaceSearch.Status.OFFLINE);
        }
    }

    private void waitForTurn() {
        long now = SystemClock.elapsedRealtime();
        if (now < nextAllowedRequest) {
            SystemClock.sleep(nextAllowedRequest - now);
        }
        nextAllowedRequest = SystemClock.elapsedRealtime() + MIN_INTERVAL_MILLIS;
    }
}
