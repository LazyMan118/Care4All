package gr.care4all.app.ui;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.robolectric.Shadows.shadowOf;
import static gr.care4all.app.testing.Screens.click;
import static gr.care4all.app.testing.Screens.isVisible;
import static gr.care4all.app.testing.Screens.open;
import static gr.care4all.app.testing.Screens.text;
import static gr.care4all.app.testing.Screens.waitForText;
import static gr.care4all.app.testing.Screens.waitUntil;

import android.content.Intent;
import android.provider.Settings;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.RadioButton;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.android.controller.ActivityController;

import gr.care4all.app.R;
import gr.care4all.app.data.model.GeoPoint;
import gr.care4all.app.search.SearchOrigin;
import gr.care4all.app.testing.FakePlaceServer;
import gr.care4all.app.testing.PhoneLocation;
import gr.care4all.app.testing.TestApplication;
import gr.care4all.app.ui.area.AreaActivity;
import gr.care4all.app.ui.common.SearchExtras;

/** Οι τρεις τρόποι επιλογής σημείου αναζήτησης (Robolectric και τοπικός server, όχι κινητό). */
@RunWith(RobolectricTestRunner.class)
public class AreaScreenTest {

    private static final FakePlaceServer SERVER = TestApplication.PLACE_SERVER;

    @Test
    public void currentLocation_isReturnedToPreviousScreen() {
        PhoneLocation.allow();
        AreaActivity area = openArea(SearchOrigin.DEFAULT).get();
        click(area, R.id.currentLocationButton);
        assertTrue(isVisible(area, R.id.locationProgress));
        assertFalse(area.findViewById(R.id.useButton).isEnabled());

        PhoneLocation.answer(38.2500, 21.7400);
        assertFalse(isVisible(area, R.id.locationProgress));
        assertEquals("Η τωρινή σου θέση", text(area, R.id.chosenText));

        SearchOrigin returned = use(area);
        assertEquals(SearchOrigin.Source.CURRENT_LOCATION, returned.getSource());
        assertEquals(38.2500, returned.getPoint().getLatitude(), 0.00001);
    }

    @Test
    public void deniedPermission_continuesFromSquare() {
        AreaActivity area = openArea(SearchOrigin.DEFAULT).get();
        click(area, R.id.currentLocationButton);
        PhoneLocation.answerPermission(area, false);

        assertTrue(((RadioButton) area.findViewById(R.id.defaultButton)).isChecked());
        assertTrue(text(area, R.id.locationProblemText).startsWith("Δεν δόθηκε άδεια θέσης."));
        assertFalse(isVisible(area, R.id.locationSettingsButton));
        assertEquals(SearchOrigin.Source.DEFAULT, use(area).getSource());
    }

    @Test
    public void turnedOffLocation_leadsToItsSettings() {
        PhoneLocation.turnOff();
        AreaActivity area = openArea(SearchOrigin.DEFAULT).get();
        click(area, R.id.currentLocationButton);
        PhoneLocation.answerPermission(area, true);
        assertTrue(text(area, R.id.locationProblemText).startsWith("Η τοποθεσία είναι κλειστή"));

        click(area, R.id.locationSettingsButton);
        assertEquals(Settings.ACTION_LOCATION_SOURCE_SETTINGS,
                shadowOf(area).getNextStartedActivity().getAction());

        // Με την επόμενη επιλογή το μήνυμα και το κουμπί του φεύγουν.
        click(area, R.id.addressButton);
        assertFalse(isVisible(area, R.id.locationSettingsButton));
    }

    @Test
    public void grantedPermission_startsSearchImmediately() {
        PhoneLocation.turnOn();
        AreaActivity area = openArea(SearchOrigin.DEFAULT).get();
        click(area, R.id.currentLocationButton);
        assertFalse(isVisible(area, R.id.locationProgress));

        PhoneLocation.answerPermission(area, true);
        assertTrue(isVisible(area, R.id.locationProgress));
        PhoneLocation.answer(38.2500, 21.7400);
        assertEquals(SearchOrigin.Source.CURRENT_LOCATION, use(area).getSource());
    }

