package gr.care4all.app.ui.filters;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.SavedStateHandle;
import androidx.lifecycle.Transformations;
import androidx.lifecycle.ViewModel;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Set;

import gr.care4all.app.data.model.Service;
import gr.care4all.app.data.repository.BranchRepository;
import gr.care4all.app.data.repository.RepositoryProvider;
import gr.care4all.app.search.PriceRange;
import gr.care4all.app.search.SearchCriteria;
import gr.care4all.app.search.SearchCriteriaValidator;
import gr.care4all.app.search.SearchError;
import gr.care4all.app.search.SearchOrigin;
import gr.care4all.app.ui.common.DefaultSearch;
import gr.care4all.app.ui.common.SearchExtras;

/** Κρατά τα κριτήρια της οθόνης C05. Κάθε αλλαγή φτιάχνει νέο SearchCriteria. */
public class SearchFiltersViewModel extends ViewModel {

    static final int VISIBLE_DAYS = 6;

    private static final String STATE_FIRST_DAY = "first_day";
    private static final String STATE_COST_CHOSEN = "cost_chosen";
    /** Έως εδώ φτάνει ο slider του κόστους στα σχέδια. */
    private static final int USUAL_LARGEST_COST_EUROS = 50;

    private final SavedStateHandle savedState;

    private final MutableLiveData<SearchCriteria> criteria;
    /** Η πρώτη από τις ημέρες που φαίνονται. */
    private final MutableLiveData<LocalDate> firstVisibleDay;
    private final LiveData<List<Service>> services;
    private final LiveData<PriceRange> prices;

    public SearchFiltersViewModel(SavedStateHandle savedState) {
        this.savedState = savedState;
        criteria = savedState.getLiveData(SearchExtras.CRITERIA);
        firstVisibleDay = savedState.getLiveData(STATE_FIRST_DAY);
        if (criteria.getValue() == null) {
            criteria.setValue(DefaultSearch.create());
        }
        if (firstVisibleDay.getValue() == null) {
            showDaysAround(criteria.getValue().getDate());
        }
        BranchRepository repository = RepositoryProvider.getBranchRepository();
        services = repository.getServices();
        LiveData<Set<Integer>> serviceIds = Transformations.distinctUntilChanged(
                Transformations.map(criteria, SearchCriteria::getServiceIds));
        prices = Transformations.switchMap(serviceIds, ids -> Transformations.map(
                repository.getBranches(), branches -> PriceRange.find(branches, ids)));
    }

    public LiveData<SearchCriteria> getCriteria() {
        return criteria;
    }

    public LiveData<LocalDate> getFirstVisibleDay() {
        return firstVisibleDay;
    }

    public LiveData<List<Service>> getServices() {
        return services;
    }

    public void setCriteria(SearchCriteria newCriteria) {
        criteria.setValue(newCriteria);
    }

    public void setDate(LocalDate date) {
        criteria.setValue(criteria.getValue().withDate(date));
    }

    /** Για ημερομηνία από το ημερολόγιο: μετακινεί και τη γραμμή των ημερών ώστε να φαίνεται. */
    public void setDateFromCalendar(LocalDate date) {
        setDate(date);
        showDaysAround(date);
    }

    public void setStartTime(LocalTime time) {
        criteria.setValue(criteria.getValue().withStartTime(time));
    }

    public void setEndTime(LocalTime time) {
        criteria.setValue(criteria.getValue().withEndTime(time));
    }

    public void setRadiusKilometers(int kilometers) {
        criteria.setValue(criteria.getValue().withRadiusMeters(kilometers * 1000));
    }

    public void setOrigin(SearchOrigin origin) {
        criteria.setValue(criteria.getValue().withOrigin(origin));
    }

    public void setMaxCostEuros(int euros) {
        savedState.set(STATE_COST_CHOSEN, true);
        criteria.setValue(criteria.getValue().withMaxCostCents(euros * 100));
    }

    /** Οι τιμές των υπηρεσιών σε όλη την πόλη ή null αν κανένα κατάστημα δεν τις έχει όλες. */
    public LiveData<PriceRange> getPrices() {
        return prices;
    }

    /**
     * Τα 25 € της αρχής δεν φτάνουν για όλες τις υπηρεσίες. Αν το όριο αποκλείει ακόμη και το
     * φθηνότερο κατάστημα, ανεβαίνει ώστε να χωρούν όλα. Όποιο όριο ορίσει εδώ ο χρήστης μένει.
     */
    public void raiseLimitIfTooLow(PriceRange range) {
        boolean chosenByUser = Boolean.TRUE.equals(savedState.get(STATE_COST_CHOSEN));
        if (range != null && !chosenByUser
                && range.getLowestCents() > criteria.getValue().getMaxCostCents()) {
            criteria.setValue(criteria.getValue().withMaxCostCents(
                    roundUp(range.getHighestCents(), 100)));
        }
    }

    /** Η μεγαλύτερη τιμή του slider, σε ευρώ. Μεγαλώνει όταν οι υπηρεσίες είναι ακριβότερες. */
    public int getLargestCostEuros() {
        int largest = Math.max(
                USUAL_LARGEST_COST_EUROS * 100, criteria.getValue().getMaxCostCents());
        if (prices.getValue() != null) {
            largest = Math.max(largest, prices.getValue().getHighestCents());
        }
        return roundUp(largest, 1000) / 100;
    }

    private static int roundUp(int cents, int step) {
        return (cents + step - 1) / step * step;
    }

    public void showNextDays() {
        firstVisibleDay.setValue(firstVisibleDay.getValue().plusDays(VISIBLE_DAYS));
    }

    public void showPreviousDays() {
        if (canShowPreviousDays()) {
            firstVisibleDay.setValue(firstVisibleDay.getValue().minusDays(VISIBLE_DAYS));
        }
    }

    public boolean canShowPreviousDays() {
        return firstVisibleDay.getValue().isAfter(getToday());
    }

    public LocalDate getToday() {
        return LocalDate.now(RepositoryProvider.getClock());
    }

    /** Επιστρέφει το πρώτο λάθος των κριτηρίων ή null αν η αναζήτηση μπορεί να ξεκινήσει. */
    public SearchError findError() {
        return SearchCriteriaValidator.findError(criteria.getValue(),
                LocalDateTime.now(RepositoryProvider.getClock()));
    }

    /** Οι ημέρες χωρίζονται σε εξάδες με αρχή τη σημερινή. Βρίσκει την εξάδα της ημερομηνίας. */
    private void showDaysAround(LocalDate date) {
        LocalDate today = getToday();
        long daysFromToday = Math.max(0, ChronoUnit.DAYS.between(today, date));
        long page = daysFromToday / VISIBLE_DAYS;
        firstVisibleDay.setValue(today.plusDays(page * VISIBLE_DAYS));
    }
}
