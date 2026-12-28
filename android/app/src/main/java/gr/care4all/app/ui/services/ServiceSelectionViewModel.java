package gr.care4all.app.ui.services;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MediatorLiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.SavedStateHandle;
import androidx.lifecycle.Transformations;
import androidx.lifecycle.ViewModel;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import gr.care4all.app.data.model.Service;
import gr.care4all.app.data.model.ServiceCategory;
import gr.care4all.app.data.repository.RecentSearchRepository;
import gr.care4all.app.data.repository.RepositoryProvider;
import gr.care4all.app.search.CatalogSearch;
import gr.care4all.app.search.SearchCriteria;
import gr.care4all.app.ui.common.DefaultSearch;
import gr.care4all.app.ui.common.LiveCatalogSearch;
import gr.care4all.app.ui.common.SearchExtras;

/**
 * Κρατά τις επιλογές της οθόνης C04 και υπολογίζει ποιες υπηρεσίες φαίνονται.
 *
 * Το SavedStateHandle γεμίζει αυτόματα με τα extras του Intent που άνοιξε την Activity. Ό,τι
 * γράφεται σε αυτό επιβιώνει από περιστροφή, αλλά και αν το Android κλείσει την εφαρμογή στο παρασκήνιο.
 */
public class ServiceSelectionViewModel extends ViewModel {

    private static final String STATE_QUERY = "query";

    private final RecentSearchRepository recentSearches =
            RepositoryProvider.getRecentSearchRepository();
    private final MutableLiveData<SearchCriteria> criteria;
    private final MutableLiveData<ServiceCategory> category;
    private final MutableLiveData<String> query;
    private final LiveData<List<Service>> services;
    /** Ο ίδιος κανόνας με την αναζήτηση της αρχικής, αλλά χωρίς καταστήματα. */
    private final LiveData<CatalogSearch> serviceSearch;
    /** Ξαναϋπολογίζεται όποτε αλλάξει μία από τις πέντε πηγές της. */
    private final MediatorLiveData<List<ServiceListItem>> visibleServices = new MediatorLiveData<>();

    public ServiceSelectionViewModel(SavedStateHandle savedState) {
        criteria = savedState.getLiveData(SearchExtras.CRITERIA);
        category = savedState.getLiveData(SearchExtras.CATEGORY);
        query = savedState.getLiveData(STATE_QUERY);
        if (criteria.getValue() == null) {
            criteria.setValue(DefaultSearch.create());
        }
        if (category.getValue() == null) {
            category.setValue(ServiceCategory.BARBER);
        }
        if (query.getValue() == null) {
            query.setValue("");
        }

        services = RepositoryProvider.getBranchRepository().getServices();
        serviceSearch = Transformations.map(services,
                list -> new CatalogSearch(list, Collections.emptyList()));
        visibleServices.addSource(services, value -> updateVisibleServices());
        visibleServices.addSource(serviceSearch, value -> updateVisibleServices());
        visibleServices.addSource(criteria, value -> updateVisibleServices());
        visibleServices.addSource(category, value -> updateVisibleServices());
        visibleServices.addSource(query, value -> updateVisibleServices());
    }

    public LiveData<SearchCriteria> getCriteria() {
        return criteria;
    }

    /** Όλες οι υπηρεσίες του καταλόγου, για τα ονόματα όσων έχουν επιλεγεί. */
    public LiveData<List<Service>> getServices() {
        return services;
    }

    public LiveData<List<ServiceCategory>> getCategories() {
        return Transformations.map(services, ServiceCategory::usedBy);
    }

    public LiveData<ServiceCategory> getCategory() {
        return category;
    }

    public LiveData<String> getQuery() {
        return query;
    }

    public LiveData<List<ServiceListItem>> getVisibleServices() {
        return visibleServices;
    }

    public void setCriteria(SearchCriteria newCriteria) {
        criteria.setValue(newCriteria);
    }

    public void setCategory(ServiceCategory newCategory) {
        category.setValue(newCategory);
    }

    public void setQuery(String newQuery) {
        query.setValue(newQuery);
    }

    /** Μόνο όσες βρίσκουν υπηρεσία. Η αρχική κρατά στην ίδια λίστα και ονόματα καταστημάτων. */
    public LiveData<List<String>> getRecentSearches() {
        LiveData<CatalogSearch> wholeSearch =
                new LiveCatalogSearch(criteria.getValue().getOrigin());
        return Transformations.switchMap(wholeSearch, search ->
                Transformations.map(recentSearches.getTexts(), texts -> {
                    List<String> useful = new ArrayList<>(texts);
                    useful.removeIf(text -> search.find(text).getServices().isEmpty());
                    return useful;
                }));
    }

    /** Κρατά το κείμενο μόνο αν βρήκε κάποια υπηρεσία. */
    public void saveSearch() {
        String text = query.getValue().trim();
        if (!text.isEmpty() && !visibleServices.getValue().isEmpty()) {
            recentSearches.save(text);
        }
    }

    public void clearRecentSearches() {
        recentSearches.clear();
    }

    /** Προσθέτει την υπηρεσία αν λείπει, αλλιώς την αφαιρεί. */
    public void toggleService(int serviceId) {
        Set<Integer> selectedIds = new LinkedHashSet<>(criteria.getValue().getServiceIds());
        if (!selectedIds.remove(serviceId)) {
            selectedIds.add(serviceId);
            // Η αναζήτηση βοήθησε, άρα αξίζει να προταθεί ξανά.
            saveSearch();
        }
        criteria.setValue(criteria.getValue().withServiceIds(selectedIds));
    }

    private void updateVisibleServices() {
        if (services.getValue() == null || serviceSearch.getValue() == null) {
            return;
        }
        List<ServiceListItem> items = new ArrayList<>();
        for (Service service : findServices(query.getValue().trim())) {
            boolean selected = criteria.getValue().getServiceIds().contains(service.getId());
            items.add(new ServiceListItem(service, selected));
        }
        visibleServices.setValue(items);
    }

    /** Με κείμενο αναζήτησης ψάχνουμε σε όλες τις κατηγορίες. */
    private List<Service> findServices(String text) {
        if (!text.isEmpty()) {
            return serviceSearch.getValue().find(text).getServices();
        }
        List<Service> found = new ArrayList<>(services.getValue());
        found.removeIf(service -> !service.belongsTo(category.getValue()));
        return found;
    }
}
