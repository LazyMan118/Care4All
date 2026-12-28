package gr.care4all.app.ui.branch;

import gr.care4all.app.data.model.BranchService;
import gr.care4all.app.data.model.Service;

/** Μία γραμμή υπηρεσίας της C08: ποια είναι, πόσο κοστίζει εδώ και αν έχει επιλεγεί. */
class BranchServiceRow {

    final Service service;
    final BranchService offer;
    final boolean selected;

    BranchServiceRow(Service service, BranchService offer, boolean selected) {
        this.service = service;
        this.offer = offer;
        this.selected = selected;
    }
}
