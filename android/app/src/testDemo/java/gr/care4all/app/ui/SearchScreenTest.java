package gr.care4all.app.ui;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.robolectric.Shadows.shadowOf;
import static gr.care4all.app.testing.Screens.click;
import static gr.care4all.app.testing.Screens.count;
import static gr.care4all.app.testing.Screens.idle;
import static gr.care4all.app.testing.Screens.isVisible;
import static gr.care4all.app.testing.Screens.nextIntent;
import static gr.care4all.app.testing.Screens.open;
import static gr.care4all.app.testing.Screens.openNext;
import static gr.care4all.app.testing.Screens.row;
import static gr.care4all.app.testing.Screens.text;
import static gr.care4all.app.testing.Screens.waitForText;
import static gr.care4all.app.testing.Screens.waitUntil;
import static gr.care4all.app.testing.TestBranches.patrasSearch;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.TextView;

import androidx.lifecycle.ViewModelProvider;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.android.controller.ActivityController;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import gr.care4all.app.R;
import gr.care4all.app.catalog.CatalogChoice;
import gr.care4all.app.catalog.CatalogData;
import gr.care4all.app.data.model.Branch;
import gr.care4all.app.data.model.Service;
import gr.care4all.app.data.model.ServiceCategory;
import gr.care4all.app.data.repository.DemoUsers;
import gr.care4all.app.data.repository.RepositoryProvider;
import gr.care4all.app.search.CatalogSearch;
import gr.care4all.app.search.SearchCriteria;
import gr.care4all.app.testing.TestUsers;
import gr.care4all.app.ui.branch.BranchActivity;
import gr.care4all.app.ui.branches.BranchListActivity;
import gr.care4all.app.ui.common.CategoryInfo;
import gr.care4all.app.ui.common.DirectoryExtras;
import gr.care4all.app.ui.common.SearchExtras;
import gr.care4all.app.ui.filters.SearchFiltersActivity;
import gr.care4all.app.ui.filters.SearchFiltersViewModel;
import gr.care4all.app.ui.home.HomeActivity;
import gr.care4all.app.ui.results.SearchResultsActivity;
import gr.care4all.app.ui.search.SearchActivity;
import gr.care4all.app.ui.services.ServiceSelectionActivity;

/** Η ενιαία αναζήτηση υπηρεσιών και καταστημάτων (Robolectric, όχι κινητό). */
@RunWith(RobolectricTestRunner.class)
public class SearchScreenTest {

    private static final String SERVICES = "Υπηρεσίες";
    private static final String BRANCHES = "Καταστήματα";

    // ----- Τι φαίνεται όσο γράφει ο χρήστης -----

    @Test
    public void fieldOfHome_findsServicesAndBranches() {
        SearchActivity search = openFromHome(patrasSearch()).get();
        assertEquals("Υπηρεσία ή κατάστημα", input(search).getHint().toString());
        assertTrue("Το πληκτρολόγιο γράφει αμέσως εκεί", input(search).hasFocus());
        assertTrue(isVisible(search, R.id.startContent));

        write(search, "νύχια");
        waitForRows(search, SERVICES, "Μανικιούρ", "Πεντικιούρ", BRANCHES, "Άνθος Nails");
        assertFalse(isVisible(search, R.id.startContent));
    }

    @Test
    public void results_followEveryChangeOfTheText() {
        SearchActivity search = openFromHome(patrasSearch()).get();
        write(search, "στοα");
        waitForRows(search, BRANCHES, "Στοά Barber");
        write(search, "κούρεμα");
        waitForRows(search, SERVICES, "Ανδρικό κούρεμα", "Γυναικείο κούρεμα");
        write(search, "Ρίο");
        waitForRows(search, BRANCHES, "Ρίο Barber");
        write(search, "barber");
        waitUntil(() -> count(search, R.id.resultsList) == 9); // ο τίτλος και οκτώ κουρεία
        assertEquals(BRANCHES, shownRows(search).get(0));

        write(search, "");
        waitUntil(() -> isVisible(search, R.id.startContent));
        assertEquals(Collections.emptyList(), shownRows(search));
    }

