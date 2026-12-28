package gr.care4all.app.ui.branch;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MediatorLiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.SavedStateHandle;
import androidx.lifecycle.Transformations;
import androidx.lifecycle.ViewModel;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import gr.care4all.app.data.model.Branch;
import gr.care4all.app.data.model.BranchReview;
import gr.care4all.app.data.model.BranchService;
import gr.care4all.app.data.model.Service;
import gr.care4all.app.data.model.SpecialDays;
import gr.care4all.app.data.repository.BranchRepository;
import gr.care4all.app.data.repository.FavoriteRepository;
import gr.care4all.app.data.repository.RepositoryProvider;
import gr.care4all.app.search.Availability;
import gr.care4all.app.search.BusyTime;
import gr.care4all.app.search.SearchCriteria;
import gr.care4all.app.search.VisitPlan;
import gr.care4all.app.search.VisitPlanner;
import gr.care4all.app.ui.common.BookingExtras;
import gr.care4all.app.ui.common.DefaultSearch;
import gr.care4all.app.ui.common.SearchExtras;

/** Ενώνει το κατάστημα του Intent με τις επιλεγμένες υπηρεσίες και την πρώτη ελεύθερη ώρα. */
public class BranchViewModel extends ViewModel {

    /** Πόσες εβδομάδες νωρίτερα ανακοινώνεται μια αργία. */
    private static final int SPECIAL_DAYS_WEEKS = 3;
    private static final int FIRST_REVIEWS = 3;
    private static final String STATE_ALL_REVIEWS = "all_reviews";

    private final VisitPlanner planner = new VisitPlanner();
    private final MutableLiveData<SearchCriteria> criteria;
    private final LiveData<Branch> branch;
    private final LiveData<List<Service>> services;
    private final LiveData<List<BusyTime>> busyTimes;
    private final MutableLiveData<Boolean> allReviews;
    private final MediatorLiveData<BranchState> state = new MediatorLiveData<>();
    private final int branchId;
    private final FavoriteRepository favorites = RepositoryProvider.getFavoriteRepository();
    private final LiveData<Boolean> favorite;

    public BranchViewModel(SavedStateHandle savedState) {
        criteria = savedState.getLiveData(SearchExtras.CRITERIA);
        if (criteria.getValue() == null) {
            criteria.setValue(DefaultSearch.create());
        }
        allReviews = savedState.getLiveData(STATE_ALL_REVIEWS, false);
        branchId = savedState.get(BookingExtras.BRANCH_ID);
        favorite = Transformations.map(favorites.getBranchIds(), ids -> ids.contains(branchId));
        BranchRepository repository = RepositoryProvider.getBranchRepository();
        branch = repository.getBranch(branchId);
        services = repository.getServices();
        busyTimes = RepositoryProvider.getBookingRepository().getBusyTimes();
        state.addSource(branch, value -> update());
        state.addSource(services, value -> update());
        state.addSource(busyTimes, value -> update());
        state.addSource(criteria, value -> update());
        state.addSource(allReviews, value -> update());
    }

    LiveData<BranchState> getState() {
        return state;
    }

    /** true αν το κατάστημα δεν εμφανίζεται πια στην εφαρμογή, π.χ. επειδή έκλεισε. */
    LiveData<Boolean> isMissing() {
        return Transformations.map(branch, shownBranch -> shownBranch == null);
    }

    LiveData<Boolean> isFavorite() {
        return favorite;
    }

    /** Επιστρέφει false για τον επισκέπτη, που δεν αποθηκεύει αγαπημένα. */
    boolean toggleFavorite() {
        return favorites.setFavorite(branchId, !Boolean.TRUE.equals(favorite.getValue()));
    }

    /** Ο πελάτης άλλαξε ημέρα στην οθόνη των ωρών. */
    void setDate(LocalDate date) {
        criteria.setValue(criteria.getValue().withDate(date));
    }

    /** Προσθέτει την υπηρεσία αν λείπει, αλλιώς την αφαιρεί. */
    void toggleService(int serviceId) {
        Set<Integer> selectedIds = new LinkedHashSet<>(criteria.getValue().getServiceIds());
        if (!selectedIds.remove(serviceId)) {
            selectedIds.add(serviceId);
        }
        criteria.setValue(criteria.getValue().withServiceIds(selectedIds));
    }

    void showAllReviews() {
        allReviews.setValue(true);
    }

    private void update() {
        Branch shownBranch = branch.getValue();
        if (shownBranch == null || services.getValue() == null || busyTimes.getValue() == null) {
            return;
        }

        List<BranchServiceRow> rows = new ArrayList<>();
        Set<Integer> selectedIds = new LinkedHashSet<>();
        for (Service service : services.getValue()) {
            BranchService offer = shownBranch.findService(service.getId());
            if (offer != null) {
                boolean selected = criteria.getValue().getServiceIds().contains(service.getId());
                rows.add(new BranchServiceRow(service, offer, selected));
                if (selected) {
                    selectedIds.add(service.getId());
                }
            }
        }

        SearchCriteria offered = criteria.getValue().withServiceIds(selectedIds);
        LocalDateTime now = LocalDateTime.now(RepositoryProvider.getClock());
        VisitPlan firstPlan = planner.findFirstPlan(
                shownBranch, offered, new Availability(now, busyTimes.getValue()));
        LocalDate today = now.toLocalDate();
        List<SpecialDays> specialDays = shownBranch.getOpeningHours()
                .findSpecialDays(today, today.plusWeeks(SPECIAL_DAYS_WEEKS));
        state.setValue(new BranchState(shownBranch, offered, rows, firstPlan, specialDays,
                visibleReviews(shownBranch)));
    }

    private List<BranchReview> visibleReviews(Branch shownBranch) {
        List<BranchReview> latest = shownBranch.getRating().getLatest();
        return allReviews.getValue() ? latest
                : latest.subList(0, Math.min(latest.size(), FIRST_REVIEWS));
    }
}
