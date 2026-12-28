package gr.care4all.app.ui;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.robolectric.Shadows.shadowOf;
import static gr.care4all.app.data.repository.DemoUsers.ARIS;
import static gr.care4all.app.testing.Screens.click;
import static gr.care4all.app.testing.Screens.count;
import static gr.care4all.app.testing.Screens.open;
import static gr.care4all.app.testing.Screens.openNext;
import static gr.care4all.app.testing.Screens.row;
import static gr.care4all.app.testing.Screens.rowText;
import static gr.care4all.app.testing.Screens.text;
import static gr.care4all.app.testing.Screens.waitUntil;
import static gr.care4all.app.testing.TestBranches.SUNDAY_MORNING;
import static gr.care4all.app.testing.TestBranches.patrasSearch;

import android.app.Activity;
import android.content.Intent;
import android.view.ViewGroup;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.chip.Chip;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;

import java.util.Collections;

import gr.care4all.app.R;
import gr.care4all.app.catalog.CatalogChoice;
import gr.care4all.app.catalog.CatalogData;
import gr.care4all.app.data.model.Branch;
import gr.care4all.app.search.Availability;
import gr.care4all.app.search.SearchCriteria;
import gr.care4all.app.search.VisitPlan;
import gr.care4all.app.search.VisitPlanner;
import gr.care4all.app.testing.TestBookings;
import gr.care4all.app.testing.TestUsers;
import gr.care4all.app.ui.bookings.BookingsActivity;
import gr.care4all.app.ui.common.SearchExtras;
import gr.care4all.app.ui.credits.CreditsActivity;
import gr.care4all.app.ui.home.HomeActivity;
import gr.care4all.app.ui.profile.ProfileActivity;
import gr.care4all.app.ui.results.SearchResultsActivity;
import gr.care4all.app.ui.services.ServiceSelectionActivity;

/** Η εναλλαγή του καταλόγου επίδειξης και οι δημιουργοί των φωτογραφιών (Robolectric). */
@RunWith(RobolectricTestRunner.class)
public class CatalogScreenTest {

    private static final int SPA = 41;
    private static final int MASSAGE = 47;

    @Test
    public void changeOfCatalogue_isSeenByOpenScreens() {
        HomeActivity home = open(HomeActivity.class).get();
        waitUntil(() -> count(home, R.id.categoryList) == 4);
        assertEquals(10, count(home, R.id.nearbyList));
        SearchResultsActivity results = open(SearchResultsActivity.class,
                new Intent().putExtra(SearchExtras.CRITERIA, patrasSearch())).get();
        waitUntil(() -> count(results, R.id.resultsList) == 2);

        ProfileActivity profile = open(ProfileActivity.class).get();
        MaterialButton basic = profile.findViewById(R.id.catalogBasic);
        MaterialButton patras = profile.findViewById(R.id.catalogPatras);
        assertTrue(basic.isChecked());
        click(profile, R.id.catalogPatras);
        waitUntil(() -> count(home, R.id.categoryList) == 9);
        assertTrue(patras.isChecked());
        assertFalse(basic.isChecked());
        // Στο αρχικό σενάριο τα νέα καταστήματα δεν αλλάζουν τα αποτελέσματα.
        assertEquals(2, count(results, R.id.resultsList));

        click(profile, R.id.catalogBasic);
        waitUntil(() -> count(home, R.id.categoryList) == 4);
        assertTrue(basic.isChecked());
    }

    @Test
    public void categoryOfHome_opensItsServices() {
        ProfileActivity profile = open(ProfileActivity.class).get();
        click(profile, R.id.catalogPatras);
        HomeActivity home = open(HomeActivity.class).get();
        waitUntil(() -> count(home, R.id.categoryList) == 9);
        assertEquals("Φρύδια", rowText(home, R.id.categoryList, 4, R.id.categoryName));
        row(home, R.id.categoryList, 4).performClick();

        ServiceSelectionActivity services = open(ServiceSelectionActivity.class,
                shadowOf(home).getNextStartedActivityForResult().intent).get();
        ViewGroup chips = services.findViewById(R.id.categoryChips);
        waitUntil(() -> chips.getChildCount() == 9);
        assertTrue(((Chip) chips.getChildAt(4)).isChecked());
        assertEquals("Φρύδια και βλεφαρίδες", text(services, R.id.sectionTitle));

        chips.getChildAt(8).performClick();
        assertEquals("Τατουάζ και τρύπημα", text(services, R.id.sectionTitle));
        assertFalse(((Chip) chips.getChildAt(4)).isChecked());
    }

    /** Στον βασικό κατάλογο δεν υπάρχει μασάζ, αλλά η κράτηση θυμάται τι έκλεισε ο πελάτης. */
    @Test
    public void bookingOfTheOtherCatalogue_isStillReadable() {
        ProfileActivity profile = open(ProfileActivity.class).get();
        click(profile, R.id.catalogPatras);
        TestUsers.signIn(ARIS);
        assertTrue(TestBookings.confirm(ARIS, planMassage()).isSuccess());

        click(profile, R.id.catalogBasic);
        BookingsActivity bookings = open(BookingsActivity.class).get();
        waitUntil(() -> count(bookings, R.id.bookingsList) == 1);
        assertEquals("Αλμύρα Spa", rowText(bookings, R.id.bookingsList, 0, R.id.summaryName));
        assertEquals("Χαλαρωτικό μασάζ",
                rowText(bookings, R.id.bookingsList, 0, R.id.summaryDetail));
    }

    private static VisitPlan planMassage() {
        CatalogData catalog = CatalogData.load(CatalogChoice.PATRAS);
        SearchCriteria criteria = patrasSearch().withServiceIds(Collections.singleton(MASSAGE));
        for (Branch branch : catalog.getPublishedBranches()) {
            if (branch.getId() == SPA) {
                return new VisitPlanner().findFirstPlan(branch, criteria, new Availability(
                        SUNDAY_MORNING, catalog.createPhoneAppointments(
                                SUNDAY_MORNING.toLocalDate())));
            }
        }
        throw new AssertionError("Λείπει το spa");
    }

    @Test
    public void credits_openThePhotoAndItsLicence() {
        ProfileActivity profile = open(ProfileActivity.class).get();
        click(profile, R.id.creditsButton);
        CreditsActivity credits = openNext(profile, CreditsActivity.class).get();
        waitUntil(() -> count(credits, R.id.creditList) == 78);

        row(credits, R.id.creditList, 0).performClick();
        assertTrue(openedPage(credits).startsWith("https://www.flickr.com/photos/"));
        row(credits, R.id.creditList, 0).findViewById(R.id.licenseButton).performClick();
        assertEquals("https://creativecommons.org/licenses/by/2.0/deed.en", openedPage(credits));
    }

    /** Η διεύθυνση που ζήτησε η οθόνη από τον browser. */
    private static String openedPage(Activity activity) {
        Intent intent = shadowOf(activity).getNextStartedActivity();
        assertEquals(Intent.ACTION_VIEW, intent.getAction());
        return intent.getDataString();
    }
}
