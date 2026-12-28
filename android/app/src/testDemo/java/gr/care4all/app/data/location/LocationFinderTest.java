package gr.care4all.app.data.location;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.robolectric.Shadows.shadowOf;

import android.Manifest;
import android.app.Application;
import android.location.LocationManager;
import android.os.Looper;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;

import java.time.Duration;

import gr.care4all.app.data.model.GeoPoint;
import gr.care4all.app.testing.PhoneLocation;
import gr.care4all.app.testing.Screens;

/** Η εύρεση θέσης με το προσομοιωμένο GPS του Robolectric, όχι με πραγματική κεραία. */
@RunWith(RobolectricTestRunner.class)
public class LocationFinderTest {

    private final Application application = RuntimeEnvironment.getApplication();
    private final LocationFinder finder = new LocationFinder(application);
    private GeoPoint found;
    private LocationProblem problem;

    @Before
    public void turnLocationOn() {
        PhoneLocation.allow();
    }

    @Test
    public void gps_givesPositionOnceAndStops() {
        find();
        PhoneLocation.answer(38.2500, 21.7400);
        assertEquals(38.2500, found.getLatitude(), 0.00001);

        PhoneLocation.answer(38.3000, 21.7800);
        assertEquals("Μετά την πρώτη απάντηση δεν παρακολουθεί τη θέση",
                38.2500, found.getLatitude(), 0.00001);
    }

    @Test
    public void positionOutsidePatras_isNotUsed() {
        find();
        PhoneLocation.answer(37.9838, 23.7275); // Αθήνα
        assertNull(found);
        assertEquals(LocationProblem.OUTSIDE_AREA, problem);
    }

    @Test
    public void missingPermissionOrProvider_isReported() {
        shadowOf(application.getSystemService(LocationManager.class))
                .setProviderEnabled(LocationManager.GPS_PROVIDER, false);
        find();
        assertEquals(LocationProblem.TURNED_OFF, problem);

        shadowOf(application).denyPermissions(Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.ACCESS_COARSE_LOCATION);
        find();
        assertEquals(LocationProblem.NOT_ALLOWED, problem);
    }

    @Test
    public void noAnswer_endsWithMessage() {
        find();
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(31));
        assertEquals(LocationProblem.NOT_FOUND, problem);
    }

    private void find() {
        finder.findOnce(new LocationFinder.Listener() {
            @Override
            public void onLocationFound(GeoPoint location) {
                found = location;
            }

            @Override
            public void onLocationProblem(LocationProblem newProblem) {
                problem = newProblem;
            }
        });
        Screens.idle();
    }
}