    @Test
    public void address_isSearchedChosenAndKeptAfterRotation() {
        SERVER.answerWith(200, FakePlaceServer.TWO_PLACES);
        ActivityController<AreaActivity> controller = openArea(SearchOrigin.DEFAULT);
        AreaActivity area = controller.get();
        click(area, R.id.addressButton);
        assertFalse("Χωρίς διεύθυνση δεν προχωρά", area.findViewById(R.id.useButton).isEnabled());
        type(area, "Μαιζώνος");
        assertTrue("Όσο γράφει δεν στέλνεται αίτημα", SERVER.getRequests().isEmpty());

        click(area, R.id.searchButton);
        waitForResults(area, 2);
        places(area).getChildAt(0).performClick();
        controller.recreate();

        area = controller.get();
        assertEquals("Μαιζώνος 87", text(area, R.id.chosenText));
        waitForResults(area, 2);
        assertTrue(((RadioButton) places(area).getChildAt(0)).isChecked());
        assertEquals(1, SERVER.getRequests().size());
        SearchOrigin returned = use(area);
        assertEquals("Μαιζώνος 87", returned.getAddress());
        assertEquals(38.2481, returned.getPoint().getLatitude(), 0.00001);
    }

    @Test
    public void addressProblems_areExplained() {
        AreaActivity area = openArea(SearchOrigin.DEFAULT).get();
        click(area, R.id.addressButton);
        type(area, "Ρί");
        click(area, R.id.searchButton);
        assertEquals("Γράψε τουλάχιστον 3 γράμματα",
                ((EditText) area.findViewById(R.id.addressInput)).getError().toString());

        type(area, "Ανύπαρκτη");
        click(area, R.id.searchButton);
        waitUntil(() -> text(area, R.id.searchMessage).startsWith("Δεν βρέθηκε τίποτα"));

        SERVER.answerWith(503, "");
        type(area, "Ρίο");
        click(area, R.id.searchButton);
        waitUntil(() -> text(area, R.id.searchMessage).startsWith("Η υπηρεσία διευθύνσεων"));
        assertTrue("Μπορεί να ξαναδοκιμάσει", area.findViewById(R.id.searchButton).isEnabled());

        // Η αποτυχία δεν τον κλειδώνει: η Πλατεία Γεωργίου είναι πάντα διαθέσιμη.
        click(area, R.id.defaultButton);
        assertEquals(SearchOrigin.Source.DEFAULT, use(area).getSource());
    }

    @Test
    public void earlierAddress_isShownWhenReopened() {
        SearchOrigin earlier = SearchOrigin.address("Ρίο", new GeoPoint(38.3000, 21.7800));
        AreaActivity area = openArea(earlier).get();
        waitForText(area, R.id.chosenText, "Ρίο");
        assertTrue(((RadioButton) area.findViewById(R.id.addressButton)).isChecked());
        assertTrue(isVisible(area, R.id.addressSection));
        assertEquals("Ρίο", use(area).getAddress());
    }

    private static ActivityController<AreaActivity> openArea(SearchOrigin current) {
        return open(AreaActivity.class, AreaActivity.createIntent(
                RuntimeEnvironment.getApplication(), current));
    }

    private static void type(AreaActivity area, String text) {
        ((EditText) area.findViewById(R.id.addressInput)).setText(text);
    }

    private static ViewGroup places(AreaActivity area) {
        return area.findViewById(R.id.placesGroup);
    }

    private static void waitForResults(AreaActivity area, int count) {
        waitUntil(() -> places(area).getChildCount() == count);
    }

    /** Πατά «Χρήση σημείου» και διαβάζει τι θα πάρει η προηγούμενη οθόνη. */
    private static SearchOrigin use(AreaActivity area) {
        click(area, R.id.useButton);
        assertTrue(area.isFinishing());
        Intent result = shadowOf(area).getResultIntent();
        return SearchExtras.readOrigin(result);
    }
}
