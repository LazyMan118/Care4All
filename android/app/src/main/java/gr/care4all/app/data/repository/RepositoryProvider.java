package gr.care4all.app.data.repository;

import android.content.Context;

import androidx.lifecycle.LiveData;

import java.time.Clock;
import java.util.concurrent.Executors;

import gr.care4all.app.catalog.CatalogChoice;
import gr.care4all.app.data.local.AppDatabase;
import gr.care4all.app.data.local.ReviewPhotoStore;
import gr.care4all.app.data.location.LocationFinder;
import gr.care4all.app.data.remote.NominatimClient;

/**
 * Το μοναδικό σημείο απ' όπου οι οθόνες παίρνουν τα repositories.
 *
 * Όλες μοιράζονται τα ίδια αντικείμενα, άρα βλέπουν τα ίδια δεδομένα. Όσα διαφέρουν ανάμεσα στην
 * έκδοση demo και στην online τα δίνει το {@link Backend}.
 */
public final class RepositoryProvider {

    private static final int PLACE_TIMEOUT_MILLIS = 8000;

    private static Device device;
    private static Backend backend;
    private static RecentSearchRepository recentSearchRepository;
    private static SettingsRepository settingsRepository;
    private static PlaceRepository placeRepository;
    private static PhotoCreditRepository photoCreditRepository;
    private static LocationFinder locationFinder;

    private RepositoryProvider() {
    }

    /**
     * Καλείται μία φορά από το Care4AllApplication, πριν ανοίξει η πρώτη οθόνη.
     *
     * @param placeServer η διεύθυνση του Web Service που βρίσκει διευθύνσεις
     * @param initialCatalog ο κατάλογος της έκδοσης demo, αν ο χρήστης δεν έχει διαλέξει άλλον
     */
    public static void initialize(Context context, Clock clock, String placeServer,
                                  CatalogChoice initialCatalog) {
        device = new Device(context, clock, AppDatabase.FILE_NAME, "settings");
        settingsRepository = new SettingsRepository(device.preferences, initialCatalog);
        backend = BackendFactory.create(context, device, settingsRepository);
        recentSearchRepository = new RecentSearchRepository(
                device.database.recentSearchDao(), device.session, clock, device.diskExecutor);
        placeRepository = new PlaceRepository(
                new NominatimClient(placeServer, PLACE_TIMEOUT_MILLIS),
                Executors.newSingleThreadExecutor());
        locationFinder = new LocationFinder(context);
        photoCreditRepository =
                new PhotoCreditRepository(context.getAssets(), device.diskExecutor);
    }

    /** Το ρολόι της εφαρμογής, πάντα σε ώρα Ελλάδας. */
    public static Clock getClock() {
        return device.clock;
    }

    /** true στην έκδοση demo, που δουλεύει χωρίς κωδικούς και server. */
    public static boolean isDemo() {
        return backend.isDemo();
    }

    // ----- Διαφορετικά σε κάθε έκδοση -----

    public static AccountRepository getAccountRepository() {
        return backend.getAccountRepository();
    }

    public static BranchRepository getBranchRepository() {
        return backend.getBranchRepository();
    }

    public static BookingRepository getBookingRepository() {
        return backend.getBookingRepository();
    }

    public static FavoriteRepository getFavoriteRepository() {
        return backend.getFavoriteRepository();
    }

    public static ReviewRepository getReviewRepository() {
        return backend.getReviewRepository();
    }

    public static LiveData<SyncStatus> getSyncStatus() {
        return backend.getSyncStatus();
    }

    // ----- Ίδια σε όλες τις εκδόσεις -----

    public static SessionRepository getSessionRepository() {
        return device.session;
    }

    public static ReviewPhotoStore getReviewPhotoStore() {
        return device.photoStore;
    }

    public static RecentSearchRepository getRecentSearchRepository() {
        return recentSearchRepository;
    }

    public static SettingsRepository getSettingsRepository() {
        return settingsRepository;
    }

    public static PlaceRepository getPlaceRepository() {
        return placeRepository;
    }

    public static LocationFinder getLocationFinder() {
        return locationFinder;
    }

    public static PhotoCreditRepository getPhotoCreditRepository() {
        return photoCreditRepository;
    }
}
