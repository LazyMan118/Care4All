package gr.care4all.app.search;

import java.time.LocalDate;
import java.time.LocalDateTime;

/** Ελέγχει αν τα κριτήρια έχουν νόημα πριν ξεκινήσει η αναζήτηση. */
public final class SearchCriteriaValidator {

    private SearchCriteriaValidator() {
    }

    /**
     * Επιστρέφει το πρώτο λάθος ή null αν όλα είναι σωστά.
     * Η τρέχουσα ώρα δίνεται ως παράμετρος, ώστε τα unit tests να μην εξαρτώνται από το ρολόι.
     */
    public static SearchError findError(SearchCriteria criteria, LocalDateTime now) {
        LocalDate today = now.toLocalDate();
        if (criteria.getServiceIds().isEmpty()) {
            return SearchError.NO_SERVICES;
        }
        if (criteria.getDate().isBefore(today)) {
            return SearchError.DATE_IN_PAST;
        }
        if (!criteria.getStartTime().isBefore(criteria.getEndTime())) {
            return SearchError.INVALID_TIME_RANGE;
        }
        // Το «όλη η ημέρα» δεν ζητά ώρα έναρξης, άρα ισχύει και για όση ημέρα απομένει σήμερα.
        if (criteria.getDate().equals(today) && !criteria.isWholeDay()
                && criteria.getStartTime().isBefore(now.toLocalTime())) {
            return SearchError.START_TIME_PASSED;
        }
        if (criteria.getRadiusMeters() <= 0) {
            return SearchError.INVALID_RADIUS;
        }
        if (criteria.getMaxCostCents() <= 0) {
            return SearchError.INVALID_MAX_COST;
        }
        return null;
    }
}
