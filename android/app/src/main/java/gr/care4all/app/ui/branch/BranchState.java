package gr.care4all.app.ui.branch;

import java.util.List;

import gr.care4all.app.data.model.Branch;
import gr.care4all.app.data.model.BranchReview;
import gr.care4all.app.data.model.SpecialDays;
import gr.care4all.app.search.SearchCriteria;
import gr.care4all.app.search.VisitPlan;

/**
 * Όσα δείχνει η C08 μια δεδομένη στιγμή. Κάθε αλλαγή φτιάχνει νέο αντικείμενο, οπότε η Activity
 * ζωγραφίζει πάντα μια ολοκληρωμένη και σωστή εικόνα.
 */
class BranchState {

    final Branch branch;
    /** Τα κριτήρια με όσες από τις ζητούμενες υπηρεσίες προσφέρει το κατάστημα. */
    final SearchCriteria criteria;
    final List<BranchServiceRow> rows;
    /** Το νωρίτερο πρόγραμμα στο διάστημα του πελάτη ή null. */
    final VisitPlan firstPlan;
    /** Αργίες και ειδικά ωράρια των επόμενων εβδομάδων. */
    final List<SpecialDays> specialDays;
    /** Οι αξιολογήσεις που φαίνονται τώρα: οι πρώτες ή όλες. */
    final List<BranchReview> reviews;

    BranchState(Branch branch, SearchCriteria criteria, List<BranchServiceRow> rows,
                VisitPlan firstPlan, List<SpecialDays> specialDays, List<BranchReview> reviews) {
        this.branch = branch;
        this.criteria = criteria;
        this.rows = rows;
        this.firstPlan = firstPlan;
        this.specialDays = specialDays;
        this.reviews = reviews;
    }

    boolean hasSelection() {
        return !criteria.getServiceIds().isEmpty();
    }

    boolean hasMoreReviews() {
        return reviews.size() < branch.getRating().getLatest().size();
    }

    int getTotalPriceCents() {
        int total = 0;
        for (BranchServiceRow row : rows) {
            total += row.selected ? row.offer.getPriceCents() : 0;
        }
        return total;
    }

    int getTotalMinutes() {
        int total = 0;
        for (BranchServiceRow row : rows) {
            total += row.selected ? row.offer.getDurationMinutes() : 0;
        }
        return total;
    }
}
