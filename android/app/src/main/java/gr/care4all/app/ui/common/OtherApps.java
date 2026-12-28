package gr.care4all.app.ui.common;

import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.provider.Settings;
import android.view.View;

import androidx.annotation.StringRes;

import com.google.android.material.snackbar.Snackbar;

import java.util.Locale;

import gr.care4all.app.R;
import gr.care4all.app.data.location.LocationProblem;
import gr.care4all.app.data.model.GeoPoint;

/**
 * Συνεργασία με άλλες εφαρμογές του κινητού μέσω implicit Intents: δηλώνουμε τι θέλουμε να γίνει
 * και το Android βρίσκει ποιες εφαρμογές μπορούν να το κάνουν.
 */
public final class OtherApps {

    private OtherApps() {
    }

    /** Ανοίγει το μενού κοινοποίησης του Android (Sharesheet) με έτοιμο κείμενο. */
    public static void share(Context context, String title, String text) {
        Intent send = new Intent(Intent.ACTION_SEND)
                .setType("text/plain")
                .putExtra(Intent.EXTRA_SUBJECT, title)
                .putExtra(Intent.EXTRA_TEXT, text);
        context.startActivity(Intent.createChooser(send, title));
    }

    /** Ανοίγει το σημείο στην εφαρμογή χαρτών του χρήστη. Εκεί ζητά τη διαδρομή. */
    public static void openDirections(View anchor, GeoPoint place, String name) {
        Uri location = Uri.parse(String.format(Locale.ROOT,
                "geo:%1$.5f,%2$.5f?q=%1$.5f,%2$.5f(%3$s)",
                place.getLatitude(), place.getLongitude(), Uri.encode(name)));
        if (!open(anchor.getContext(), new Intent(Intent.ACTION_VIEW, location))) {
            Snackbar.make(anchor, R.string.error_no_map_app, Snackbar.LENGTH_LONG)
                    .setAction(R.string.action_open_map_page,
                            view -> openPage(anchor, mapLink(place)))
                    .show();
        }
    }

    /** Ανοίγει μια σελίδα στον browser του χρήστη. */
    public static void openPage(View anchor, String address) {
        if (!open(anchor.getContext(), new Intent(Intent.ACTION_VIEW, Uri.parse(address)))) {
            showProblem(anchor, R.string.error_no_browser);
        }
    }

    /** Οι ρυθμίσεις του κινητού όπου λύνεται ένα πρόβλημα θέσης: άδεια ή κλειστή τοποθεσία. */
    public static void openLocationSettings(View anchor, LocationProblem problem) {
        Context context = anchor.getContext();
        Intent settings = problem == LocationProblem.TURNED_OFF
                ? new Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS)
                : new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                        Uri.fromParts("package", context.getPackageName(), null));
        if (!open(context, settings)) {
            showProblem(anchor, R.string.error_no_settings);
        }
    }

    /** @return false αν στο κινητό δεν υπάρχει εφαρμογή για αυτό το Intent */
    private static boolean open(Context context, Intent intent) {
        try {
            context.startActivity(intent);
            return true;
        } catch (ActivityNotFoundException e) {
            return false;
        }
    }

    private static void showProblem(View anchor, @StringRes int message) {
        Snackbar.make(anchor, message, Snackbar.LENGTH_LONG).show();
    }

    /** Σύνδεσμος που ανοίγει σε κάθε κινητό ή υπολογιστή, ακόμη και χωρίς εφαρμογή χαρτών. */
    public static String mapLink(GeoPoint place) {
        return String.format(Locale.ROOT,
                "https://www.openstreetmap.org/?mlat=%1$.5f&mlon=%2$.5f#map=17/%1$.5f/%2$.5f",
                place.getLatitude(), place.getLongitude());
    }
}
