package gr.care4all.app.testing;

import static org.robolectric.Shadows.shadowOf;

import android.net.ConnectivityManager;

import androidx.core.content.FileProvider;
import androidx.work.Configuration;
import androidx.work.testing.WorkManagerTestInitHelper;

import org.robolectric.util.ReflectionHelpers;

import java.time.Clock;
import java.util.Map;
import java.util.concurrent.Executors;

import gr.care4all.app.Care4AllApplication;
import gr.care4all.app.catalog.CatalogChoice;
import gr.care4all.app.data.repository.RepositoryProvider;

/**
 * Η εφαρμογή όπως τρέχει στα tests των οθονών: ίδια, αλλά με ρολόι που δείχνει Κυριακή 27/12/2026,
 * 10:00. Έτσι η Τρίτη του σεναρίου είναι πάντα στο μέλλον, όποτε κι αν εκτελεστούν τα tests.
 */
public class TestApplication extends Care4AllApplication {

    /** Αντί για το Nominatim. Ένας για όλα τα tests, που ξεκινά από την αρχή σε κάθε εφαρμογή. */
    public static final FakePlaceServer PLACE_SERVER = new FakePlaceServer();

    /**
     * Το WorkManager των tests δεν περιμένει την ώρα μιας εργασίας: την ξεκινά όταν του το ζητήσουμε.
     * Την εκτελεί όμως σε νήμα παρασκηνίου, όπως στο κινητό, γιατί διαβάζει τη βάση.
     */
    @Override
    public void onCreate() {
        WorkManagerTestInitHelper.initializeTestWorkManager(this,
                new Configuration.Builder()
                        .setExecutor(Executors.newSingleThreadExecutor())
                        .build(),
                WorkManagerTestInitHelper.ExecutorsMode.PRESERVE_EXECUTORS);
        PLACE_SERVER.reset();
        // Χωρίς σύνδεση, ώστε ο χάρτης να μη ζητά εικόνες από τον πραγματικό server.
        shadowOf(getSystemService(ConnectivityManager.class)).setActiveNetworkInfo(null);
        // Το FileProvider θυμάται τον φάκελο της πρώτης εφαρμογής, αλλά κάθε test έχει δικό του.
        ReflectionHelpers.<Map<?, ?>>getStaticField(FileProvider.class, "sCache").clear();
        super.onCreate();
        if (RepositoryProvider.isDemo()) {
            // Ο κατάλογος διαβάζεται στο παρασκήνιο. Τα tests ξεκινούν αφού έχει ανοίξει.
            new Observed<>(RepositoryProvider.getBranchRepository().getBranches())
                    .await(branches -> true);
        }
    }

    /** Καλείται από το Robolectric στο τέλος κάθε test. */
    @Override
    public void onTerminate() {
        Screens.closeAll();
        super.onTerminate();
    }

    @Override
    protected Clock createClock() {
        return new TestClock(TestBranches.SUNDAY_MORNING);
    }

    @Override
    protected CatalogChoice getInitialCatalog() {
        return CatalogChoice.BASIC;
    }

    @Override
    protected String getPlaceServer() {
        return PLACE_SERVER.getAddress();
    }

    public static TestClock getClock() {
        return (TestClock) RepositoryProvider.getClock();
    }
}
