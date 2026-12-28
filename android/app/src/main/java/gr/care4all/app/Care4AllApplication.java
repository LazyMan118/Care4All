package gr.care4all.app;

import android.app.Application;
import android.widget.Toast;

import java.time.Clock;

import gr.care4all.app.catalog.CatalogChoice;
import gr.care4all.app.data.model.GreekTime;
import gr.care4all.app.data.remote.NominatimClient;
import gr.care4all.app.data.repository.RepositoryProvider;
import gr.care4all.app.notifications.BookingNotifications;
import gr.care4all.app.notifications.ReminderScheduler;
import gr.care4all.app.ui.common.ThemeMode;

/** Δημιουργείται πριν από κάθε Activity. Ετοιμάζει ό,τι μοιράζονται όλες οι οθόνες. */
public class Care4AllApplication extends Application {

    @Override
    public void onCreate() {
        super.onCreate();
        RepositoryProvider.initialize(
                this, createClock(), getPlaceServer(), getInitialCatalog());
        // Πριν από την πρώτη οθόνη, για να μην ανοίξει φωτεινή και μετά αλλάξει σε σκούρα.
        ThemeMode.apply(RepositoryProvider.getSettingsRepository().getTheme());

        // Toast, γιατί οι οθόνες με προσωπικά στοιχεία κλείνουν μόνες τους τη στιγμή που λήγει.
        RepositoryProvider.getSessionRepository().hasExpired().observeForever(expired -> {
            if (expired) {
                Toast.makeText(this, R.string.account_error_session_expired, Toast.LENGTH_LONG)
                        .show();
            }
        });

        // Toast και εδώ, γιατί η απάντηση μπορεί να έρθει όταν ο χρήστης έχει ήδη αλλάξει οθόνη.
        RepositoryProvider.getFavoriteRepository().hasFailed().observeForever(failed -> {
            if (failed) {
                Toast.makeText(this, R.string.favorite_failed, Toast.LENGTH_LONG).show();
            }
        });

        BookingNotifications.createChannels(this);
        new ReminderScheduler(this, RepositoryProvider.getClock(),
                RepositoryProvider.getSessionRepository(),
                RepositoryProvider.getSettingsRepository(),
                RepositoryProvider.getBookingRepository()).start();
    }

    /** Τα tests την αντικαθιστούν με σταθερό ρολόι, ώστε να δίνουν πάντα το ίδιο αποτέλεσμα. */
    protected Clock createClock() {
        return Clock.system(GreekTime.ZONE);
    }

    /** Τα tests των οθονών ξεκινούν με τα 11 καταστήματα της αναφοράς. */
    protected CatalogChoice getInitialCatalog() {
        return CatalogChoice.PATRAS;
    }

    /** Τα tests δίνουν δικό τους τοπικό server, για να μην ενοχλούν τη δημόσια υπηρεσία. */
    protected String getPlaceServer() {
        return NominatimClient.PUBLIC_SERVER;
    }
}
