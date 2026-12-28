package gr.care4all.app.ui.search;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MediatorLiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.SavedStateHandle;
import androidx.lifecycle.Transformations;
import androidx.lifecycle.ViewModel;

import java.util.List;

import gr.care4all.app.data.model.Service;
import gr.care4all.app.data.repository.FavoriteRepository;
import gr.care4all.app.data.repository.RecentSearchRepository;
import gr.care4all.app.data.repository.RepositoryProvider;
import gr.care4all.app.search.CatalogMatches;
import gr.care4all.app.search.CatalogSearch;
import gr.care4all.app.search.SearchCriteria;
import gr.care4all.app.ui.common.DefaultSearch;
import gr.care4all.app.ui.common.LiveCatalogSearch;
import gr.care4all.app.ui.common.SearchExtras;

/** Ψάχνει ξανά με κάθε γράμμα που γράφει ο χρήστης. Τι ταιριάζει το ορίζει η CatalogSearch. */
public class SearchViewModel extends ViewModel {

    private static final String STATE_TEXT = "text";
    private static final String STATE_ALL_SERVICES = "all_services";
    /** Με περισσότερες υπηρεσίες τα καταστήματα θα έμεναν έξω από την οθόνη. */
    private static final int FIRST_SERVICES = 3;

    private final RecentSearchRepository recentSearches =
            RepositoryProvider.getRecentSearchRepository();
    private final FavoriteRepository favorites = RepositoryProvider.getFavoriteRepository();
    /** Όσα κρατά η αρχική: ημέρα, ώρα, κόστος και σημείο για όποιον διαλέξει υπηρεσία. */
    private final MutableLiveData<SearchCriteria> criteria;
    private final MutableLiveData<String> text;
    private final MutableLiveData<Boolean> allServices;
    private final LiveData<CatalogSearch> catalogSearch;
    private final MediatorLiveData<SearchState> state = new MediatorLiveData<>();

    public SearchViewModel(SavedStateHandle savedState) {
        criteria = savedState.getLiveData(SearchExtras.CRITERIA);
        if (criteria.getValue() == null) {
            criteria.setValue(DefaultSearch.create());
        }
        text = savedState.getLiveData(STATE_TEXT, "");
        allServices = savedState.getLiveData(STATE_ALL_SERVICES, false);
        catalogSearch = Transformations.switchMap(Transformations.distinctUntilChanged(
                Transformations.map(criteria, SearchCriteria::getOrigin)), LiveCatalogSearch::new);

        state.addSource(catalogSearch, value -> update());
        state.addSource(text, value -> update());
        state.addSource(allServices, value -> update());
    }

    LiveData<SearchState> getState() {
        return state;
    }

    String getText() {
        return text.getValue();
    }

    void setText(String newText) {
        if (!newText.equals(text.getValue())) {
            allServices.setValue(false);
            text.setValue(newText);
        }
    }

    void showAllServices() {
        allServices.setValue(true);
    }

    LiveData<SearchCriteria> getCriteria() {
        return criteria;
    }

    void setCriteria(SearchCriteria newCriteria) {
        criteria.setValue(newCriteria);
    }

    LiveData<List<String>> getRecentSearches() {
        return recentSearches.getTexts();
    }

    /** Κρατάμε το όνομα που άνοιξε ο χρήστης και όχι τα λίγα γράμματα που πρόλαβε να γράψει. */
    void rememberChoice(String name) {
        recentSearches.save(name);
    }

    void clearRecentSearches() {
        recentSearches.clear();
    }

    LiveData<List<Integer>> getFavoriteIds() {
        return favorites.getBranchIds();
    }

    /** Επιστρέφει false για τον επισκέπτη, που δεν αποθηκεύει αγαπημένα. */
    boolean setFavorite(int branchId, boolean favorite) {
        return favorites.setFavorite(branchId, favorite);
    }

    private void update() {
        if (catalogSearch.getValue() == null) {
            return;
        }
        String query = text.getValue().trim();
        CatalogMatches matches = catalogSearch.getValue().find(query);
        List<Service> services = matches.getServices();
        boolean tooMany = services.size() > FIRST_SERVICES && !matches.getBranches().isEmpty();
        state.setValue(new SearchState(query,
                tooMany && !allServices.getValue() ? services.subList(0, FIRST_SERVICES) : services,
                services.size(), matches.getBranches()));
    }
}
