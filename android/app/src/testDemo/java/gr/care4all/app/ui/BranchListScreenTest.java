package gr.care4all.app.ui;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.robolectric.Shadows.shadowOf;
import static gr.care4all.app.testing.Screens.click;
import static gr.care4all.app.testing.Screens.clickCategory;
import static gr.care4all.app.testing.Screens.count;
import static gr.care4all.app.testing.Screens.dialog;
import static gr.care4all.app.testing.Screens.idle;
import static gr.care4all.app.testing.Screens.isVisible;
import static gr.care4all.app.testing.Screens.nextIntent;
import static gr.care4all.app.testing.Screens.open;
import static gr.care4all.app.testing.Screens.openNext;
import static gr.care4all.app.testing.Screens.row;
import static gr.care4all.app.testing.Screens.rowText;
import static gr.care4all.app.testing.Screens.text;
import static gr.care4all.app.testing.Screens.waitUntil;
import static gr.care4all.app.testing.TestBranches.patrasSearch;

import android.app.Activity;
import android.content.Intent;
import android.view.View;

import androidx.recyclerview.widget.RecyclerView;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.osmdroid.views.MapView;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.android.controller.ActivityController;

import gr.care4all.app.R;
import gr.care4all.app.catalog.CatalogChoice;
import gr.care4all.app.data.model.GeoPoint;
import gr.care4all.app.data.model.ServiceCategory;
import gr.care4all.app.data.repository.DemoUsers;
import gr.care4all.app.data.repository.RepositoryProvider;
import gr.care4all.app.search.SearchCriteria;
import gr.care4all.app.search.SearchOrigin;
import gr.care4all.app.testing.TestUsers;
import gr.care4all.app.ui.area.AreaActivity;
import gr.care4all.app.ui.branch.BranchActivity;
import gr.care4all.app.ui.branches.BranchListActivity;
import gr.care4all.app.ui.common.DirectoryExtras;
import gr.care4all.app.ui.common.SearchExtras;
import gr.care4all.app.ui.home.HomeActivity;
import gr.care4all.app.ui.map.MapActivity;

/** Ο κατάλογος «Όλα τα καταστήματα» (Robolectric, όχι κινητό). */
@RunWith(RobolectricTestRunner.class)
public class BranchListScreenTest {

    private static final int BY_RATING = 1;
    private static final int BY_NAME = 2;

    @Test
    public void homeButton_listsEveryBranchWithoutOldFilters() {
        // Με αυτά τα φίλτρα η αναζήτηση δεν βρίσκει τίποτα. Τον κατάλογο δεν τον επηρεάζουν.
        BranchListActivity list = openFromHome(patrasSearch().withMaxCostCents(100)).get();
        waitUntil(() -> count(list, R.id.branchesList) == 11);
        assertEquals("11 καταστήματα", text(list, R.id.countText));
        assertEquals("Από: Πλατεία Γεωργίου, Πάτρα", text(list, R.id.originButton));

        assertEquals("Άνθος Nails", rowText(list, R.id.branchesList, 0, R.id.nameText));
        assertEquals("Ρήγα Φεραίου, Πάτρα",
                rowText(list, R.id.branchesList, 0, R.id.addressText));
        assertEquals("4,9 (64)", rowText(list, R.id.branchesList, 0, R.id.ratingText));
        assertEquals("Περιποίηση άκρων · 0,2 km",
                rowText(list, R.id.branchesList, 0, R.id.placeText));
        // Το TalkBack διαβάζει τι σημαίνουν οι αριθμοί και ποιο κατάστημα αφορά η καρδιά.
        View card = row(list, R.id.branchesList, 0);
        assertEquals("Βαθμολογία 4,9 στα 5, από 64 αξιολογήσεις",
                card.findViewById(R.id.ratingText).getContentDescription().toString());
        assertEquals("Προσθήκη στα αγαπημένα: Άνθος Nails",
                card.findViewById(R.id.favoriteButton).getContentDescription().toString());
    }

