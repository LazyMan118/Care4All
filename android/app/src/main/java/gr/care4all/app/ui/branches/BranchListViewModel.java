package gr.care4all.app.ui.branches;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MediatorLiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.SavedStateHandle;
import androidx.lifecycle.ViewModel;

import java.util.List;

import gr.care4all.app.data.model.Branch;
import gr.care4all.app.data.model.ServiceCategory;
import gr.care4all.app.data.repository.FavoriteRepository;
import gr.care4all.app.data.repository.RepositoryProvider;
import gr.care4all.app.search.BranchDirectory;
import gr.care4all.app.search.BranchSort;
import gr.care4all.app.search.SearchOrigin;
import gr.care4all.app.ui.common.SearchExtras;

/**
 * Θυμάται κατηγορία, ταξινόμηση και σημείο αναφοράς του καταλόγου. Τη λίστα τη φτιάχνει το
 * {@link BranchDirectory}, που δεν κοιτά υπηρεσίες, ώρες ή κόστος.
 */
public class BranchListViewModel extends ViewModel {

    private static final String STATE_SORT = "sort";

    private final FavoriteRepository favorites = RepositoryProvider.getFavoriteRepository();
    private final LiveData<List<Branch>> branches =
            RepositoryProvider.getBranchRepository().getBranches();
    private final MutableLiveData<SearchOrigin> origin;
    /** Όσο η τιμή είναι null εμφανίζονται όλες οι κατηγορίες. */
    private final MutableLiveData<ServiceCategory> category;
    private final MutableLiveData<BranchSort> sort;
    private final MediatorLiveData<BranchListState> state = new MediatorLiveData<>();

    public BranchListViewModel(SavedStateHandle savedState) {
        origin = savedState.getLiveData(SearchExtras.ORIGIN);
        if (origin.getValue() == null) {
            origin.setValue(SearchOrigin.DEFAULT);
        }
        category = savedState.getLiveData(SearchExtras.CATEGORY);
        sort = savedState.getLiveData(STATE_SORT, BranchSort.SHORTEST_DISTANCE);

        state.addSource(branches, value -> update());
        state.addSource(origin, value -> update());
        state.addSource(category, value -> update());
        state.addSource(sort, value -> update());
    }

    LiveData<BranchListState> getState() {
        return state;
    }

    LiveData<List<Integer>> getFavoriteIds() {
        return favorites.getBranchIds();
    }

    /** Επιστρέφει false για τον επισκέπτη, που δεν αποθηκεύει αγαπημένα. */
    boolean setFavorite(int branchId, boolean favorite) {
        return favorites.setFavorite(branchId, favorite);
    }

    SearchOrigin getOrigin() {
        return origin.getValue();
    }

    void setOrigin(SearchOrigin newOrigin) {
        origin.setValue(newOrigin);
    }

    /** null για όλες τις κατηγορίες. */
    ServiceCategory getCategory() {
        return category.getValue();
    }

    void setCategory(ServiceCategory newCategory) {
        category.setValue(newCategory);
    }

    BranchSort getSort() {
        return sort.getValue();
    }

    void setSort(BranchSort newSort) {
        sort.setValue(newSort);
    }

    private void update() {
        if (branches.getValue() == null) {
            return;
        }
        List<Branch> listed = BranchDirectory.list(branches.getValue(), category.getValue(),
                sort.getValue(), origin.getValue());
        state.setValue(new BranchListState(listed, BranchDirectory.categoriesOf(
                branches.getValue()), category.getValue(), sort.getValue(), origin.getValue()));
    }
}
