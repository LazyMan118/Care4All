package gr.care4all.app.ui;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.robolectric.Shadows.shadowOf;
import static gr.care4all.app.testing.Screens.click;
import static gr.care4all.app.testing.Screens.clickCategory;
import static gr.care4all.app.testing.Screens.count;
import static gr.care4all.app.testing.Screens.idle;
import static gr.care4all.app.testing.Screens.isVisible;
import static gr.care4all.app.testing.Screens.nextIntent;
import static gr.care4all.app.testing.Screens.open;
import static gr.care4all.app.testing.Screens.openNext;
import static gr.care4all.app.testing.Screens.rowText;
import static gr.care4all.app.testing.Screens.text;
import static gr.care4all.app.testing.Screens.waitForText;
import static gr.care4all.app.testing.Screens.waitUntil;
import static gr.care4all.app.testing.TestBranches.patrasSearch;

import android.app.Activity;
import android.content.Intent;
import android.provider.Settings;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Point;
import android.graphics.Rect;
import android.graphics.drawable.BitmapDrawable;
import android.os.Looper;
import android.os.SystemClock;
import android.view.MotionEvent;

import com.google.android.material.appbar.MaterialToolbar;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.osmdroid.views.MapView;
import org.osmdroid.views.overlay.Marker;
import org.osmdroid.views.overlay.Overlay;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.android.controller.ActivityController;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import gr.care4all.app.R;
import gr.care4all.app.data.model.GeoPoint;
import gr.care4all.app.data.model.ServiceCategory;
import gr.care4all.app.search.SearchCriteria;
import gr.care4all.app.search.SearchOrigin;
import gr.care4all.app.testing.PhoneLocation;
import gr.care4all.app.ui.area.AreaActivity;
import gr.care4all.app.ui.branch.BranchActivity;
import gr.care4all.app.ui.branches.BranchListActivity;
import gr.care4all.app.ui.common.SearchExtras;
import gr.care4all.app.ui.filters.SearchFiltersActivity;
import gr.care4all.app.ui.home.HomeActivity;
import gr.care4all.app.ui.map.MapActivity;
import gr.care4all.app.ui.results.SearchResultsActivity;

/**
 * Ο χάρτης της C07 με το πραγματικό MapView, αλλά χωρίς εικόνες δρόμων: δεν υπάρχει σύνδεση στα
 * tests (Robolectric, όχι κινητό).
 */
@RunWith(RobolectricTestRunner.class)
public class MapScreenTest {

    @Test
    public void map_showsSameResultsAsList() {
        SearchResultsActivity list = open(SearchResultsActivity.class,
                new Intent().putExtra(SearchExtras.CRITERIA, patrasSearch())).get();
        waitForText(list, R.id.countText, "2 από 5 διαθέσιμα");
        click(list, R.id.mapButton);

        MapActivity map = openNext(list, MapActivity.class).get();
        waitForMarkers(map, "Στοά Barber", "Σκάλα Barber");
        assertEquals("Στοά Barber", text(map, R.id.nameText));
        assertEquals("21 €", text(map, R.id.priceText));
        assertEquals("Από: Πλατεία Γεωργίου, Πάτρα", text(map, R.id.originButton));
        assertTrue("Χωρίς σύνδεση ενημερώνει", isVisible(map, R.id.offlineText));

        click(map, R.id.listButton);
        assertTrue(map.isFinishing());
    }

    @Test
    public void tappedMarker_opensItsOwnBranch() {
        ActivityController<MapActivity> controller = openMap(patrasSearch());
        waitForMarkers(controller.get(), "Στοά Barber", "Σκάλα Barber");
        tap(controller.get(), "Σκάλα Barber");
        assertEquals("Σκάλα Barber", text(controller.get(), R.id.nameText));
        assertEquals("23 €", text(controller.get(), R.id.priceText));

        controller.recreate();
        MapActivity map = controller.get();
        waitForText(map, R.id.nameText, "Σκάλα Barber");
        click(map, R.id.branchCard);
        BranchActivity branch = openNext(map, BranchActivity.class).get();
        waitForText(branch, R.id.nameText, "Σκάλα Barber");
        waitForText(branch, R.id.totalText, "23 €");
    }

