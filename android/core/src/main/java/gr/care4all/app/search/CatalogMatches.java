package gr.care4all.app.search;

import java.util.List;

import gr.care4all.app.data.model.Branch;
import gr.care4all.app.data.model.Service;

/** Οι δύο ενότητες που βρήκε η {@link CatalogSearch}, με τα πιο σχετικά πρώτα. */
public class CatalogMatches {

    private final List<Service> services;
    private final List<Branch> branches;

    CatalogMatches(List<Service> services, List<Branch> branches) {
        this.services = services;
        this.branches = branches;
    }

    public List<Service> getServices() {
        return services;
    }

    public List<Branch> getBranches() {
        return branches;
    }

    public boolean isEmpty() {
        return services.isEmpty() && branches.isEmpty();
    }
}
