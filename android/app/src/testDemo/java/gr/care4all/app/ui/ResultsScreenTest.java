package gr.care4all.app.ui;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.robolectric.Shadows.shadowOf;
import static gr.care4all.app.testing.Screens.count;
import static gr.care4all.app.testing.Screens.idle;
import static gr.care4all.app.testing.Screens.isVisible;
import static gr.care4all.app.testing.Screens.open;
import static gr.care4all.app.testing.Screens.rowText;
import static gr.care4all.app.testing.Screens.text;
import static gr.care4all.app.testing.Screens.waitUntil;
import static gr.care4all.app.testing.TestBranches.patrasSearch;

import android.content.Intent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;

import java.time.LocalTime;

import gr.care4all.app.R;
import gr.care4all.app.search.SearchCriteria;
import gr.care4all.app.ui.common.SearchExtras;
import gr.care4all.app.ui.results.SearchResultsActivity;

/** C06 όταν η αναζήτηση δεν βρίσκει τίποτα: ποια μία αλλαγή θα έφερνε αποτελέσματα. */
@RunWith(RobolectricTestRunner.class)
public class ResultsScreenTest {

    @Test
    public void lowBudget_offersPriceThatBringsResult() {
        SearchResultsActivity results = openResults(patrasSearch().withMaxCostCents(2000));
        waitUntil(() -> isVisible(results, R.id.emptyState));
        assertEquals("0 από 5 διαθέσιμα", text(results, R.id.countText));
        assertEquals(2, suggestions(results).getChildCount());
        assertEquals("Ακτίνα έως 8 km", title(results, 0));
        assertEquals("Συνολικό κόστος έως 21 €", title(results, 1));

        suggestions(results).getChildAt(1).performClick();
        idle();
        waitUntil(() -> count(results, R.id.resultsList) == 1);
        assertFalse(isVisible(results, R.id.emptyState));
        assertEquals("Στοά Barber", rowText(results, R.id.resultsList, 0, R.id.nameText));
        assertEquals("έως 21 € · 3 km", text(results, R.id.limitsText));

        // Τα φίλτρα και η αρχική θα δείξουν και εκείνα τη νέα τιμή.
        SearchCriteria returned = SearchExtras.readCriteria(shadowOf(results).getResultIntent());
        assertEquals(2100, returned.getMaxCostCents());
    }

    @Test
    public void closedHours_offerWholeDay() {
        SearchResultsActivity results = openResults(patrasSearch()
                .withStartTime(LocalTime.of(5, 0)).withEndTime(LocalTime.of(6, 0)));
        waitUntil(() -> isVisible(results, R.id.emptyState));
        assertEquals("Οποιαδήποτε ώρα της ημέρας", title(results, 0));

        suggestions(results).getChildAt(0).performClick();
        waitUntil(() -> count(results, R.id.resultsList) > 0);
        assertEquals("Τρίτη 29 Δεκ · όλη η ημέρα", text(results, R.id.whenText));
        assertTrue(SearchExtras.readCriteria(
                shadowOf(results).getResultIntent()).isWholeDay());
    }

    private static SearchResultsActivity openResults(SearchCriteria criteria) {
        return open(SearchResultsActivity.class,
                new Intent().putExtra(SearchExtras.CRITERIA, criteria)).get();
    }

    private static ViewGroup suggestions(SearchResultsActivity results) {
        return results.findViewById(R.id.suggestionCards);
    }

    private static String title(SearchResultsActivity results, int position) {
        View card = suggestions(results).getChildAt(position);
        return text((TextView) card.findViewById(R.id.linkTitle));
    }
}
