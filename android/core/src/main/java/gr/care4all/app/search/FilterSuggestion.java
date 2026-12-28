package gr.care4all.app.search;

/** Αλλαγή ενός μόνο φίλτρου που φέρνει αποτελέσματα, για μια αναζήτηση που δεν βρήκε τίποτα. */
public class FilterSuggestion {

    public enum Filter {
        TIME, RADIUS, COST
    }

    private final Filter filter;
    private final SearchCriteria criteria;
    private final int resultCount;

    FilterSuggestion(Filter filter, SearchCriteria criteria, int resultCount) {
        this.filter = filter;
        this.criteria = criteria;
        this.resultCount = resultCount;
    }

    public Filter getFilter() {
        return filter;
    }

    /** Τα κριτήρια της νέας αναζήτησης: όσα ζήτησε ο πελάτης, με το ένα φίλτρο αλλαγμένο. */
    public SearchCriteria getCriteria() {
        return criteria;
    }

    public int getResultCount() {
        return resultCount;
    }
}