    @Test
    public void rotation_keepsPartOfMapThatUserSaw() {
        ActivityController<MapActivity> controller = openMap(patrasSearch());
        waitForMarkers(controller.get(), "Στοά Barber", "Σκάλα Barber");
        MapView before = mapView(controller.get());
        before.getController().setZoom(16.0);
        before.getController().setCenter(new org.osmdroid.util.GeoPoint(38.2500, 21.7500));

        controller.recreate();
        idle();
        MapView after = mapView(controller.get());
        assertEquals(16.0, after.getZoomLevelDouble(), 0.01);
        assertEquals(38.2500, after.getMapCenter().getLatitude(), 0.001);
        assertEquals(21.7500, after.getMapCenter().getLongitude(), 0.001);
    }

    @Test
    public void currentLocation_changesDistancesOfWholeSearch() {
        PhoneLocation.allow();
        MapActivity map = openMap(patrasSearch()).get();
        waitForText(map, R.id.placeText, "Κορίνθου · 0,4 km");
        click(map, R.id.locationButton);
        assertFalse("Δεν ξεκινά δεύτερη φορά", map.findViewById(R.id.locationButton).isEnabled());

        PhoneLocation.answer(38.2550, 21.7450);
        assertEquals("Από: Η τωρινή σου θέση", text(map, R.id.originButton));
        waitForText(map, R.id.placeText, "Κορίνθου · 0,9 km");
        SearchCriteria returned = SearchExtras.readCriteria(shadowOf(map).getResultIntent());
        assertEquals(SearchOrigin.Source.CURRENT_LOCATION, returned.getOrigin().getSource());

        SearchResultsActivity list = open(SearchResultsActivity.class,
                new Intent().putExtra(SearchExtras.CRITERIA, returned)).get();
        waitForText(list, R.id.originText, "Η τωρινή σου θέση");
    }

    @Test
    public void deniedLocation_keepsSquareAndOffersOtherPoint() {
        MapActivity map = openMap(patrasSearch()).get();
        click(map, R.id.locationButton);
        PhoneLocation.answerPermission(map, false);
        assertEquals("Δεν δόθηκε άδεια θέσης.",
                text(map, com.google.android.material.R.id.snackbar_text));
        assertEquals("Από: Πλατεία Γεωργίου, Πάτρα", text(map, R.id.originButton));

        click(map, com.google.android.material.R.id.snackbar_action);
        nextIntent(map, AreaActivity.class);
    }

    /** Το Android δεν ανοίγει πια το παράθυρο άδειας, άρα το κουμπί μόνο του δεν αρκεί. */
    @Test
    public void blockedLocation_leadsToTheSettings() {
        MapActivity map = openMap(patrasSearch()).get();
        click(map, R.id.locationButton);
        PhoneLocation.answerBlocked(map);
        assertEquals("Δεν δόθηκε άδεια θέσης. Μπορείς να τη δώσεις από τις ρυθμίσεις.",
                text(map, com.google.android.material.R.id.snackbar_text));

        click(map, com.google.android.material.R.id.snackbar_action);
        Intent settings = shadowOf(map).getNextStartedActivity();
        assertEquals(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, settings.getAction());
        assertEquals("package:" + map.getPackageName(), settings.getDataString());
    }

    @Test
    public void mapFromDrawer_showsAllBranchesAndKeepsHomeServices() {
        ActivityController<HomeActivity> home = open(HomeActivity.class,
                new Intent().putExtra(SearchExtras.CRITERIA, patrasSearch()));
        com.google.android.material.navigation.NavigationView drawer =
                home.get().findViewById(R.id.drawer);
        drawer.getMenu().performIdentifierAction(R.id.drawer_map, 0);
        MapActivity map = openNext(home.get(), MapActivity.class).get();
        waitUntil(() -> markerNames(map).size() == 11);
        MaterialToolbar toolbar = map.findViewById(R.id.toolbar);
        assertEquals("Χάρτης καταστημάτων", toolbar.getTitle().toString());
        assertFalse(toolbar.getMenu().findItem(R.id.action_filters).isVisible());
        assertTrue("Από την 0.10 υπάρχει και λίστα", isVisible(map, R.id.viewToggle));
        assertFalse("Χωρίς υπηρεσίες δεν υπάρχει τιμή", isVisible(map, R.id.visitDetails));

        // Στην αρχική επιστρέφει μόνο το σημείο, άρα οι υπηρεσίες που κρατούσε δεν χάνονται.
        Intent result = shadowOf(map).getResultIntent();
        assertEquals(SearchOrigin.Source.DEFAULT, SearchExtras.readOrigin(result).getSource());
        assertFalse(result.hasExtra(SearchExtras.CRITERIA));
    }

    // ----- Χάρτης όλων των καταστημάτων, από την αρχική -----