    @Test
    public void tappedBranch_opensProfileWithoutServiceOrTime() {
        BranchListActivity list = openFromHome(patrasSearch()).get();
        waitUntil(() -> count(list, R.id.branchesList) == 11);
        row(list, R.id.branchesList, 0).performClick();

        SearchCriteria criteria = SearchExtras.readCriteria(
                nextIntent(list, BranchActivity.class));
        assertTrue(criteria.getServiceIds().isEmpty());
        assertTrue(criteria.isWholeDay());
    }

    @Test
    public void patrasCatalogue_listsPublishedBranchesOnly() {
        RepositoryProvider.getSettingsRepository().setCatalogChoice(CatalogChoice.PATRAS);
        BranchListActivity list = openFromHome(patrasSearch()).get();
        waitUntil(() -> count(list, R.id.branchesList) == 44);
        clickCategory(list, "Τατουάζ");
        waitUntil(() -> count(list, R.id.branchesList) == 2);
        assertEquals("2 καταστήματα", text(list, R.id.countText));

        // Η «Καινούρια Όψη» περιμένει έγκριση, άρα δεν υπάρχει πουθενά.
        clickCategory(list, "Όλα");
        waitUntil(() -> count(list, R.id.branchesList) == 44);
        sortBy(list, BY_NAME);
        for (int i = 0; i < 44; i++) {
            list.<RecyclerView>findViewById(R.id.branchesList).scrollToPosition(i);
            assertFalse("Καινούρια Όψη".equals(rowText(list, R.id.branchesList, i, R.id.nameText)));
        }
    }

    @Test
    public void sortAndCategory_workTogetherAndSurviveRotation() {
        ActivityController<BranchListActivity> controller = openFromHome(patrasSearch());
        waitUntil(() -> count(controller.get(), R.id.branchesList) == 11);
        assertEquals("Μικρότερη απόσταση", text(controller.get(), R.id.sortButton));

        sortBy(controller.get(), BY_RATING);
        assertEquals("Υψηλότερη βαθμολογία", text(controller.get(), R.id.sortButton));
        waitForFirst(controller.get(), "Σκάλα Barber");
        clickCategory(controller.get(), "Μαλλιά");
        waitForFirst(controller.get(), "Μωβ Hair Studio");
        assertEquals("1 κατάστημα", text(controller.get(), R.id.countText));

        controller.recreate();
        waitForFirst(controller.get(), "Μωβ Hair Studio");
        assertEquals(1, count(controller.get(), R.id.branchesList));
        assertEquals("Υψηλότερη βαθμολογία", text(controller.get(), R.id.sortButton));

        clickCategory(controller.get(), "Όλα");
        sortBy(controller.get(), BY_NAME);
        // Χωρίς τον τόνο του το «Άνθος» μπαίνει μετά την «Αγία Σοφία» και πριν από τον «Λωτό».
        waitForFirst(controller.get(), "Αγία Σοφία Cuts");
        assertEquals("Άνθος Nails",
                rowText(controller.get(), R.id.branchesList, 1, R.id.nameText));
    }

    @Test
    public void mapButton_keepsFiltersAndListFollowsTheMap() {
        BranchListActivity list = openFromHome(patrasSearch()).get();
        waitUntil(() -> count(list, R.id.branchesList) == 11);
        sortBy(list, BY_RATING);
        clickCategory(list, "Κουρείο");
        waitUntil(() -> count(list, R.id.branchesList) == 8);
        click(list, R.id.mapButton);

        Intent mapIntent = nextIntent(list, MapActivity.class);
        assertEquals(ServiceCategory.BARBER, DirectoryExtras.readCategory(mapIntent));
        MapActivity map = open(MapActivity.class, mapIntent).get();
        // Οκτώ κουρεία και το σημείο από το οποίο μετρά η απόσταση.
        waitUntil(() -> map.<MapView>findViewById(R.id.map).getOverlays().size() == 9);
        clickCategory(map, "Αισθητική");
        click(map, R.id.listButton);
        assertTrue("Η λίστα είναι ακριβώς από κάτω", map.isFinishing());

        shadowOf(list).receiveResult(
                mapIntent, Activity.RESULT_OK, shadowOf(map).getResultIntent());
        waitForFirst(list, "Λωτός Skin Care");
        assertEquals("1 κατάστημα", text(list, R.id.countText));
        assertEquals("Υψηλότερη βαθμολογία", text(list, R.id.sortButton));
    }

