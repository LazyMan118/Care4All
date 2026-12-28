package gr.care4all.app.search;

import java.util.ArrayList;
import java.util.List;

import gr.care4all.app.data.model.Branch;

/**
 * Όταν μια αναζήτηση δεν βρίσκει τίποτα, χαλαρώνει ένα φίλτρο κάθε φορά και ξαναψάχνει με τον ίδιο
 * αλγόριθμο. Προτείνει μόνο αλλαγές που φέρνουν αποτελέσματα, ώστε ο πελάτης να μη δοκιμάζει στην
 * τύχη.
 */
public class FilterSuggester {

    /** Έως εδώ φτάνει και ο slider της απόστασης. */
    private static final int LARGEST_RADIUS_METERS = 10_000;

    private final SearchEngine engine = new SearchEngine();
    private final List<Branch> branches;
    private final Availability availability;

    public FilterSuggester(List<Branch> branches, Availability availability) {
        this.branches = branches;
        this.availability = availability;
    }

    /** Η λίστα είναι κενή όταν δεν αρκεί καμία αλλαγή μόνη της. */
    public List<FilterSuggestion> suggestFor(SearchCriteria criteria) {
        List<FilterSuggestion> suggestions = new ArrayList<>();
        if (criteria.getServiceIds().isEmpty()) {
            return suggestions;
        }
        addIfUseful(suggestions, FilterSuggestion.Filter.TIME, criteria.withWholeDay());

        // Όχι η μέγιστη ακτίνα, αλλά όση φτάνει ως το πιο κοντινό διαθέσιμο κατάστημα.
        List<SearchResult> nearest = search(criteria.withRadiusMeters(LARGEST_RADIUS_METERS)
                .withSortOption(SortOption.SHORTEST_DISTANCE));
        if (!nearest.isEmpty()) {
            addIfUseful(suggestions, FilterSuggestion.Filter.RADIUS, criteria.withRadiusMeters(
                    roundUp(nearest.get(0).getDistanceMeters(), 1000)));
        }

        // Αντίστοιχα, όσο κοστίζει το φθηνότερο.
        List<SearchResult> cheapest = search(criteria.withMaxCostCents(Integer.MAX_VALUE)
                .withSortOption(SortOption.LOWEST_PRICE));
        if (!cheapest.isEmpty()) {
            addIfUseful(suggestions, FilterSuggestion.Filter.COST, criteria.withMaxCostCents(
                    roundUp(cheapest.get(0).getTotalPriceCents(), 100)));
        }
        return suggestions;
    }

    private void addIfUseful(List<FilterSuggestion> suggestions, FilterSuggestion.Filter filter,
                             SearchCriteria criteria) {
        int resultCount = search(criteria).size();
        if (resultCount > 0) {
            suggestions.add(new FilterSuggestion(filter, criteria, resultCount));
        }
    }

    private List<SearchResult> search(SearchCriteria criteria) {
        return engine.search(branches, criteria, availability).getResults();
    }

    /** Σε ολόκληρα χιλιόμετρα ή ευρώ, όπως τα γράφουν και τα φίλτρα. */
    private static int roundUp(int value, int step) {
        return (value + step - 1) / step * step;
    }
}