    @Test
    public void mapButtonOfHome_opensAllBranchesInOneTap() {
        // Με αυτά τα φίλτρα η αναζήτηση δεν βρίσκει τίποτα. Τον χάρτη δεν τον επηρεάζουν.
        MapActivity map = openMapFromHome(patrasSearch().withMaxCostCents(100)).get();
        waitUntil(() -> markerNames(map).size() == 11);
        assertEquals("Άνθος Nails", text(map, R.id.nameText));
        assertEquals("Δες το κατάστημα", text(map, R.id.openText));
        assertTrue(isVisible(map, R.id.openText));
    }

    @Test
    public void categoryOfMap_keepsOnlyItsBranchesAndSurvivesRotation() {
        ActivityController<MapActivity> controller = openMapFromHome(patrasSearch());
        waitUntil(() -> markerNames(controller.get()).size() == 11);
        clickCategory(controller.get(), "Κουρείο");
        waitUntil(() -> markerNames(controller.get()).size() == 8);
        assertFalse(markerNames(controller.get()).contains("Άνθος Nails"));

        controller.recreate();
        waitUntil(() -> markerNames(controller.get()).size() == 8);
        clickCategory(controller.get(), "Νύχια");
        waitForMarkers(controller.get(), "Άνθος Nails");
        clickCategory(controller.get(), "Όλα");
        waitUntil(() -> markerNames(controller.get()).size() == 11);
    }

    @Test
    public void tappedMarkerOfAllBranches_opensProfileWithoutOldFilters() {
        MapActivity map = openMapFromHome(patrasSearch()).get();
        waitUntil(() -> markerNames(map).size() == 11);
        tap(map, "Σκάλα Barber");
        assertEquals("Σκάλα Barber", text(map, R.id.nameText));
        click(map, R.id.branchCard);

        Intent intent = nextIntent(map, BranchActivity.class);
        SearchCriteria criteria = SearchExtras.readCriteria(intent);
        assertTrue(criteria.getServiceIds().isEmpty());
        assertTrue(criteria.isWholeDay());
        BranchActivity branch = open(BranchActivity.class, intent).get();
        waitForText(branch, R.id.nameText, "Σκάλα Barber");
    }

    @Test
    public void listButton_opensDirectoryWithSameFiltersAndMapFollowsIt() {
        MapActivity map = openMapFromHome(patrasSearch()).get();
        waitUntil(() -> markerNames(map).size() == 11);
        clickCategory(map, "Κουρείο");
        waitUntil(() -> markerNames(map).size() == 8);
        click(map, R.id.listButton);
        assertFalse("Μένει κάτω από τη λίστα", map.isFinishing());

        Intent listIntent = nextIntent(map, BranchListActivity.class);
        BranchListActivity list = open(BranchListActivity.class, listIntent).get();
        waitUntil(() -> count(list, R.id.branchesList) == 8);
        clickCategory(list, "Νύχια");
        waitUntil(() -> count(list, R.id.branchesList) == 1);
        click(list, R.id.mapButton);
        assertTrue("Ο χάρτης είναι ακριβώς από κάτω", list.isFinishing());

        shadowOf(map).receiveResult(
                listIntent, Activity.RESULT_OK, shadowOf(list).getResultIntent());
        waitForMarkers(map, "Άνθος Nails");
    }

    @Test
    public void returnFromListWithSameFilters_keepsPartOfMapThatUserSaw() {
        MapActivity map = openMapFromHome(patrasSearch()).get();
        waitUntil(() -> markerNames(map).size() == 11);
        mapView(map).getController().setZoom(16.0);
        mapView(map).getController().setCenter(new org.osmdroid.util.GeoPoint(38.2500, 21.7500));
        click(map, R.id.listButton);
        Intent listIntent = nextIntent(map, BranchListActivity.class);
        BranchListActivity list = open(BranchListActivity.class, listIntent).get();
        waitUntil(() -> count(list, R.id.branchesList) == 11);
        click(list, R.id.mapButton);

        shadowOf(map).receiveResult(
                listIntent, Activity.RESULT_OK, shadowOf(list).getResultIntent());
        idle();
        assertEquals(16.0, mapView(map).getZoomLevelDouble(), 0.01);
        assertEquals(38.2500, mapView(map).getMapCenter().getLatitude(), 0.001);
    }

    @Test
    public void deniedLocation_doesNotStopTheMapOfAllBranches() {
        MapActivity map = openMapFromHome(patrasSearch()).get();
        waitUntil(() -> markerNames(map).size() == 11);
        click(map, R.id.locationButton);
        PhoneLocation.answerPermission(map, false);
        assertEquals("Δεν δόθηκε άδεια θέσης.",
                text(map, com.google.android.material.R.id.snackbar_text));

        assertEquals(11, markerNames(map).size());
        clickCategory(map, "Μαλλιά");
        waitForMarkers(map, "Μωβ Hair Studio");
        click(map, R.id.branchCard);
        nextIntent(map, BranchActivity.class);
    }