    @Test
    public void unknownText_isExplainedAndOffersAllBranches() {
        SearchActivity search = openFromHome(patrasSearch()).get();
        write(search, "ξενοδοχείο");
        waitUntil(() -> isVisible(search, R.id.emptyState));
        assertEquals("Δεν βρέθηκε κάτι για «ξενοδοχείο»", text(search, R.id.emptyTitle));
        click(search, R.id.emptyButton);
        BranchListActivity list = openNext(search, BranchListActivity.class).get();
        waitUntil(() -> count(list, R.id.branchesList) == 11);

        write(search, "φάρος αγυιά");
        waitForRows(search, BRANCHES, "Φάρος Αγυιά");
        assertFalse(isVisible(search, R.id.emptyState));
    }

    @Test
    public void textAndResults_surviveRotation() {
        ActivityController<SearchActivity> controller = openFromHome(patrasSearch());
        write(controller.get(), "νύχια");
        waitForRows(controller.get(),
                SERVICES, "Μανικιούρ", "Πεντικιούρ", BRANCHES, "Άνθος Nails");
        controller.recreate();
        assertEquals("νύχια", input(controller.get()).getText().toString());
        waitForRows(controller.get(),
                SERVICES, "Μανικιούρ", "Πεντικιούρ", BRANCHES, "Άνθος Nails");
    }

    /** Με πολλές υπηρεσίες τα καταστήματα θα έμεναν χαμηλά, εκεί που δεν τα βλέπει κανείς. */
    @Test
    public void manyServices_areShortenedUntilTheUserAsks() {
        RepositoryProvider.getSettingsRepository().setCatalogChoice(CatalogChoice.PATRAS);
        ActivityController<SearchActivity> controller = openFromHome(patrasSearch());
        write(controller.get(), "νύχια");
        // Δύο τίτλοι, τρεις από τις οκτώ υπηρεσίες και έξι καταστήματα.
        waitUntil(() -> count(controller.get(), R.id.resultsList) == 11);
        assertEquals("Όλες (8)", moreButton(controller.get()).getText().toString());

        moreButton(controller.get()).performClick();
        waitUntil(() -> count(controller.get(), R.id.resultsList) == 16);
        waitUntil(() -> moreButton(controller.get()).getVisibility() == View.GONE);
        controller.recreate();
        waitUntil(() -> count(controller.get(), R.id.resultsList) == 16);

        // Νέο κείμενο, νέα σύντομη λίστα.
        write(controller.get(), "κούρεμα");
        waitUntil(() -> count(controller.get(), R.id.resultsList) == 6);
        write(controller.get(), "νύχια");
        waitUntil(() -> count(controller.get(), R.id.resultsList) == 11);
    }

    // ----- Διαδρομή Α: από την υπηρεσία στα αποτελέσματα -----

    /** Το παράδειγμα της αναφοράς, 2/5, 1/5 και 0/5, από το νέο πεδίο της αρχικής. */
    @Test
    public void serviceFromSearch_reachesResultsOfTheReport() {
        // Η αρχική κρατά Τρίτη 17:00–19:00 και άλλη υπηρεσία από προηγούμενη αναζήτηση.
        SearchActivity search = openFromHome(
                patrasSearch().withServiceIds(Collections.singleton(9))).get();
        write(search, "κούρεμα");
        waitForRows(search, SERVICES, "Ανδρικό κούρεμα", "Γυναικείο κούρεμα");
        row(search, R.id.resultsList, 1).performClick();

        ServiceSelectionActivity services = openForResult(search, ServiceSelectionActivity.class);
        waitUntil(() -> count(services, R.id.servicesList) == 5);
        assertEquals("1 επιλογή", text(services, R.id.selectionCount));
        assertEquals("Κούρεμα", text(services, R.id.selectionNames));
        row(services, R.id.servicesList, 1).performClick();
        waitForText(services, R.id.selectionCount, "2 επιλογές");
        click(services, R.id.continueButton);

        SearchFiltersActivity filters = openForResult(services, SearchFiltersActivity.class);
        assertEquals("Κούρεμα και γένια", text(filters, R.id.servicesText));
        assertResults(filters, 25, "2 από 5 διαθέσιμα");
        assertResults(filters, 22, "1 από 5 διαθέσιμα");
        assertResults(filters, 20, "0 από 5 διαθέσιμα");
    }

