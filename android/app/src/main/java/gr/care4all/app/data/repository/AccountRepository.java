package gr.care4all.app.data.repository;

import androidx.lifecycle.LiveData;

import java.util.List;
import java.util.function.Consumer;

import gr.care4all.app.account.AccountError;
import gr.care4all.app.account.ProfileForm;
import gr.care4all.app.account.SignUpForm;
import gr.care4all.app.data.model.User;

/**
 * Οι ενέργειες του λογαριασμού. Το ποιος είναι συνδεδεμένος το δίνει το {@link SessionRepository}.
 *
 * Κάθε onResult καλείται στο κύριο νήμα και παίρνει null αν η ενέργεια πέτυχε, αλλιώς το σφάλμα.
 */
public interface AccountRepository {

    void signIn(String email, String password, Consumer<AccountError> onResult);

    /** Δημιουργεί πάντα λογαριασμό πελάτη και τον συνδέει. */
    void signUp(SignUpForm form, Consumer<AccountError> onResult);

    /** Στέλνει οδηγίες για νέο κωδικό, χωρίς να αποκαλύπτει αν το email έχει λογαριασμό. */
    void sendPasswordReset(String email, Consumer<AccountError> onResult);

    void changePassword(String currentPassword, String newPassword,
                        Consumer<AccountError> onResult);

    void updateProfile(ProfileForm form, Consumer<AccountError> onResult);

    /** Μετά την αποσύνδεση δεν μένει στην οθόνη ή στις ειδοποιήσεις τίποτα του χρήστη. */
    void signOut();

    /** Οι έτοιμοι χρήστες της έκδοσης demo. Στην έκδοση online η λίστα είναι κενή. */
    LiveData<List<User>> getDemoUsers();

    /** Μόνο για την έκδοση demo: επιλογή χρήστη χωρίς κωδικό. */
    void signInAsDemo(User user);
}