    /** Τα καταστήματα του κέντρου απέχουν λίγα μέτρα: μακριά γίνονται κουκκίδες, κοντά ετικέτες. */
    @Test
    public void labels_neverCoverEachOther() {
        MapActivity map = openMapFromHome(patrasSearch()).get();
        waitUntil(() -> markerNames(map).size() == 11);
        List<Rect> labelsOfWholeCity = labelsAfterZoom(map, 12.0);
        List<Rect> labelsOfOneStreet = labelsAfterZoom(map, 17.0);

        assertTrue("Δεν χωρούν όλες", labelsOfWholeCity.size() < 11);
        assertTrue("Με μεγέθυνση φαίνονται περισσότερες",
                labelsOfOneStreet.size() > labelsOfWholeCity.size());
        assertEquals("Κανένα κατάστημα δεν χάνεται", 11, markerNames(map).size());
        assertNoneCovered(labelsOfWholeCity);
        assertNoneCovered(labelsOfOneStreet);
    }

    @Test
    public void categoryWithoutBranches_offersAllOfThem() {
        MapActivity map = open(MapActivity.class, MapActivity.createIntentForAll(
                RuntimeEnvironment.getApplication(), SearchOrigin.DEFAULT,
                ServiceCategory.TATTOO)).get();
        waitUntil(() -> isVisible(map, R.id.emptyState));
        assertEquals("Δεν υπάρχουν καταστήματα εδώ ακόμη", text(map, R.id.emptyTitle));
        click(map, R.id.changeFiltersButton);
        waitUntil(() -> markerNames(map).size() == 11);
        assertFalse(isVisible(map, R.id.emptyState));
    }

    /**
     * Σε διαιρεμένη οθόνη μένουν λίγα dp για τον χάρτη. Το κανονικό περιθώριο άφηνε αρνητικό ύψος
     * στο osmdroid, που επαναλάμβανε για πάντα τον ίδιο υπολογισμό και η εφαρμογή κολλούσε.
     */
    @Test
    public void splitScreen_doesNotFreezeTheMap() {
        RuntimeEnvironment.setQualifiers("+h440dp");
        MapActivity map = openMapFromHome(patrasSearch()).get();
        waitUntil(() -> markerNames(map).size() == 11);

        int border = map.getResources().getDimensionPixelSize(R.dimen.map_border);
        assertTrue("Το κανονικό περιθώριο δεν χωρά", mapView(map).getHeight() < 2 * border);
        assertTrue(mapView(map).getZoomLevelDouble() > 0);
        assertFalse("Το ύψος μένει για τον χάρτη", isVisible(map, R.id.openText));
        click(map, R.id.branchCard);
        nextIntent(map, BranchActivity.class);
    }

    // ----- Φίλτρα και σημείο αναφοράς της αναζήτησης -----

    @Test
    public void changeFilters_returnsToOpenFilters() {
        MapActivity map = openMap(patrasSearch().withMaxCostCents(2000)).get();
        waitUntil(() -> isVisible(map, R.id.emptyState));
        assertFalse(isVisible(map, R.id.branchCard));
        click(map, R.id.changeFiltersButton);
        Intent intent = nextIntent(map, SearchFiltersActivity.class);
        assertEquals(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP,
                intent.getFlags());

        SearchCriteria elsewhere = patrasSearch().withOrigin(
                SearchOrigin.address("Ρίο", new GeoPoint(38.3000, 21.7800)));
        ActivityController<SearchFiltersActivity> filters = open(SearchFiltersActivity.class,
                new Intent().putExtra(SearchExtras.CRITERIA, patrasSearch()));
        assertEquals("Πλατεία Γεωργίου, Πάτρα", text(filters.get(), R.id.areaText));
        filters.newIntent(SearchFiltersActivity.createReturnIntent(filters.get(), elsewhere));
        assertEquals("Ρίο", text(filters.get(), R.id.areaText));
    }