    @Test
    public void otherOrigin_changesDistancesAndReturnsToHome() {
        ActivityController<HomeActivity> home = openHome(patrasSearch());
        click(home.get(), R.id.allBranchesButton);
        Intent listIntent = nextIntent(home.get(), BranchListActivity.class);
        BranchListActivity list = open(BranchListActivity.class, listIntent).get();
        waitUntil(() -> count(list, R.id.branchesList) == 11);

        click(list, R.id.originButton);
        Intent areaIntent = nextIntent(list, AreaActivity.class);
        SearchOrigin rio = SearchOrigin.address("Ρίο", new GeoPoint(38.3000, 21.7800));
        shadowOf(list).receiveResult(areaIntent, Activity.RESULT_OK,
                new Intent().putExtra(SearchExtras.ORIGIN, rio));
        waitForFirst(list, "Ρίο Barber");
        assertEquals("Από: Ρίο", text(list, R.id.originButton));
        assertEquals("Κανένα δεν λείπει επειδή είναι μακριά", 11,
                count(list, R.id.branchesList));

        // Η αρχική κρατά το νέο σημείο, αλλά και τις υπηρεσίες που είχε.
        shadowOf(home.get()).receiveResult(
                listIntent, Activity.RESULT_OK, shadowOf(list).getResultIntent());
        waitUntil(() -> "Κοντά στο σημείο «Ρίο»".equals(text(home.get(), R.id.nearbyTitle)));
        click(home.get(), R.id.findAppointmentButton);
        SearchCriteria kept = SearchExtras.readCriteria(
                shadowOf(home.get()).getNextStartedActivity());
        assertEquals(rio, kept.getOrigin());
        assertEquals(patrasSearch().getServiceIds(), kept.getServiceIds());
    }

    @Test
    public void heart_isSavedForUserAndExplainedToGuest() {
        BranchListActivity list = openFromHome(patrasSearch()).get();
        waitUntil(() -> count(list, R.id.branchesList) == 11);
        heart(list).performClick();
        idle();
        assertEquals("Τα αγαπημένα αποθηκεύονται μόνο για συνδεδεμένους χρήστες.",
                text(list, com.google.android.material.R.id.snackbar_text));
        assertFalse(heart(list).isSelected());

        TestUsers.signIn(DemoUsers.ARIS);
        heart(list).performClick();
        waitUntil(() -> heart(list).isSelected());
        heart(list).performClick();
        waitUntil(() -> !heart(list).isSelected());
    }

    @Test
    public void categoryWithoutBranches_offersAllOfThem() {
        BranchListActivity list = open(BranchListActivity.class, BranchListActivity.createIntent(
                RuntimeEnvironment.getApplication(), SearchOrigin.DEFAULT,
                ServiceCategory.TATTOO)).get();
        waitUntil(() -> isVisible(list, R.id.emptyState));
        assertEquals("0 καταστήματα", text(list, R.id.countText));
        assertEquals("Δεν υπάρχουν καταστήματα εδώ ακόμη", text(list, R.id.emptyTitle));
        click(list, R.id.emptyButton);
        waitUntil(() -> count(list, R.id.branchesList) == 11);
        assertFalse(isVisible(list, R.id.emptyState));
    }

    // ----- Βοηθητικές μέθοδοι -----

    private static ActivityController<HomeActivity> openHome(SearchCriteria criteria) {
        return open(HomeActivity.class, new Intent().putExtra(SearchExtras.CRITERIA, criteria));
    }

    private static ActivityController<BranchListActivity> openFromHome(SearchCriteria criteria) {
        HomeActivity home = openHome(criteria).get();
        click(home, R.id.allBranchesButton);
        return openNext(home, BranchListActivity.class);
    }

    private static void sortBy(BranchListActivity list, int option) {
        click(list, R.id.sortButton);
        dialog().getListView().performItemClick(null, option, option);
        idle();
    }

    private static void waitForFirst(BranchListActivity list, String name) {
        waitUntil(() -> count(list, R.id.branchesList) > 0
                && name.equals(rowText(list, R.id.branchesList, 0, R.id.nameText)));
    }

    private static View heart(BranchListActivity list) {
        return row(list, R.id.branchesList, 0).findViewById(R.id.favoriteButton);
    }
}
