package gr.care4all.app.ui;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.robolectric.Shadows.shadowOf;
import static gr.care4all.app.testing.Screens.click;
import static gr.care4all.app.testing.Screens.clickCategory;
import static gr.care4all.app.testing.Screens.count;
import static gr.care4all.app.testing.Screens.isVisible;
import static gr.care4all.app.testing.Screens.open;
import static gr.care4all.app.testing.Screens.openNext;
import static gr.care4all.app.testing.Screens.row;
import static gr.care4all.app.testing.Screens.rowText;
import static gr.care4all.app.testing.Screens.text;
import static gr.care4all.app.testing.Screens.waitUntil;

import android.app.Activity;
import android.view.View;
import android.widget.EditText;

import org.junit.Test;
import org.osmdroid.views.MapView;

import gr.care4all.app.R;
import gr.care4all.app.catalog.CatalogChoice;
import gr.care4all.app.testing.OnlineTest;
import gr.care4all.app.testing.TestEmulators;
import gr.care4all.app.testing.TestServer;
import gr.care4all.app.ui.bookings.BookingConfirmationActivity;
import gr.care4all.app.ui.bookings.BookingsActivity;
import gr.care4all.app.ui.branch.BranchActivity;
import gr.care4all.app.ui.branches.BranchListActivity;
import gr.care4all.app.ui.checkout.CheckoutActivity;
import gr.care4all.app.ui.favorites.FavoritesActivity;
import gr.care4all.app.ui.home.HomeActivity;
import gr.care4all.app.ui.map.MapActivity;
import gr.care4all.app.ui.search.SearchActivity;
import gr.care4all.app.ui.time.TimeSelectionActivity;

/** Κατάλογος, χάρτης και αναζήτηση της έκδοσης online: όσα δείχνουν έρχονται από τον server. */
public class OnlineDirectoryTest extends OnlineTest {

    private static final String ARIS = "aris@example.com";

    @Override
    protected CatalogChoice getCatalog() {
        return CatalogChoice.PATRAS;
    }

    @Test
    public void listMapAndSearch_showTheBranchesOfTheServer() {
        HomeActivity home = open(HomeActivity.class).get();
        BranchListActivity list = openWith(home, R.id.allBranchesButton, BranchListActivity.class);
        waitUntil(() -> count(list, R.id.branchesList) == 44);
        clickCategory(list, "Μασάζ");
        waitUntil(() -> count(list, R.id.branchesList) == 4);

        MapActivity map = openWith(home, R.id.mapButton, MapActivity.class);
        MapView mapView = map.findViewById(R.id.map);
        // Τα καταστήματα και το σημείο από το οποίο μετρά η απόσταση.
        waitUntil(() -> mapView.getOverlays().size() == 45);

        SearchActivity search = openWith(home, R.id.searchCard, SearchActivity.class);
        ((EditText) search.findViewById(R.id.searchInput)).setText("ριο");
        waitUntil(() -> count(search, R.id.resultsList) == 5); // ο τίτλος και τέσσερα καταστήματα
        assertEquals("Ρίο Barber", rowText(search, R.id.resultsList, 1, R.id.nameText));
    }

    /** Η καρδιά γεμίζει αφού συμφωνήσει ο server και τη βλέπουν όλες οι οθόνες. */
    @Test
    public void heartOfTheList_isSavedByTheServer() {
        signUp("Άρης Μάρκου", ARIS);
        BranchListActivity list = open(BranchListActivity.class).get();
        waitUntil(() -> count(list, R.id.branchesList) == 44);
        String name = rowText(list, R.id.branchesList, 0, R.id.nameText);
        heart(list).performClick();
        waitUntil(() -> heart(list).isSelected());

        FavoritesActivity favorites = open(FavoritesActivity.class).get();
        waitUntil(() -> count(favorites, R.id.favoritesList) == 1);
        assertEquals(name, rowText(favorites, R.id.favoritesList, 0, R.id.nameText));
    }

    /** Η διαδρομή Β μέχρι την κράτηση που επιστρέφει ο server. */
    @Test
    public void bookingFromTheList_isSavedByTheServer() {
        signUp("Άρης Μάρκου", ARIS);
        BranchListActivity list = open(BranchListActivity.class).get();
        waitUntil(() -> count(list, R.id.branchesList) == 44);
        String name = rowText(list, R.id.branchesList, 0, R.id.nameText);
        row(list, R.id.branchesList, 0).performClick();
        BranchActivity branch = openNext(list, BranchActivity.class).get();
        waitUntil(() -> count(branch, R.id.servicesList) > 0);
        row(branch, R.id.servicesList, 0).performClick();
        waitUntil(() -> branch.findViewById(R.id.nextButton).isEnabled());
        click(branch, R.id.nextButton);

        TimeSelectionActivity times = openNext(branch, TimeSelectionActivity.class).get();
        waitUntil(() -> times.findViewById(R.id.nextButton).isEnabled());
        click(times, R.id.nextButton);
        CheckoutActivity checkout = openNext(times, CheckoutActivity.class).get();
        waitUntil(() -> checkout.findViewById(R.id.confirmButton).isEnabled());
        click(checkout, R.id.confirmButton);
        waitUntil(() -> shadowOf(checkout).peekNextStartedActivity() != null);
        openNext(checkout, BookingConfirmationActivity.class);

        BookingsActivity bookings = open(BookingsActivity.class).get();
        waitUntil(() -> count(bookings, R.id.bookingsList) == 1);
        assertEquals(name, rowText(bookings, R.id.bookingsList, 0, R.id.summaryName));
    }

    /** Πριν ξεκινήσει ποτέ ο server η κεντρική βάση είναι άδεια. */
    @Test
    public void emptyCatalogue_isExplainedAndNotShownAsError() throws Exception {
        TestServer.stop();
        TestEmulators.clear();
        BranchListActivity list = open(BranchListActivity.class).get();
        waitUntil(() -> isVisible(list, R.id.emptyState));
        assertEquals("Θα εμφανιστούν μόλις το κινητό συνδεθεί με τον server.",
                text(list, R.id.emptyMessage));
        assertFalse("Δεν υπάρχει κατηγορία για να αλλάξει", isVisible(list, R.id.emptyButton));
    }

    private static <T extends Activity> T openWith(HomeActivity home, int buttonId,
                                                   Class<T> expected) {
        click(home, buttonId);
        T screen = openNext(home, expected).get();
        // Μια οθόνη που ανοίγει για αποτέλεσμα μένει αλλιώς στην ουρά και μπερδεύει την επόμενη.
        shadowOf(home).clearNextStartedActivities();
        return screen;
    }

    private static View heart(BranchListActivity list) {
        return row(list, R.id.branchesList, 0).findViewById(R.id.favoriteButton);
    }
}
