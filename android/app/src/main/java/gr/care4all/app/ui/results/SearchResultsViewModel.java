package gr.care4all.app.ui.results;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MediatorLiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.SavedStateHandle;
import androidx.lifecycle.ViewModel;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;

import gr.care4all.app.data.model.Branch;
import gr.care4all.app.data.model.Service;
import gr.care4all.app.data.repository.BranchRepository;
import gr.care4all.app.data.repository.FavoriteRepository;
import gr.care4all.app.data.repository.RepositoryProvider;
import gr.care4all.app.search.Availability;
import gr.care4all.app.search.BusyTime;
import gr.care4all.app.search.FilterSuggester;
import gr.care4all.app.search.FilterSuggestion;
import gr.care4all.app.search.SearchCriteria;
import gr.care4all.app.search.SearchEngine;
import gr.care4all.app.search.SearchOrigin;
import gr.care4all.app.search.SearchOutcome;
import gr.care4all.app.search.SortOption;
import gr.care4all.app.ui.common.DefaultSearch;
import gr.care4all.app.ui.common.SearchExtras;

/**
 * Ενώνει τα κριτήρια του Intent με τα καταστήματα και τις δεσμευμένες ώρες, και εκτελεί την
 * αναζήτηση. Μετά από νέα κράτηση ή ακύρωση τα αποτελέσματα υπολογίζονται ξανά μόνα τους.
 */
public class SearchResultsViewModel extends ViewModel {

    private final SearchEngine searchEngine = new SearchEngine();
    private final FavoriteRepository favorites = RepositoryProvider.getFavoriteRepository();
    private final MutableLiveData<SearchCriteria> criteria;
    private final LiveData<List<Service>> services;
    private final LiveData<List<Branch>> branches;
    private final LiveData<List<BusyTime>> busyTimes;
    private final MediatorLiveData<SearchOutcome> outcome = new MediatorLiveData<>();
    private final MutableLiveData<List<FilterSuggestion>> suggestions =
            new MutableLiveData<>(Collections.emptyList());

    public SearchResultsViewModel(SavedStateHandle savedState) {
        criteria = savedState.getLiveData(SearchExtras.CRITERIA);
        if (criteria.getValue() == null) {
            criteria.setValue(DefaultSearch.create());
        }
        BranchRepository repository = RepositoryProvider.getBranchRepository();
        services = repository.getServices();
        branches = repository.getBranches();
        busyTimes = RepositoryProvider.getBookingRepository().getBusyTimes();
        outcome.addSource(branches, value -> search());
        outcome.addSource(busyTimes, value -> search());
        outcome.addSource(criteria, value -> search());
    }

    public LiveData<SearchCriteria> getCriteria() {
        return criteria;
    }

    public LiveData<List<Service>> getServices() {
        return services;
    }

    protected LiveData<List<Branch>> getBranches() {
        return branches;
    }

    public LiveData<SearchOutcome> getOutcome() {
        return outcome;
    }

    /** Αλλαγές που θα έφερναν αποτελέσματα. Υπάρχουν μόνο όταν η αναζήτηση δεν βρήκε τίποτα. */
    LiveData<List<FilterSuggestion>> getSuggestions() {
        return suggestions;
    }

    public LiveData<List<Integer>> getFavoriteIds() {
        return favorites.getBranchIds();
    }

    /** Επιστρέφει false για τον επισκέπτη, που δεν αποθηκεύει αγαπημένα. */
    public boolean setFavorite(int branchId, boolean favorite) {
        return favorites.setFavorite(branchId, favorite);
    }

    /** Για την επιστροφή από τον χάρτη, όπου μπορεί να άλλαξε το σημείο αναφοράς. */
    public void setCriteria(SearchCriteria newCriteria) {
        criteria.setValue(newCriteria);
    }

    public void setOrigin(SearchOrigin origin) {
        criteria.setValue(criteria.getValue().withOrigin(origin));
    }

    public void setSortOption(SortOption sortOption) {
        criteria.setValue(criteria.getValue().withSortOption(sortOption));
    }

    private void search() {
        // Περιμένουμε και τις δύο πηγές, για να μη φανεί στιγμιαία ελεύθερη μια δεσμευμένη ώρα.
        if (branches.getValue() == null || busyTimes.getValue() == null) {
            return;
        }
        Availability availability = new Availability(
                LocalDateTime.now(RepositoryProvider.getClock()), busyTimes.getValue());
        SearchOutcome found = searchEngine.search(
                branches.getValue(), criteria.getValue(), availability);
        suggestions.setValue(!found.getResults().isEmpty() ? Collections.emptyList()
                : new FilterSuggester(branches.getValue(), availability)
                        .suggestFor(criteria.getValue()));
        outcome.setValue(found);
    }
}
