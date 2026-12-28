package gr.care4all.app.ui.time;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MediatorLiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.SavedStateHandle;
import androidx.lifecycle.Transformations;
import androidx.lifecycle.ViewModel;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

import gr.care4all.app.booking.Actor;
import gr.care4all.app.booking.BookingError;
import gr.care4all.app.booking.BookingResult;
import gr.care4all.app.data.local.Booking;
import gr.care4all.app.data.model.Branch;
import gr.care4all.app.data.model.BranchService;
import gr.care4all.app.data.model.Employee;
import gr.care4all.app.data.model.Service;
import gr.care4all.app.data.repository.BookingRepository;
import gr.care4all.app.data.repository.BranchRepository;
import gr.care4all.app.data.repository.RepositoryProvider;
import gr.care4all.app.search.Availability;
import gr.care4all.app.search.BusyTime;
import gr.care4all.app.search.SearchCriteria;
import gr.care4all.app.search.VisitPlan;
import gr.care4all.app.search.VisitPlanner;
import gr.care4all.app.ui.common.BookingExtras;
import gr.care4all.app.ui.common.SearchExtras;

/**
 * Υπολογίζει τις ελεύθερες ώρες ενός καταστήματος και θυμάται τις επιλογές του πελάτη.
 *
 * Αν το Intent έχει κωδικό κράτησης, η οθόνη αλλάζει την ώρα της. Αλλιώς ετοιμάζει νέα κράτηση.
 */
public class TimeSelectionViewModel extends ViewModel {

    private static final String STATE_EMPLOYEE_ID = "employee_id";
    private static final String STATE_WANTED_START = "wanted_start";
    private static final String STATE_WHOLE_DAY = "whole_day";

    private final VisitPlanner planner = new VisitPlanner();
    private final BookingRepository bookings = RepositoryProvider.getBookingRepository();
    /** Η κράτηση που αλλάζει ώρα ή null αν πρόκειται για νέα κράτηση. */
    private final Integer changedBookingId;

    private final MutableLiveData<SearchCriteria> criteria;
    private final MutableLiveData<Integer> employeeId;
    private final MutableLiveData<LocalTime> wantedStart;
    private final MutableLiveData<Boolean> wholeDay;
    private final LiveData<Branch> branch;
    private final LiveData<List<Service>> services;
    private final LiveData<List<BusyTime>> busyTimes;
    private final LiveData<Booking> changedBooking;
    private final MediatorLiveData<TimeSelectionState> state = new MediatorLiveData<>();

    private final MutableLiveData<BookingResult> changeResult = new MutableLiveData<>();
    private final MutableLiveData<Boolean> submitting = new MutableLiveData<>(false);
    /** Η αλλαγή που ζητήθηκε αλλά ο server δεν απάντησε, οπότε δεν ξέρουμε αν έγινε. */
    private VisitPlan unconfirmedPlan;

    public TimeSelectionViewModel(SavedStateHandle savedState) {
        changedBookingId = savedState.get(BookingExtras.BOOKING_ID);
        criteria = savedState.getLiveData(SearchExtras.CRITERIA);
        employeeId = savedState.getLiveData(STATE_EMPLOYEE_ID);
        wantedStart = savedState.getLiveData(STATE_WANTED_START);
        // Χωρίς διάστημα αναζήτησης ξεκινάμε με όλη την ημέρα.
        wholeDay = savedState.getLiveData(STATE_WHOLE_DAY, !hasSearchedRange());

        BranchRepository branches = RepositoryProvider.getBranchRepository();
        branch = branches.getBranch(savedState.get(BookingExtras.BRANCH_ID));
        services = branches.getServices();
        busyTimes = bookings.getBusyTimes();
        changedBooking = isTimeChange()
                ? bookings.getBooking(changedBookingId) : new MutableLiveData<>();

        state.addSource(branch, value -> update());
        state.addSource(services, value -> update());
        state.addSource(busyTimes, value -> update());
        state.addSource(changedBooking, value -> update());
        state.addSource(criteria, value -> update());
        state.addSource(employeeId, value -> update());
        state.addSource(wantedStart, value -> update());
        state.addSource(wholeDay, value -> update());
    }

    boolean isTimeChange() {
        return changedBookingId != null;
    }

    /**
     * true αν ο πελάτης είχε ζητήσει συγκεκριμένες ώρες στα φίλτρα. Στην αλλαγή ώρας, και όταν
     * ξεκίνησε από το κατάστημα και όχι από αναζήτηση, δεν έχει ζητήσει καμία.
     */
    boolean hasSearchedRange() {
        return !isTimeChange() && !criteria.getValue().isWholeDay();
    }

    LiveData<TimeSelectionState> getState() {
        return state;
    }

    /** true αν το κατάστημα δεν δέχεται πια κρατήσεις μέσα από την εφαρμογή. */
    LiveData<Boolean> isBranchMissing() {
        return Transformations.map(branch, shownBranch -> shownBranch == null);
    }

    LiveData<Booking> getChangedBooking() {
        return changedBooking;
    }

