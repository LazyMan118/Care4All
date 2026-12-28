package gr.care4all.app.ui.favorites;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MediatorLiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import java.util.ArrayList;
import java.util.List;

import gr.care4all.app.data.model.Branch;
import gr.care4all.app.data.repository.FavoriteRepository;
import gr.care4all.app.data.repository.RepositoryProvider;

/** Βρίσκει τα καταστήματα που αντιστοιχούν στα αποθηκευμένα id. */
public class FavoritesViewModel extends ViewModel {

    private final FavoriteRepository favorites = RepositoryProvider.getFavoriteRepository();
    private final LiveData<List<Branch>> branches =
            RepositoryProvider.getBranchRepository().getBranches();
    private final MediatorLiveData<List<Branch>> favoriteBranches = new MediatorLiveData<>();
    private final MutableLiveData<Branch> removed = new MutableLiveData<>();
    /** Όποιο ζήτησε να αφαιρέσει ο χρήστης, μέχρι να φύγει πραγματικά από τη λίστα. */
    private Branch removing;

    public FavoritesViewModel() {
        favoriteBranches.addSource(branches, value -> update());
        favoriteBranches.addSource(favorites.getBranchIds(), value -> update());
    }

    LiveData<Integer> getUserId() {
        return RepositoryProvider.getSessionRepository().getUserId();
    }

    boolean isGuest() {
        return !RepositoryProvider.getSessionRepository().isSignedIn();
    }

    LiveData<List<Branch>> getFavoriteBranches() {
        return favoriteBranches;
    }

    LiveData<List<Integer>> getFavoriteIds() {
        return favorites.getBranchIds();
    }

    void remove(Branch branch) {
        removing = branch;
        favorites.setFavorite(branch.getId(), false);
    }

    void addBack(Branch branch) {
        favorites.setFavorite(branch.getId(), true);
    }

    /** Το κατάστημα που μόλις αφαιρέθηκε ή null όσο δεν υπάρχει νέο. */
    LiveData<Branch> getRemoved() {
        return removed;
    }

    void clearRemoved() {
        removed.setValue(null);
    }

    private void update() {
        List<Integer> ids = favorites.getBranchIds().getValue();
        if (branches.getValue() == null || ids == null) {
            return;
        }
        List<Branch> found = new ArrayList<>();
        for (int id : ids) {
            for (Branch branch : branches.getValue()) {
                if (branch.getId() == id) {
                    found.add(branch);
                }
            }
        }
        favoriteBranches.setValue(found);
        // Στην έκδοση online μεσολαβεί ο server, που μπορεί και να μην απαντήσει.
        if (removing != null && !ids.contains(removing.getId())) {
            removed.setValue(isGuest() ? null : removing);
            removing = null;
        }
    }
}
