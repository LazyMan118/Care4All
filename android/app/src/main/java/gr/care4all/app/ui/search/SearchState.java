package gr.care4all.app.ui.search;

import java.util.List;

import gr.care4all.app.data.model.Branch;
import gr.care4all.app.data.model.Service;

/** Όλα όσα δείχνει η αναζήτηση μία δεδομένη στιγμή. */
class SearchState {

    /** Τι έγραψε ο χρήστης. Κενό πριν αρχίσει να γράφει. */
    final String text;
    /** Οι υπηρεσίες που φαίνονται. Μπορεί να είναι λιγότερες από όσες βρέθηκαν. */
    final List<Service> services;
    final int foundServices;
    final List<Branch> branches;

    SearchState(String text, List<Service> services, int foundServices, List<Branch> branches) {
        this.text = text;
        this.services = services;
        this.foundServices = foundServices;
        this.branches = branches;
    }

    boolean hasMoreServices() {
        return foundServices > services.size();
    }
}
