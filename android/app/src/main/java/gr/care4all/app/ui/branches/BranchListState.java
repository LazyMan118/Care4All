package gr.care4all.app.ui.branches;

import java.util.List;

import gr.care4all.app.data.model.Branch;
import gr.care4all.app.data.model.ServiceCategory;
import gr.care4all.app.search.BranchSort;
import gr.care4all.app.search.SearchOrigin;

/** Όλα όσα δείχνει ο κατάλογος καταστημάτων μία δεδομένη στιγμή. */
class BranchListState {

    /** Ήδη φιλτραρισμένα και ταξινομημένα. */
    final List<Branch> branches;
    /** Όσες κατηγορίες έχουν κατάστημα. */
    final List<ServiceCategory> categories;
    /** Η επιλεγμένη κατηγορία ή null για όλες. */
    final ServiceCategory category;
    final BranchSort sort;
    final SearchOrigin origin;

    BranchListState(List<Branch> branches, List<ServiceCategory> categories,
                    ServiceCategory category, BranchSort sort, SearchOrigin origin) {
        this.branches = branches;
        this.categories = categories;
        this.category = category;
        this.sort = sort;
        this.origin = origin;
    }
}