    private static void assertResults(SearchFiltersActivity filters, int maxEuros,
                                      String expected) {
        new ViewModelProvider(filters).get(SearchFiltersViewModel.class).setMaxCostEuros(maxEuros);
        idle();
        click(filters, R.id.showResultsButton);
        SearchResultsActivity results = openForResult(filters, SearchResultsActivity.class);
        waitForText(results, R.id.countText, expected);
    }

    @Test
    public void choicesOfTheNextScreens_returnToHome() {
        SearchActivity search = openFromHome(patrasSearch()).get();
        write(search, "μανικιούρ");
        waitUntil(() -> count(search, R.id.resultsList) == 2);
        row(search, R.id.resultsList, 1).performClick();
        Intent servicesIntent = nextIntent(search, ServiceSelectionActivity.class);
        SearchCriteria sent = SearchExtras.readCriteria(servicesIntent);
        assertEquals(1, sent.getServiceIds().size());
        assertEquals(patrasSearch().getDate(), sent.getDate());
        assertEquals(patrasSearch().getStartTime(), sent.getStartTime());
        assertEquals(ServiceCategory.NAILS, DirectoryExtras.readCategory(servicesIntent));

        SearchCriteria changed = sent.withRadiusMeters(8000);
        shadowOf(search).receiveResult(
                servicesIntent, Activity.RESULT_OK, SearchExtras.resultWith(changed));
        idle();
        SearchCriteria returned = SearchExtras.readCriteria(shadowOf(search).getResultIntent());
        assertEquals(8000, returned.getRadiusMeters());
        assertEquals(sent.getServiceIds(), returned.getServiceIds());
        assertEquals("Η αναζήτηση μένει όπως ήταν", "μανικιούρ",
                input(search).getText().toString());
    }

    // ----- Διαδρομή Β: από το κατάστημα -----

    @Test
    public void branchFromSearch_opensItsProfileWithoutOldFilters() {
        SearchActivity search = openFromHome(patrasSearch().withMaxCostCents(100)).get();
        write(search, "στοά");
        waitForRows(search, BRANCHES, "Στοά Barber");
        row(search, R.id.resultsList, 1).performClick();

        Intent intent = nextIntent(search, BranchActivity.class);
        SearchCriteria criteria = SearchExtras.readCriteria(intent);
        assertTrue(criteria.getServiceIds().isEmpty());
        assertTrue(criteria.isWholeDay());
        BranchActivity branch = open(BranchActivity.class, intent).get();
        waitForText(branch, R.id.nameText, "Στοά Barber");
    }

    @Test
    public void heart_isSavedForUserAndExplainedToGuest() {
        SearchActivity search = openFromHome(patrasSearch()).get();
        write(search, "στοά");
        waitForRows(search, BRANCHES, "Στοά Barber");
        heart(search).performClick();
        idle();
        assertEquals("Τα αγαπημένα αποθηκεύονται μόνο για συνδεδεμένους χρήστες.",
                text(search, com.google.android.material.R.id.snackbar_text));

        TestUsers.signIn(DemoUsers.ARIS);
        heart(search).performClick();
        waitUntil(() -> heart(search).isSelected());
    }

    // ----- Πρόσφατες αναζητήσεις -----

    @Test
    public void openedNames_becomeRecentSearches() {
        SearchActivity search = openFromHome(patrasSearch()).get();
        assertFalse(isVisible(search, R.id.recentSection));
        write(search, "στο");
        waitForRows(search, BRANCHES, "Στοά Barber");
        row(search, R.id.resultsList, 1).performClick();
        write(search, "πεντικ");
        waitForRows(search, SERVICES, "Πεντικιούρ");
        row(search, R.id.resultsList, 1).performClick();
        write(search, "");
        waitUntil(() -> recentTexts(search).equals(Arrays.asList("Πεντικιούρ", "Στοά Barber")));

        ((ViewGroup) search.findViewById(R.id.recentChips)).getChildAt(1).performClick();
        assertEquals("Στοά Barber", input(search).getText().toString());
        waitForRows(search, BRANCHES, "Στοά Barber");

        // Στην επιλογή υπηρεσιών ένα όνομα καταστήματος δεν θα έβρισκε τίποτα.
        ServiceSelectionActivity services = open(ServiceSelectionActivity.class).get();
        waitUntil(() -> recentTexts(services).equals(Collections.singletonList("Πεντικιούρ")));

        write(search, "");
        click(search, R.id.clearRecentButton);
        waitUntil(() -> !isVisible(search, R.id.recentSection));
    }

