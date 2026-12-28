package gr.care4all.app.ui.area;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.SavedStateHandle;
import androidx.lifecycle.Transformations;
import androidx.lifecycle.ViewModel;

import gr.care4all.app.data.location.LocationFinder;
import gr.care4all.app.data.location.LocationProblem;
import gr.care4all.app.data.model.GeoPoint;
import gr.care4all.app.data.model.Place;
import gr.care4all.app.data.repository.PlaceRepository;
import gr.care4all.app.data.repository.PlaceSearch;
import gr.care4all.app.data.repository.RepositoryProvider;
import gr.care4all.app.search.SearchOrigin;
import gr.care4all.app.search.SearchOrigin.Source;
import gr.care4all.app.ui.common.SearchExtras;

/** Κρατά ό,τι έχει επιλεγεί στην οθόνη της περιοχής, και κατά την περιστροφή. */
public class AreaViewModel extends ViewModel {

    private static final String STATE_CHOICE = "choice";

    private final LocationFinder locationFinder = RepositoryProvider.getLocationFinder();
    /** Ποια από τις τρεις επιλογές είναι σημειωμένη. */
    private final MutableLiveData<Source> choice;
    /** Το σημείο που θα χρησιμοποιηθεί. Μένει null μέχρι να ολοκληρωθεί η επιλογή. */
    private final MutableLiveData<SearchOrigin> origin;
    private final MutableLiveData<Boolean> locating = new MutableLiveData<>(false);
    private final MutableLiveData<LocationProblem> locationProblem = new MutableLiveData<>();
    private final MutableLiveData<String> submittedText = new MutableLiveData<>();
    private final LiveData<PlaceSearch> placeSearch;

    public AreaViewModel(SavedStateHandle savedState) {
        choice = savedState.getLiveData(STATE_CHOICE);
        origin = savedState.getLiveData(SearchExtras.ORIGIN);
        if (choice.getValue() == null) {
            if (origin.getValue() == null) {
                origin.setValue(SearchOrigin.DEFAULT);
            }
            choice.setValue(origin.getValue().getSource());
        }
        // Κάθε νέα υποβολή αντικαθιστά την προηγούμενη. Όσο γράφει ο χρήστης δεν στέλνεται τίποτα.
        PlaceRepository places = RepositoryProvider.getPlaceRepository();
        placeSearch = Transformations.switchMap(submittedText, places::search);
    }

    public LiveData<Source> getChoice() {
        return choice;
    }

    public LiveData<SearchOrigin> getOrigin() {
        return origin;
    }

    public LiveData<Boolean> isLocating() {
        return locating;
    }

    /** Γιατί δεν βρέθηκε η θέση ή null αν δεν υπάρχει πρόβλημα. */
    public LiveData<LocationProblem> getLocationProblem() {
        return locationProblem;
    }

    public LiveData<PlaceSearch> getPlaceSearch() {
        return placeSearch;
    }

    public void chooseDefault() {
        startOver(Source.DEFAULT, SearchOrigin.DEFAULT);
    }

    /** Καλείται αφού ο χρήστης έχει δώσει άδεια. */
    public void chooseCurrentLocation() {
        startOver(Source.CURRENT_LOCATION, null);
        locating.setValue(true);
        locationFinder.findOnce(new LocationFinder.Listener() {
            @Override
            public void onLocationFound(GeoPoint location) {
                locating.setValue(false);
                origin.setValue(SearchOrigin.currentLocation(location));
            }

            @Override
            public void onLocationProblem(LocationProblem problem) {
                useDefaultBecauseOf(problem);
            }
        });
    }

    /** Χωρίς θέση δεν μένει κενή επιλογή: η αναζήτηση γυρίζει στην Πλατεία Γεωργίου. */
    public void useDefaultBecauseOf(LocationProblem problem) {
        chooseDefault();
        locationProblem.setValue(problem);
    }

    public void chooseAddress() {
        if (choice.getValue() != Source.ADDRESS) {
            startOver(Source.ADDRESS, null);
        }
    }

    public void searchPlaces(String text) {
        submittedText.setValue(text);
    }

    public void choosePlace(Place place) {
        origin.setValue(SearchOrigin.address(place.getName(), place.getLocation()));
    }

    private void startOver(Source newChoice, SearchOrigin newOrigin) {
        locationFinder.cancel();
        locating.setValue(false);
        locationProblem.setValue(null);
        choice.setValue(newChoice);
        origin.setValue(newOrigin);
    }

    /** Η οθόνη έκλεισε οριστικά, άρα η θέση δεν χρειάζεται πια. */
    @Override
    protected void onCleared() {
        locationFinder.cancel();
    }
}
