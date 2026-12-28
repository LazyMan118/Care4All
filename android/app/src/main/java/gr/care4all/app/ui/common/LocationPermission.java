package gr.care4all.app.ui.common;

import android.Manifest;
import android.content.pm.PackageManager;

import androidx.activity.ComponentActivity;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import java.util.function.Consumer;

import gr.care4all.app.data.location.LocationProblem;

/**
 * Ζητά την άδεια θέσης τη στιγμή που τη χρειάζεται μια ενέργεια του χρήστη, όχι στο ξεκίνημα.
 * Δημιουργείται μαζί με την Activity, γιατί το registerForActivityResult επιτρέπεται μόνο τότε.
 */
public class LocationPermission {

    /** Από το Android 12 ο χρήστης μπορεί να δώσει μόνο τη δεύτερη, την κατά προσέγγιση θέση. */
    private static final String[] PERMISSIONS = {
            Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION};

    private final ComponentActivity activity;
    private final Runnable onAllowed;
    private final ActivityResultLauncher<String[]> launcher;

    public LocationPermission(ComponentActivity activity, Runnable onAllowed,
                              Consumer<LocationProblem> onDenied) {
        this.activity = activity;
        this.onAllowed = onAllowed;
        launcher = activity.registerForActivityResult(
                new ActivityResultContracts.RequestMultiplePermissions(), answers -> {
                    if (answers.containsValue(true)) {
                        onAllowed.run();
                    } else {
                        onDenied.accept(canAskAgain()
                                ? LocationProblem.NOT_ALLOWED : LocationProblem.BLOCKED);
                    }
                });
    }

    /** Αν η άδεια έχει ήδη δοθεί, συνεχίζει αμέσως. Αλλιώς ανοίγει το παράθυρο του Android. */
    public void request() {
        for (String permission : PERMISSIONS) {
            if (ContextCompat.checkSelfPermission(activity, permission)
                    == PackageManager.PERMISSION_GRANTED) {
                onAllowed.run();
                return;
            }
        }
        launcher.launch(PERMISSIONS);
    }

    /** Μετά από δύο αρνήσεις το Android απαντά «όχι» μόνο του, χωρίς να ρωτήσει τον χρήστη. */
    private boolean canAskAgain() {
        for (String permission : PERMISSIONS) {
            if (ActivityCompat.shouldShowRequestPermissionRationale(activity, permission)) {
                return true;
            }
        }
        return false;
    }
}
