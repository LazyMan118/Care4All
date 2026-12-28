package gr.care4all.app.ui.common;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MediatorLiveData;

import java.util.List;

import gr.care4all.app.data.model.Branch;
import gr.care4all.app.data.model.Service;
import gr.care4all.app.data.repository.BranchRepository;
import gr.care4all.app.data.repository.RepositoryProvider;
import gr.care4all.app.search.BranchDirectory;
import gr.care4all.app.search.BranchSort;
import gr.care4all.app.search.CatalogSearch;
import gr.care4all.app.search.SearchOrigin;

/**
 * Η αναζήτηση πάνω στα στοιχεία του repository. Ετοιμάζεται μία φορά και ξανά μόνο όταν αλλάξει ο
 * κατάλογος, π.χ. όταν ο server στείλει νέο κατάστημα.
 */
public class LiveCatalogSearch extends MediatorLiveData<CatalogSearch> {

    private final LiveData<List<Service>> services;
    private final LiveData<List<Branch>> branches;
    private final SearchOrigin origin;

    /** @param origin όσα καταστήματα ταιριάζουν εξίσου εμφανίζονται με το πιο κοντινό πρώτο */
    public LiveCatalogSearch(SearchOrigin origin) {
        BranchRepository repository = RepositoryProvider.getBranchRepository();
        this.services = repository.getServices();
        this.branches = repository.getBranches();
        this.origin = origin;
        addSource(services, value -> update());
        addSource(branches, value -> update());
    }

    private void update() {
        if (services.getValue() != null && branches.getValue() != null) {
            setValue(new CatalogSearch(services.getValue(), BranchDirectory.list(
                    branches.getValue(), null, BranchSort.SHORTEST_DISTANCE, origin)));
        }
    }
}
