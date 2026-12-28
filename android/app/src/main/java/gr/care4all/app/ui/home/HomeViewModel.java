package gr.care4all.app.ui.home;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.SavedStateHandle;
import androidx.lifecycle.Transformations;
import androidx.lifecycle.ViewModel;

import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;

import gr.care4all.app.booking.BookingLists;
import gr.care4all.app.data.local.Booking;
import gr.care4all.app.data.model.Branch;
import gr.care4all.app.data.model.Service;
import gr.care4all.app.data.model.ServiceCategory;
import gr.care4all.app.data.model.ServiceIds;
import gr.care4all.app.data.model.User;
import gr.care4all.app.data.repository.RepositoryProvider;
import gr.care4all.app.data.repository.SessionRepository;
import gr.care4all.app.search.BranchDirectory;
import gr.care4all.app.search.BranchSort;
import gr.care4all.app.search.SearchCriteria;
import gr.care4all.app.search.SearchOrigin;
import gr.care4all.app.ui.common.DefaultSearch;
import gr.care4all.app.ui.common.SearchExtras;

/** Θυμάται την τελευταία αναζήτηση και ετοιμάζει τα κοντινά καταστήματα της C01. */
public class HomeViewModel extends ViewModel {

    private static final String STATE_DEFAULT_RADIUS = "default_radius";
    /** Τόσα χωρούν σε μια λίστα που διαβάζεται γρήγορα. Όλα βρίσκονται στον κατάλογο. */
    private static final int NEARBY_LIMIT = 10;

    private final SavedStateHandle savedState;
    private final MutableLiveData<SearchCriteria> criteria;
    private final LiveData<List<Branch>> nearbyBranches;
    private final LiveData<Booking> lastVisit;

    public HomeViewModel(SavedStateHandle savedState) {
        this.savedState = savedState;
        criteria = savedState.getLiveData(SearchExtras.CRITERIA);
        if (criteria.getValue() == null) {
            criteria.setValue(DefaultSearch.create());
        }
        // Αν ο χρήστης ορίσει άλλο σημείο στα φίλτρα, αλλάζουν και τα κοντινά καταστήματα.
        LiveData<SearchOrigin> origin = Transformations.distinctUntilChanged(
                Transformations.map(criteria, SearchCriteria::getOrigin));
        nearbyBranches = Transformations.switchMap(origin, from -> Transformations.map(
                RepositoryProvider.getBranchRepository().getBranches(),
                branches -> findNearest(branches, from)));
        // Όταν αλλάξει ο χρήστης, η switchMap σταματά να παρακολουθεί τις κρατήσεις του προηγούμενου.
        lastVisit = Transformations.switchMap(
                RepositoryProvider.getSessionRepository().getUserId(),
                id -> id == SessionRepository.GUEST ? new MutableLiveData<>(null)
                        : Transformations.map(RepositoryProvider.getBookingRepository()
                                .getBookings(id), BookingLists::lastCompleted));
    }

    public LiveData<List<Branch>> getNearbyBranches() {
        return nearbyBranches;
    }

    public LiveData<List<Service>> getServices() {
        return RepositoryProvider.getBranchRepository().getServices();
    }

    /** Μόνο όσες κατηγορίες έχουν υπηρεσίες στον κατάλογο. */
    public LiveData<List<ServiceCategory>> getCategories() {
        return Transformations.map(getServices(), ServiceCategory::usedBy);
    }

    public LiveData<User> getUser() {
        return RepositoryProvider.getSessionRepository().getUser();
    }

    /** Η τελευταία ολοκληρωμένη επίσκεψη του χρήστη ή null. */
    public LiveData<Booking> getLastVisit() {
        return lastVisit;
    }

    public LiveData<Integer> getDefaultRadiusKm() {
        return RepositoryProvider.getSettingsRepository().getDefaultRadiusKm();
    }

    /**
     * Εφαρμόζει τη ρύθμιση του προφίλ μόνο όταν αλλάξει. Χωρίς τον έλεγχο, μετά από περιστροφή θα
     * χανόταν η ακτίνα που όρισε ο χρήστης στα φίλτρα.
     */
    public void applyDefaultRadius(int kilometers) {
        Integer applied = savedState.get(STATE_DEFAULT_RADIUS);
        if (applied == null || applied != kilometers) {
            savedState.set(STATE_DEFAULT_RADIUS, kilometers);
            criteria.setValue(criteria.getValue().withRadiusMeters(kilometers * 1000));
        }
    }

    public SearchCriteria getCriteria() {
        return criteria.getValue();
    }

    /**
     * Με ποια κριτήρια ανοίγει ένα κοντινό κατάστημα. Κρατάμε την ημέρα και την ώρα της αναζήτησης
     * μόνο αν το κατάστημα έχει κάποια από τις υπηρεσίες της. Αλλιώς δεν το αφορούν.
     */
    public SearchCriteria getCriteriaFor(Branch branch) {
        for (int serviceId : getCriteria().getServiceIds()) {
            if (branch.findService(serviceId) != null) {
                return getCriteria();
            }
        }
        return DefaultSearch.forBranch(branch);
    }

    public void setCriteria(SearchCriteria newCriteria) {
        criteria.setValue(newCriteria);
    }

    /** Γρήγορη αναζήτηση: προεπιλέγει κούρεμα και γένια, κρατώντας χρόνο και φίλτρα. */
    public void selectHaircutAndBeard() {
        criteria.setValue(criteria.getValue().withServiceIds(new LinkedHashSet<>(
                Arrays.asList(ServiceIds.MENS_HAIRCUT, ServiceIds.BEARD_CARE))));
    }

    private static List<Branch> findNearest(List<Branch> branches, SearchOrigin origin) {
        List<Branch> sorted = BranchDirectory.list(
                branches, null, BranchSort.SHORTEST_DISTANCE, origin);
        return sorted.subList(0, Math.min(sorted.size(), NEARBY_LIMIT));
    }
}