    @Test
    public void areaChosenInFilters_isUsedByResults() {
        SearchFiltersActivity filters = open(SearchFiltersActivity.class,
                new Intent().putExtra(SearchExtras.CRITERIA, patrasSearch())).get();
        click(filters, R.id.areaCard);
        SearchOrigin rio = SearchOrigin.address("Ρίο", new GeoPoint(38.3000, 21.7800));
        shadowOf(filters).receiveResult(shadowOf(filters).peekNextStartedActivity(),
                Activity.RESULT_OK, new Intent().putExtra(SearchExtras.ORIGIN, rio));
        idle();
        assertEquals("Ρίο", text(filters, R.id.areaText));

        shadowOf(filters).clearNextStartedActivities();
        click(filters, R.id.showResultsButton);
        SearchResultsActivity list = openNext(filters, SearchResultsActivity.class).get();
        // Μέσα σε 3 km από το Ρίο υπάρχει μόνο το δικό του κουρείο και κανένα του κέντρου.
        waitUntil(() -> count(list, R.id.resultsList) == 1);
        assertEquals("Ρίο Barber", rowText(list, R.id.resultsList, 0, R.id.nameText));
        assertEquals("Ρίο", text(list, R.id.originText));
    }

    // ----- Βοηθητικές μέθοδοι -----

    private static ActivityController<MapActivity> openMap(SearchCriteria criteria) {
        return open(MapActivity.class, MapActivity.createIntent(
                RuntimeEnvironment.getApplication(), criteria));
    }

    /** Πατά το «Χάρτης» της αρχικής, που κρατά τα κριτήρια μιας προηγούμενης αναζήτησης. */
    private static ActivityController<MapActivity> openMapFromHome(SearchCriteria criteria) {
        HomeActivity home = open(HomeActivity.class,
                new Intent().putExtra(SearchExtras.CRITERIA, criteria)).get();
        click(home, R.id.mapButton);
        return openNext(home, MapActivity.class);
    }

    private static MapView mapView(Activity map) {
        return map.findViewById(R.id.map);
    }

    private static List<String> markerNames(Activity map) {
        List<String> names = new ArrayList<>();
        for (Overlay overlay : mapView(map).getOverlays()) {
            String name = ((Marker) overlay).getTitle();
            if (name != null) {
                names.add(name);
            }
        }
        Collections.sort(names);
        return names;
    }

    private static void waitForMarkers(Activity map, String... names) {
        List<String> expected = new ArrayList<>(Arrays.asList(names));
        Collections.sort(expected);
        waitUntil(() -> markerNames(map).equals(expected));
    }

    /** Αλλάζει τη μεγέθυνση και επιστρέφει τη θέση κάθε ετικέτας που έμεινε με όνομα ή τιμή. */
    private static List<Rect> labelsAfterZoom(Activity activity, double zoom) {
        MapView map = mapView(activity);
        map.getController().setZoom(zoom);
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(1));
        List<Rect> labels = new ArrayList<>();
        for (Overlay overlay : map.getOverlays()) {
            Marker marker = (Marker) overlay;
            // Οι κουκκίδες είναι σχέδιο vector. Οι ετικέτες ζωγραφίζονται σε δική τους εικόνα.
            if (marker.getTitle() != null && marker.getIcon() instanceof BitmapDrawable) {
                Point tip = map.getProjection().toPixels(marker.getPosition(), null);
                int halfWidth = marker.getIcon().getIntrinsicWidth() / 2;
                labels.add(new Rect(tip.x - halfWidth,
                        tip.y - marker.getIcon().getIntrinsicHeight(), tip.x + halfWidth, tip.y));
            }
        }
        return labels;
    }

    private static void assertNoneCovered(List<Rect> labels) {
        for (int i = 0; i < labels.size(); i++) {
            for (int j = i + 1; j < labels.size(); j++) {
                assertFalse(Rect.intersects(labels.get(i), labels.get(j)));
            }
        }
    }

    /** Πατά πάνω στην ετικέτα, στο σημείο της οθόνης όπου τη ζωγράφισε ο χάρτης. */
    private static void tap(Activity activity, String name) {
        MapView map = mapView(activity);
        map.draw(new Canvas(Bitmap.createBitmap(
                map.getWidth(), map.getHeight(), Bitmap.Config.ARGB_8888)));
        for (Overlay overlay : map.getOverlays()) {
            Marker marker = (Marker) overlay;
            if (name.equals(marker.getTitle())) {
                Point tip = map.getProjection().toPixels(marker.getPosition(), null);
                long now = SystemClock.uptimeMillis();
                MotionEvent touch = MotionEvent.obtain(now, now, MotionEvent.ACTION_DOWN,
                        tip.x, tip.y - marker.getIcon().getIntrinsicHeight() / 2f, 0);
                assertTrue(marker.onSingleTapConfirmed(touch, map));
                touch.recycle();
                break;
            }
        }
        idle();
    }
}
