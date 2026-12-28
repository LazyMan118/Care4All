package gr.care4all.app.ui;

import static org.junit.Assert.assertEquals;
import static gr.care4all.app.testing.Screens.idle;
import static gr.care4all.app.testing.Screens.open;
import static gr.care4all.app.testing.Screens.text;
import static gr.care4all.app.testing.Screens.waitForText;
import static gr.care4all.app.testing.TestBranches.patrasSearch;

import android.content.Intent;

import androidx.lifecycle.ViewModelProvider;

import com.google.android.material.slider.Slider;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.android.controller.ActivityController;

import java.util.Arrays;
import java.util.HashSet;

import gr.care4all.app.R;
import gr.care4all.app.catalog.CatalogChoice;
import gr.care4all.app.data.repository.RepositoryProvider;
import gr.care4all.app.search.SearchCriteria;
import gr.care4all.app.testing.Observed;
import gr.care4all.app.ui.common.SearchExtras;
import gr.care4all.app.ui.filters.SearchFiltersActivity;
import gr.care4all.app.ui.filters.SearchFiltersViewModel;

/** Το όριο κόστους της C05 ακολουθεί τις τιμές του καταλόγου (Robolectric, όχι κινητό). */
@RunWith(RobolectricTestRunner.class)
public class SearchFiltersScreenTest {

    private static final int KERATIN = 18;
    private static final int BIG_TATTOO = 54;

    @Before
    public void openPatrasCatalogue() {
        RepositoryProvider.getSettingsRepository().setCatalogChoice(CatalogChoice.PATRAS);
        new Observed<>(RepositoryProvider.getBranchRepository().getBranches())
                .await(branches -> branches.size() == 44);
    }

    /** Στο αρχικό σενάριο τα 25 € φτάνουν, άρα η οθόνη ανοίγει όπως στα σχέδια. */
    @Test
    public void usualLimit_staysWhenSomeBranchFits() {
        SearchFiltersActivity filters = openFilters(patrasSearch()).get();
        waitForText(filters, R.id.pricesText, "Τιμές στην Πάτρα: 15,50 € – 24 €");
        assertEquals("25 €", text(filters, R.id.costText));
        assertEquals(50, costSlider(filters).getValueTo(), 0);
    }

    @Test
    public void limit_risesWhenEvenTheCheapestBranchIsDearer() {
        SearchFiltersActivity filters = openFilters(searchFor(KERATIN)).get();
        waitForText(filters, R.id.pricesText, "Τιμές στην Πάτρα: 104 € – 108 €");
        assertEquals("108 €", text(filters, R.id.costText));
        assertEquals(108, costSlider(filters).getValue(), 0);
        assertEquals(110, costSlider(filters).getValueTo(), 0);
    }

    /** Ο χρήστης μπορεί να θέλει να ξοδέψει λιγότερα. Τότε θα δει ότι δεν υπάρχει αποτέλεσμα. */
    @Test
    public void limitOfTheUser_isNeverChanged() {
        ActivityController<SearchFiltersActivity> controller = openFilters(searchFor(KERATIN));
        waitForText(controller.get(), R.id.costText, "108 €");
        new ViewModelProvider(controller.get()).get(SearchFiltersViewModel.class)
                .setMaxCostEuros(30);
        idle();
        assertEquals("30 €", text(controller.get(), R.id.costText));

        SearchFiltersActivity rotated = controller.recreate().get();
        waitForText(rotated, R.id.pricesText, "Τιμές στην Πάτρα: 104 € – 108 €");
        assertEquals("30 €", text(rotated, R.id.costText));
    }

    @Test
    public void impossibleCombination_isExplainedBeforeTheSearch() {
        SearchFiltersActivity filters = openFilters(searchFor(KERATIN, BIG_TATTOO)).get();
        waitForText(filters, R.id.pricesText,
                "Κανένα κατάστημα δεν έχει όλες αυτές τις υπηρεσίες μαζί.");
        assertEquals("25 €", text(filters, R.id.costText));
    }

    private static SearchCriteria searchFor(Integer... serviceIds) {
        return patrasSearch().withServiceIds(new HashSet<>(Arrays.asList(serviceIds)));
    }

    private static ActivityController<SearchFiltersActivity> openFilters(SearchCriteria criteria) {
        return open(SearchFiltersActivity.class,
                new Intent().putExtra(SearchExtras.CRITERIA, criteria));
    }

    private static Slider costSlider(SearchFiltersActivity filters) {
        return filters.findViewById(R.id.costSlider);
    }
}
