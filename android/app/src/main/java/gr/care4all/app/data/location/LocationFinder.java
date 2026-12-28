package gr.care4all.app.data.location;

import android.Manifest;
import android.content.Context;
import android.content.pm.PackageManager;
import android.location.Location;
import android.location.LocationManager;
import android.os.CancellationSignal;

import androidx.core.content.ContextCompat;
import androidx.core.location.LocationManagerCompat;

import java.util.ArrayList;
import java.util.List;

import gr.care4all.app.data.model.GeoPoint;
import gr.care4all.app.search.ServiceArea;

/**
 * Ρωτά το κινητό πού βρίσκεται, μία φορά και μόνο όταν το ζητήσει ο χρήστης.
 *
 * Ρωτά μαζί το GPS και το δίκτυο και κρατά όποιο απαντήσει πρώτο: το GPS είναι ακριβέστερο, αλλά
 * μέσα σε κτίριο μπορεί να μην απαντήσει. Μόλις υπάρξει θέση, και τα δύο σταματούν.
 * Η θέση δεν αποθηκεύεται και δεν στέλνεται πουθενά.
 */
public class LocationFinder {

    public interface Listener {
        void onLocationFound(GeoPoint location);

        void onLocationProblem(LocationProblem problem);
    }

    private final Context applicationContext;
    private final LocationManager locationManager;
    /** Με αυτό ακυρώνονται όσες ερωτήσεις δεν έχουν απαντηθεί. */
    private CancellationSignal pending = new CancellationSignal();
    private int unanswered;

    public LocationFinder(Context context) {
        applicationContext = context.getApplicationContext();
        locationManager = context.getSystemService(LocationManager.class);
    }

    /** Η οθόνη ζητά πρώτα την άδεια με το LocationPermission και μετά καλεί αυτή τη μέθοδο. */
    public void findOnce(Listener listener) {
        cancel();
        boolean precise = checkPermission(Manifest.permission.ACCESS_FINE_LOCATION);
        if (!precise && !checkPermission(Manifest.permission.ACCESS_COARSE_LOCATION)) {
            listener.onLocationProblem(LocationProblem.NOT_ALLOWED);
            return;
        }
        List<String> providers = new ArrayList<>();
        // Με άδεια μόνο για την κατά προσέγγιση θέση, το GPS δεν επιτρέπεται πριν από το Android 12.
        if (precise && locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
            providers.add(LocationManager.GPS_PROVIDER);
        }
        if (locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)) {
            providers.add(LocationManager.NETWORK_PROVIDER);
        }
        if (providers.isEmpty()) {
            listener.onLocationProblem(LocationProblem.TURNED_OFF);
            return;
        }

        CancellationSignal signal = new CancellationSignal();
        pending = signal;
        unanswered = providers.size();
        for (String provider : providers) {
            // Αν δεν βρεθεί θέση σε 30 δευτερόλεπτα, το Android απαντά με null.
            LocationManagerCompat.getCurrentLocation(locationManager, provider, signal,
                    ContextCompat.getMainExecutor(applicationContext), location -> {
                        if (!signal.isCanceled()) {
                            onAnswer(location, listener);
                        }
                    });
        }
    }

    public void cancel() {
        pending.cancel();
    }

    private void onAnswer(Location location, Listener listener) {
        unanswered--;
        if (location == null && unanswered > 0) {
            return; // Περιμένουμε και τον άλλο.
        }
        cancel();
        if (location == null) {
            listener.onLocationProblem(LocationProblem.NOT_FOUND);
            return;
        }
        GeoPoint point = new GeoPoint(location.getLatitude(), location.getLongitude());
        if (ServiceArea.contains(point)) {
            listener.onLocationFound(point);
        } else {
            listener.onLocationProblem(LocationProblem.OUTSIDE_AREA);
        }
    }

    private boolean checkPermission(String permission) {
        return ContextCompat.checkSelfPermission(applicationContext, permission)
                == PackageManager.PERMISSION_GRANTED;
    }
}
