package gr.care4all.app.data.repository;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.Transformations;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Executor;
import java.util.function.Consumer;

import gr.care4all.app.account.AccountError;
import gr.care4all.app.account.ProfileForm;
import gr.care4all.app.account.SignUpForm;
import gr.care4all.app.data.local.UserDao;
import gr.care4all.app.data.local.UserEntity;
import gr.care4all.app.data.model.User;

/**
 * Οι λογαριασμοί της επίδειξης: επιλογή ανάμεσα σε έτοιμους χρήστες, χωρίς κωδικό.
 *
 * Σκόπιμα δεν δέχεται email και κωδικό. Ένας έλεγχος μέσα στο ίδιο το κινητό θα έμοιαζε με
 * πραγματική σύνδεση χωρίς να προστατεύει τίποτα.
 */
public class DemoAccountRepository implements AccountRepository {

    private final UserDao dao;
    private final SessionRepository session;
    private final Clock clock;
    private final Executor diskExecutor;
    private final Executor mainExecutor;

    public DemoAccountRepository(UserDao dao, SessionRepository session, Clock clock,
                                 Executor diskExecutor, Executor mainExecutor) {
        this.dao = dao;
        this.session = session;
        this.clock = clock;
        this.diskExecutor = diskExecutor;
        this.mainExecutor = mainExecutor;
    }

    /** Καλείται σε κάθε εκκίνηση. Όσοι υπάρχουν ήδη κρατούν τις αλλαγές του προφίλ τους. */
    void prepareUsers() {
        diskExecutor.execute(() -> {
            List<UserEntity> users = new ArrayList<>();
            for (User user : DemoUsers.ALL) {
                users.add(UserEntity.from(user, LocalDateTime.now(clock)));
            }
            dao.addMissing(users);
        });
    }

    @Override
    public LiveData<List<User>> getDemoUsers() {
        return Transformations.map(dao.observeAll(), entities -> {
            List<User> users = new ArrayList<>();
            for (UserEntity entity : entities) {
                users.add(entity.toUser());
            }
            return users;
        });
    }

    @Override
    public void signInAsDemo(User user) {
        session.start(user.getId());
    }

    /** Τα δεδομένα μένουν στο κινητό, γιατί στην επίδειξη δεν υπάρχει αντίγραφό τους αλλού. */
    @Override
    public void signOut() {
        session.end();
    }

    @Override
    public void updateProfile(ProfileForm form, Consumer<AccountError> onResult) {
        int userId = session.getCurrentUserId();
        diskExecutor.execute(() -> {
            User current = dao.find(userId).toUser();
            dao.save(UserEntity.from(form.applyTo(current), LocalDateTime.now(clock)));
            mainExecutor.execute(() -> onResult.accept(null));
        });
    }

    // ----- Όσα χρειάζονται πραγματική ταυτοποίηση. Η επίδειξη δεν τα προσφέρει στις οθόνες. -----

    @Override
    public void signIn(String email, String password, Consumer<AccountError> onResult) {
        throw onlyOnline();
    }

    @Override
    public void signUp(SignUpForm form, Consumer<AccountError> onResult) {
        throw onlyOnline();
    }

    @Override
    public void sendPasswordReset(String email, Consumer<AccountError> onResult) {
        throw onlyOnline();
    }

    @Override
    public void changePassword(String currentPassword, String newPassword,
                               Consumer<AccountError> onResult) {
        throw onlyOnline();
    }

    private static UnsupportedOperationException onlyOnline() {
        return new UnsupportedOperationException("Υπάρχει μόνο στην έκδοση online");
    }
}