    // ----- Οι λέξεις της αναζήτησης και τα κείμενα της οθόνης -----

    /** Αν αλλάξει το όνομα μιας κατηγορίας στο strings.xml, αλλάζει και η CategoryWords. */
    @Test
    public void everyNameOfCategory_isKnownToTheSearch() {
        CatalogData catalog = CatalogData.load(CatalogChoice.PATRAS);
        CatalogSearch search = new CatalogSearch(
                catalog.getServices(), catalog.getPublishedBranches());
        Context context = RuntimeEnvironment.getApplication();
        for (ServiceCategory category : ServiceCategory.values()) {
            CategoryInfo info = CategoryInfo.of(category);
            for (int name : new int[]{info.name, info.branchType}) {
                String text = context.getString(name);
                for (Branch branch : catalog.getPublishedBranches()) {
                    assertEquals(text + " / " + branch.getName(),
                            branch.getCategory() == category,
                            search.find(text).getBranches().contains(branch));
                }
            }
            // Το «Κουρείο» σημαίνει μόνο καταστήματα. Τα υπόλοιπα είναι και θέμα υπηρεσιών.
            String text = context.getString(info.name);
            for (Service service : catalog.getServices()) {
                assertTrue(text + " / " + service.getName(),
                        category == ServiceCategory.BARBER || !service.belongsTo(category)
                                || search.find(text).getServices().contains(service));
            }
        }
    }

    // ----- Βοηθητικές μέθοδοι -----

    private static ActivityController<SearchActivity> openFromHome(SearchCriteria criteria) {
        HomeActivity home = open(HomeActivity.class,
                new Intent().putExtra(SearchExtras.CRITERIA, criteria)).get();
        click(home, R.id.searchCard);
        return openNext(home, SearchActivity.class);
    }

    /** Για οθόνη που ανοίγει με ActivityResultLauncher πάνω από μία φορά στο ίδιο test. */
    private static <T extends Activity> T openForResult(Activity from, Class<T> expected) {
        T next = openNext(from, expected).get();
        shadowOf(from).clearNextStartedActivities();
        return next;
    }

    private static EditText input(Activity search) {
        return search.findViewById(R.id.searchInput);
    }

    private static void write(Activity search, String text) {
        input(search).setText(text);
        idle();
    }

    private static void waitForRows(SearchActivity search, String... expected) {
        waitUntil(() -> shownRows(search).equals(Arrays.asList(expected)));
    }

    /** Ό,τι διαβάζει ο χρήστης στη λίστα από πάνω προς τα κάτω: τίτλοι και ονόματα. */
    private static List<String> shownRows(SearchActivity search) {
        List<String> texts = new ArrayList<>();
        ViewGroup list = search.findViewById(R.id.resultsList);
        for (int i = 0; list.getVisibility() == View.VISIBLE && i < list.getChildCount(); i++) {
            for (int id : new int[]{R.id.titleText, R.id.linkTitle, R.id.nameText}) {
                TextView view = list.getChildAt(i).findViewById(id);
                if (view != null) {
                    texts.add(view.getText().toString());
                }
            }
        }
        return texts;
    }

    /** Το «Όλες (8)» δίπλα στον τίτλο των υπηρεσιών. */
    private static TextView moreButton(SearchActivity search) {
        return row(search, R.id.resultsList, 0).findViewById(R.id.moreButton);
    }

    private static View heart(SearchActivity search) {
        return row(search, R.id.resultsList, 1).findViewById(R.id.favoriteButton);
    }

    private static List<String> recentTexts(Activity screen) {
        List<String> texts = new ArrayList<>();
        ViewGroup chips = screen.findViewById(R.id.recentChips);
        for (int i = 0; i < chips.getChildCount(); i++) {
            texts.add(((TextView) chips.getChildAt(i)).getText().toString());
        }
        return texts;
    }
}
