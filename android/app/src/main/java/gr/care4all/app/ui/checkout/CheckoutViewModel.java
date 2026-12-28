package gr.care4all.app.ui.checkout;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.SavedStateHandle;
import androidx.lifecycle.ViewModel;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import gr.care4all.app.booking.BookingRequest;
import gr.care4all.app.booking.BookingResult;
import gr.care4all.app.booking.BookingRules;
import gr.care4all.app.data.model.Branch;
import gr.care4all.app.data.model.Service;
import gr.care4all.app.data.model.User;
import gr.care4all.app.data.repository.BranchRepository;
import gr.care4all.app.data.repository.RepositoryProvider;
import gr.care4all.app.data.repository.SessionRepository;
import gr.care4all.app.search.VisitPlan;
import gr.care4all.app.ui.common.BookingExtras;

/** Κρατά το πρόγραμμα της C10, τον τρόπο πληρωμής και την πορεία της υποβολής. */
public class CheckoutViewModel extends ViewModel {

    private static final String STATE_PAY_IN_FULL = "pay_in_full";
    private static final String STATE_REQUEST_ID = "request_id";

    private final SessionRepository session = RepositoryProvider.getSessionRepository();
    private final VisitPlan plan;
    private final String requestId;
    private final MutableLiveData<Boolean> payInFull;
    private final LiveData<Branch> branch;
    private final LiveData<List<Service>> services;
    private final MutableLiveData<Boolean> submitting = new MutableLiveData<>(false);
    private final MutableLiveData<BookingResult> result = new MutableLiveData<>();
    private final MutableLiveData<Boolean> stillFree = new MutableLiveData<>();

    public CheckoutViewModel(SavedStateHandle savedState) {
        plan = savedState.get(BookingExtras.PLAN);
        payInFull = savedState.getLiveData(STATE_PAY_IN_FULL, false);

        // Ένα αναγνωριστικό για όσο ζει αυτή η σύνοψη. Όσες φορές κι αν σταλεί το ίδιο αίτημα, το
        // repository επιστρέφει την ίδια κράτηση.
        if (savedState.get(STATE_REQUEST_ID) == null) {
            savedState.set(STATE_REQUEST_ID, UUID.randomUUID().toString());
        }
        requestId = savedState.get(STATE_REQUEST_ID);

        BranchRepository repository = RepositoryProvider.getBranchRepository();
        branch = repository.getBranch(plan.getBranchId());
        services = repository.getServices();
    }

    VisitPlan getPlan() {
        return plan;
    }

    LiveData<Branch> getBranch() {
        return branch;
    }

    LiveData<List<Service>> getServices() {
        return services;
    }

    /** Ο συνδεδεμένος πελάτης ή null για τον επισκέπτη. */
    LiveData<User> getUser() {
        return session.getUser();
    }

    boolean isGuest() {
        return !session.isSignedIn();
    }

    LiveData<Boolean> isPayInFull() {
        return payInFull;
    }

    /** true από το πάτημα του κουμπιού μέχρι την απάντηση, και για πάντα μετά την επιτυχία. */
    LiveData<Boolean> isSubmitting() {
        return submitting;
    }

    /** Η απάντηση στην τελευταία υποβολή ή null όσο δεν υπάρχει νέα. */
    LiveData<BookingResult> getResult() {
        return result;
    }

    void clearResult() {
        result.setValue(null);
    }

    LocalDateTime getNow() {
        return LocalDateTime.now(RepositoryProvider.getClock());
    }

    /**
     * Νέος έλεγχος μετά τη σύνδεση, γιατί στο μεταξύ μπορεί να έκλεισε κάποιος άλλος την ώρα. Δεν
     * κάνει κράτηση: αυτή χρειάζεται πάντα ξεχωριστό πάτημα.
     */
    void checkAgain() {
        RepositoryProvider.getBookingRepository().check(plan, error -> {
            if (error == null) {
                stillFree.setValue(true);
            } else {
                result.setValue(BookingResult.failure(error));
            }
        });
    }

    /** true μία φορά, όταν ο νέος έλεγχος βρει την ώρα ακόμη ελεύθερη. */
    LiveData<Boolean> isStillFree() {
        return stillFree;
    }

    void clearStillFree() {
        stillFree.setValue(null);
    }

    void setPayInFull(boolean newPayInFull) {
        payInFull.setValue(newPayInFull);
    }

    int getDepositCents(Branch shownBranch) {
        return BookingRules.depositCents(
                shownBranch.getPaymentPolicy(), plan.getTotalPriceCents());
    }

    /** @param terms οι όροι ακριβώς όπως τους έδειξε η οθόνη */
    void submit(String terms) {
        User customer = getUser().getValue();
        if (submitting.getValue() || customer == null) {
            return;
        }
        submitting.setValue(true);
        BookingRequest request = new BookingRequest(
                requestId, customer, plan, payInFull.getValue(), terms);
        RepositoryProvider.getBookingRepository().confirm(request, answer -> {
            submitting.setValue(answer.isSuccess());
            result.setValue(answer);
        });
    }
}
