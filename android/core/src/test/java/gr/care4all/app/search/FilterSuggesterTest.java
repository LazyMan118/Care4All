package gr.care4all.app.search;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static gr.care4all.app.testing.TestBranches.noBookings;
import static gr.care4all.app.testing.TestBranches.patrasSearch;

import org.junit.Test;

import java.time.LocalTime;
import java.util.Collections;
import java.util.List;

import gr.care4all.app.catalog.SampleData;

/** Οι προτάσεις όταν η αναζήτηση στα καταστήματα της αναφοράς δεν βρίσκει τίποτα. */
public class FilterSuggesterTest {

    private final FilterSuggester suggester =
            new FilterSuggester(SampleData.createBranches(), noBookings());

    @Test
    public void lowBudget_suggestsCheapestNearbyOrLargerRadius() {
        List<FilterSuggestion> suggestions =
                suggester.suggestFor(patrasSearch().withMaxCostCents(2000));
        assertEquals(2, suggestions.size());

        // Το Ρίο Barber κοστίζει 18 €, αλλά βρίσκεται στα 7,7 km.
        FilterSuggestion farther = suggestions.get(0);
        assertEquals(FilterSuggestion.Filter.RADIUS, farther.getFilter());
        assertEquals(8000, farther.getCriteria().getRadiusMeters());
        assertEquals(2000, farther.getCriteria().getMaxCostCents());

        // Μέσα στα 3 km το φθηνότερο διαθέσιμο είναι η Στοά, με 21 €.
        FilterSuggestion dearer = suggestions.get(1);
        assertEquals(FilterSuggestion.Filter.COST, dearer.getFilter());
        assertEquals(2100, dearer.getCriteria().getMaxCostCents());
        assertEquals(3000, dearer.getCriteria().getRadiusMeters());
        assertEquals(LocalTime.of(17, 0), dearer.getCriteria().getStartTime());
        assertEquals(1, dearer.getResultCount());
    }

    @Test
    public void smallRadius_suggestsDistanceOfNearestAvailableBranch() {
        List<FilterSuggestion> suggestions =
                suggester.suggestFor(patrasSearch().withRadiusMeters(100));

        assertEquals(1, suggestions.size());
        assertEquals(FilterSuggestion.Filter.RADIUS, suggestions.get(0).getFilter());
        assertEquals(1000, suggestions.get(0).getCriteria().getRadiusMeters());
        assertEquals(2, suggestions.get(0).getResultCount());
    }

    @Test
    public void closedHours_suggestsWholeDay() {
        List<FilterSuggestion> suggestions = suggester.suggestFor(patrasSearch()
                .withStartTime(LocalTime.of(5, 0)).withEndTime(LocalTime.of(6, 0)));

        assertEquals(1, suggestions.size());
        assertEquals(FilterSuggestion.Filter.TIME, suggestions.get(0).getFilter());
        assertTrue(suggestions.get(0).getCriteria().isWholeDay());
        assertTrue(suggestions.get(0).getResultCount() >= 2);
    }

    @Test
    public void severalWrongFilters_suggestNothing() {
        // Καμία αλλαγή δεν αρκεί μόνη της, άρα δεν υποσχόμαστε κάτι που δεν ισχύει.
        assertTrue(suggester.suggestFor(patrasSearch()
                .withMaxCostCents(1000).withRadiusMeters(100)).isEmpty());
        assertTrue(suggester.suggestFor(patrasSearch()
                .withServiceIds(Collections.emptySet())).isEmpty());
    }
}
