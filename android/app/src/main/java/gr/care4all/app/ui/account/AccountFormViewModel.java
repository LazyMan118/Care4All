package gr.care4all.app.ui.account;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import gr.care4all.app.account.AccountError;
import gr.care4all.app.data.repository.AccountRepository;
import gr.care4all.app.data.repository.RepositoryProvider;

/**
 * Η κοινή πορεία κάθε φόρμας λογαριασμού: ένα αίτημα τη φορά και μετά επιτυχία ή σφάλμα.
 *
 * Επειδή η κατάσταση ζει στο ViewModel, μια περιστροφή της οθόνης δεν χάνει την απάντηση και δεν
 * στέλνει δεύτερο αίτημα. Οι κωδικοί δεν αποθηκεύονται εδώ: περνούν μόνο ως παράμετροι.
 */
abstract class AccountFormViewModel extends ViewModel {

    protected final AccountRepository accounts = RepositoryProvider.getAccountRepository();
    private final MutableLiveData<Boolean> submitting = new MutableLiveData<>(false);
    private final MutableLiveData<Boolean> completed = new MutableLiveData<>(false);
    private final MutableLiveData<AccountError> error = new MutableLiveData<>();

    /** true από το πάτημα του κουμπιού μέχρι την απάντηση. */
    LiveData<Boolean> isSubmitting() {
        return submitting;
    }

    /** true μόλις πετύχει το αίτημα. Τότε η οθόνη κλείνει. */
    LiveData<Boolean> isCompleted() {
        return completed;
    }

    /** Το σφάλμα της τελευταίας προσπάθειας ή null. */
    LiveData<AccountError> getError() {
        return error;
    }

    /** Επιστρέφει false αν υπάρχει ήδη αίτημα, οπότε το διπλό πάτημα δεν κάνει τίποτα. */
    protected boolean begin() {
        if (submitting.getValue() || completed.getValue()) {
            return false;
        }
        error.setValue(null);
        submitting.setValue(true);
        return true;
    }

    /** @param answer null αν το αίτημα πέτυχε */
    protected void finish(AccountError answer) {
        finishWithoutClosing(answer);
        completed.setValue(answer == null);
    }

    /** Για ενδιάμεσα αιτήματα, μετά από τα οποία η φόρμα μένει ανοιχτή. */
    protected void finishWithoutClosing(AccountError answer) {
        submitting.setValue(false);
        error.setValue(answer);
    }
}