    /** Η απάντηση στην αλλαγή ώρας ή null όσο δεν υπάρχει νέα. */
    LiveData<BookingResult> getChangeResult() {
        return changeResult;
    }

    void clearChangeResult() {
        changeResult.setValue(null);
    }

    /** true από την επιβεβαίωση της αλλαγής μέχρι την απάντηση. */
    LiveData<Boolean> isSubmitting() {
        return submitting;
    }

    LocalDate getToday() {
        return LocalDate.now(RepositoryProvider.getClock());
    }

    void setDate(LocalDate date) {
        criteria.setValue(criteria.getValue().withDate(date));
    }

    void setEmployee(Integer newEmployeeId) {
        employeeId.setValue(newEmployeeId);
    }

    void setWholeDay(boolean newWholeDay) {
        wholeDay.setValue(newWholeDay);
    }

    void selectTime(LocalTime start) {
        wantedStart.setValue(start);
    }

    /** Ζητά την αλλαγή. Η παλιά ώρα μένει δεσμευμένη μέχρι να απαντήσει το repository. */
    void confirmChange() {
        VisitPlan newPlan = state.getValue().selectedPlan;
        if (submitting.getValue() || newPlan == null) {
            return;
        }
        submitting.setValue(true);
        bookings.changeTime(changedBookingId, newPlan, Actor.CUSTOMER, result -> {
            submitting.setValue(false);
            unconfirmedPlan = result.getError() == BookingError.NO_CONNECTION ? newPlan : null;
            changeResult.setValue(result);
        });
    }

    private void update() {
        Branch shownBranch = branch.getValue();
        Booking booking = changedBooking.getValue();
        if (shownBranch == null || services.getValue() == null || busyTimes.getValue() == null
                || (isTimeChange() && booking == null)) {
            return;
        }
        if (unconfirmedPlan != null
                && unconfirmedPlan.getBusyTimes().equals(booking.toRecord().getBusyTimes())) {
            // Η απάντηση είχε χαθεί, αλλά ο συγχρονισμός έφερε την κράτηση με τη νέα ώρα.
            unconfirmedPlan = null;
            changeResult.setValue(BookingResult.success(booking.toRecord()));
            return;
        }

        List<VisitPlan> plans = findPlans(shownBranch, booking);
        if (wantedStart.getValue() == null && !plans.isEmpty()) {
            // Πρώτο άνοιγμα: προτείνουμε τη νωρίτερη ώρα. Η setValue ξανακαλεί αυτή τη μέθοδο.
            wantedStart.setValue(plans.get(0).getStart());
            return;
        }

        VisitPlan selectedPlan = null;
        List<TimeOption> times = new ArrayList<>();
        for (VisitPlan plan : plans) {
            boolean selected = plan.getStart().equals(wantedStart.getValue());
            times.add(new TimeOption(plan, selected));
            if (selected) {
                selectedPlan = plan;
            }
        }

        int totalPriceCents = 0;
        int durationMinutes = 0;
        for (BranchService service
                : shownBranch.findAllServices(criteria.getValue().getServiceIds())) {
            totalPriceCents += service.getPriceCents();
            durationMinutes += service.getDurationMinutes();
        }
        if (booking != null) {
            totalPriceCents = booking.record.finalTotalCents;
        }
        state.setValue(new TimeSelectionState(shownBranch, services.getValue(),
                criteria.getValue(), wholeDay.getValue(), createEmployeeOptions(shownBranch), times,
                wantedStart.getValue(), selectedPlan, totalPriceCents, durationMinutes));
    }

    private List<VisitPlan> findPlans(Branch shownBranch, Booking booking) {
        Availability availability = new Availability(
                LocalDateTime.now(RepositoryProvider.getClock()), busyTimes.getValue());
        SearchCriteria range = wholeDay.getValue()
                ? criteria.getValue().withWholeDay() : criteria.getValue();
        if (booking == null) {
            return planner.findPlans(shownBranch, range, employeeId.getValue(), availability);
        }
        // Η δική του παλιά ώρα δεν τον εμποδίζει, αλλά δεν έχει νόημα και να την ξαναδιαλέξει.
        List<VisitPlan> plans = planner.findPlans(shownBranch, range, employeeId.getValue(),
                availability.without(booking.toRecord().getBusyTimes()));
        plans.removeIf(plan -> plan.getDate().atTime(plan.getStart()).equals(booking.getStart()));
        return plans;
    }

    /** «Χωρίς προτίμηση» και μετά όσοι μπορούν να κάνουν όλες τις επιλεγμένες υπηρεσίες. */
    private List<EmployeeOption> createEmployeeOptions(Branch shownBranch) {
        Integer selectedId = employeeId.getValue();
        List<EmployeeOption> options = new ArrayList<>();
        options.add(new EmployeeOption(null, null, selectedId == null));
        for (Employee employee : shownBranch.getEmployees()) {
            if (employee.canPerformAll(criteria.getValue().getServiceIds())) {
                options.add(new EmployeeOption(employee.getId(), employee.getName(),
                        selectedId != null && selectedId == employee.getId()));
            }
        }
        return options;
    }
}
