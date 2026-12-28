package gr.care4all.app.testing;

import static org.robolectric.Shadows.shadowOf;

import android.Manifest;
import android.app.Activity;
import android.app.Application;
import android.content.pm.PackageManager;
import android.location.Location;
import android.location.LocationManager;
import android.os.SystemClock;

import org.robolectric.RuntimeEnvironment;
import org.robolectric.shadows.ShadowActivity;
import org.robolectric.shadows.ShadowLocationManager;
import org.robolectric.shadows.ShadowPackageManager;

import java.util.Arrays;

/** Το GPS και η άδεια θέσης του προσομοιωμένου κινητού. */
public final class PhoneLocation {

    private PhoneLocation() {
    }

    public static void turnOn() {
        phone().setProviderEnabled(LocationManager.GPS_PROVIDER, true);
        phone().setProviderEnabled(LocationManager.NETWORK_PROVIDER, false);
    }

    public static void turnOff() {
        phone().setProviderEnabled(LocationManager.GPS_PROVIDER, false);
        phone().setProviderEnabled(LocationManager.NETWORK_PROVIDER, false);
    }

    /** Ανοιχτή τοποθεσία και άδεια που έχει δοθεί από πριν. */
    public static void allow() {
        turnOn();
        grant();
    }

    /** Απαντά στο παράθυρο άδειας που άνοιξε η οθόνη. */
    public static void answerPermission(Activity activity, boolean allowed) {
        if (allowed) {
            grant();
        }
        sendAnswer(activity, allowed
                ? PackageManager.PERMISSION_GRANTED : PackageManager.PERMISSION_DENIED, !allowed);
    }

    /** Μετά από δύο αρνήσεις το Android απαντά «όχι» μόνο του, χωρίς να ανοίξει παράθυρο. */
    public static void answerBlocked(Activity activity) {
        sendAnswer(activity, PackageManager.PERMISSION_DENIED, false);
    }

    /** @param asksAgain αν σε νέα προσπάθεια το Android θα ξαναρωτούσε τον χρήστη */
    private static void sendAnswer(Activity activity, int answer, boolean asksAgain) {
        ShadowPackageManager packages = shadowOf(application().getPackageManager());
        ShadowActivity.PermissionsRequest request =
                shadowOf(activity).getLastRequestedPermission();
        int[] answers = new int[request.requestedPermissions.length];
        Arrays.fill(answers, answer);
        for (String permission : request.requestedPermissions) {
            packages.setShouldShowRequestPermissionRationale(permission, asksAgain);
        }
        activity.onRequestPermissionsResult(
                request.requestCode, request.requestedPermissions, answers);
        Screens.idle();
    }

    /** Το GPS βρήκε θέση. */
    public static void answer(double latitude, double longitude) {
        Location location = new Location(LocationManager.GPS_PROVIDER);
        location.setLatitude(latitude);
        location.setLongitude(longitude);
        location.setAccuracy(10);
        location.setTime(System.currentTimeMillis());
        location.setElapsedRealtimeNanos(SystemClock.elapsedRealtimeNanos());
        phone().simulateLocation(location);
        Screens.idle();
    }

    private static void grant() {
        shadowOf(application()).grantPermissions(Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.ACCESS_COARSE_LOCATION);
    }

    private static ShadowLocationManager phone() {
        return shadowOf(application().getSystemService(LocationManager.class));
    }

    private static Application application() {
        return RuntimeEnvironment.getApplication();
    }
}
