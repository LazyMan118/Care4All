package gr.care4all.app.ui.account;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import java.util.List;

import gr.care4all.app.data.model.User;

/** Η σύνδεση και το αίτημα για νέο κωδικό. */
public class SignInViewModel extends AccountFormViewModel {

    /** Το email όπου στάλθηκαν οδηγίες ή null αν δεν υπάρχει νέο μήνυμα για την οθόνη. */
    private final MutableLiveData<String> resetEmail = new MutableLiveData<>();

    void signIn(String email, String password) {
        if (begin()) {
            accounts.signIn(email, password, this::finish);
        }
    }

    void sendPasswordReset(String email) {
        if (begin()) {
            accounts.sendPasswordReset(email, answer -> {
                // Δεν είναι σύνδεση, άρα η οθόνη δεν κλείνει.
                finishWithoutClosing(answer);
                if (answer == null) {
                    resetEmail.setValue(email);
                }
            });
        }
    }

    LiveData<String> getResetEmail() {
        return resetEmail;
    }

    void clearResetEmail() {
        resetEmail.setValue(null);
    }

    LiveData<List<User>> getDemoUsers() {
        return accounts.getDemoUsers();
    }

    void signInAsDemo(User user) {
        accounts.signInAsDemo(user);
    }
}
