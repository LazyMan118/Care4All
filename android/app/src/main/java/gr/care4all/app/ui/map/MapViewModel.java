package gr.care4all.app.ui.map;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MediatorLiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.SavedStateHandle;

import java.util.ArrayList;
import java.util.List;

import gr.care4all.app.data.location.LocationFinder;
import gr.care4all.app.data.location.LocationProblem;
import gr.care4all.app.data.model.Branch;
import gr.care4all.app.data.model.GeoPoint;
import gr.care4all.app.data.model.ServiceCategory;
import gr.care4all.app.data.repository.RepositoryProvider;
import gr.care4all.app.search.BranchDirectory;
import gr.care4all.app.search.BranchSort;
import gr.care4all.app.search.SearchCriteria;
import gr.care4all.app.search.SearchOrigin;
import gr.care4all.app.search.SearchResult;
import gr.care4all.app.ui.common.SearchExtras;
import gr.care4all.app.ui.results.SearchResultsViewModel;

/**
 * Η λίστα (C06) και ο χάρτης (C07) δείχνουν την ίδια αναζήτηση. Γι' αυτό η κλάση κληρονομεί την
 * αναζήτηση από το SearchResultsViewModel και προσθέτει μόνο όσα χρειάζεται ο χάρτης.
 */
public class MapViewModel extends SearchResultsViewModel {

    private static final String STATE_SELECTED = "selected_branch";

    private final LocationFinder locationFinder = RepositoryProvider.getLocationFinder();
    private final MutableLiveData<Integer> selectedBranchId;
    /** Φίλτρο για τον χάρτη όλων των καταστημάτων. Όσο είναι null φαίνονται όλες οι κατηγορίες. */
    private final MutableLiveData<ServiceCategory> category;
    private final MediatorLiveData<MapUiState> state = new MediatorLiveData<>();
    private final MutableLiveData<Boolean> locating = new MutableLiveData<>(false);
    private final MutableLiveData<LocationProblem> locationProblem = new MutableLiveData<>();

    public MapViewModel(SavedStateHandle savedState) {
        super(savedState);
        selectedBranchId = savedState.getLiveData(STATE_SELECTED);
        category = savedState.getLiveData(SearchExtras.CATEGORY);
        // Το outcome αλλάζει με κάθε νέα αναζήτηση, άρα και όταν αλλάξει το σημείο αναφοράς.
        state.addSource(getOutcome(), outcome -> updateState());
        state.addSource(selectedBranchId, id -> updateState());
        state.addSource(category, value -> updateState());
    }

    public LiveData<MapUiState> getState() {
        return state;
    }

    /** Χωρίς υπηρεσίες δεν υπάρχει αναζήτηση: ο χάρτης δείχνει όλα τα καταστήματα. */
    boolean showsAllBranches() {
        return getCriteria().getValue().getServiceIds().isEmpty();
    }

    ServiceCategory getCategory() {
        return category.getValue();
    }

    void setCategory(ServiceCategory newCategory) {
        category.setValue(newCategory);
    }

    public LiveData<Boolean> isLocating() {
        return locating;
    }

    public LiveData<LocationProblem> getLocationProblem() {
        return locationProblem;
    }

    /** Το μήνυμα εμφανίστηκε. Χωρίς αυτό θα ξαναέβγαινε μετά από κάθε περιστροφή. */
    public void clearLocationProblem() {
        locationProblem.setValue(null);
    }

    public void reportLocationProblem(LocationProblem problem) {
        locationProblem.setValue(problem);
    }

    public void selectBranch(int branchId) {
        selectedBranchId.setValue(branchId);
    }

    /** Καλείται αφού ο χρήστης έχει δώσει άδεια. */
    public void findCurrentLocation() {
        locating.setValue(true);
        locationFinder.findOnce(new LocationFinder.Listener() {
            @Override
            public void onLocationFound(GeoPoint location) {
                locating.setValue(false);
                setOrigin(SearchOrigin.currentLocation(location));
            }

            @Override
            public void onLocationProblem(LocationProblem problem) {
                // Το προηγούμενο σημείο μένει όπως ήταν.
                locating.setValue(false);
                locationProblem.setValue(problem);
            }
        });
    }

    private void updateState() {
        if (getOutcome().getValue() == null) {
            return;
        }
        SearchCriteria criteria = getCriteria().getValue();
        List<MapPoint> points = showsAllBranches()
                ? allBranches(criteria.getOrigin()) : searchResults();
        state.setValue(new MapUiState(criteria, points, findSelected(points),
                BranchDirectory.categoriesOf(getBranches().getValue()), category.getValue()));
    }

    private List<MapPoint> searchResults() {
        List<MapPoint> points = new ArrayList<>();
        for (SearchResult result : getOutcome().getValue().getResults()) {
            points.add(new MapPoint(result.getBranch(), result.getDistanceMeters(), result));
        }
        return points;
    }

    /** Τα ίδια που δείχνει και η λίστα του καταλόγου, με το πιο κοντινό πρώτο. */
    private List<MapPoint> allBranches(SearchOrigin origin) {
        List<MapPoint> points = new ArrayList<>();
        for (Branch branch : BranchDirectory.list(getBranches().getValue(), category.getValue(),
                BranchSort.SHORTEST_DISTANCE, origin)) {
            points.add(new MapPoint(
                    branch, origin.distanceInMetersTo(branch.getLocation()), null));
        }
        return points;
    }

    /** Η επιλογή του χρήστη, αν υπάρχει ακόμη στον χάρτη. Αλλιώς το πρώτο κατάστημα. */
    private MapPoint findSelected(List<MapPoint> points) {
        Integer id = selectedBranchId.getValue();
        for (MapPoint point : points) {
            if (id != null && point.branch.getId() == id) {
                return point;
            }
        }
        return points.isEmpty() ? null : points.get(0);
    }

    @Override
    protected void onCleared() {
        locationFinder.cancel();
    }
}
