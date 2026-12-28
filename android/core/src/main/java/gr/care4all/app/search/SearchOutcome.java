package gr.care4all.app.search;

import java.util.List;

/** Το σύνολο που επιστρέφει μια αναζήτηση: η λίστα και το «2 από 5» της οθόνης. */
public class SearchOutcome {

    private final List<SearchResult> results;
    private final int candidateCount;

    public SearchOutcome(List<SearchResult> results, int candidateCount) {
        this.results = results;
        this.candidateCount = candidateCount;
    }

    public List<SearchResult> getResults() {
        return results;
    }

    /** Πόσα καταστήματα μέσα στην ακτίνα προσφέρουν όλες τις υπηρεσίες, διαθέσιμα ή όχι. */
    public int getCandidateCount() {
        return candidateCount;
    }
}
