package gr.care4all.app.data.repository;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.google.android.gms.tasks.Task;
import com.google.android.gms.tasks.Tasks;
import com.google.firebase.auth.EmailAuthProvider;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

import org.json.JSONException;
import org.json.JSONObject;

import java.util.Collections;
import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Executor;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;

import gr.care4all.app.account.AccountError;
import gr.care4all.app.account.ProfileForm;
import gr.care4all.app.account.SignUpForm;
import gr.care4all.app.account.UserJson;
import gr.care4all.app.data.Diagnostics;
import gr.care4all.app.data.model.User;
import gr.care4all.app.data.remote.ServerClient;

/**
 * Πραγματικοί λογαριασμοί. Τον κωδικό τον στέλνουμε μόνο στο Firebase Authentication. Εκείνο δίνει
 * ένα ID token και με αυτό ζητάμε από τον δικό μας server το προφίλ, που αντιγράφεται στη Room.
 */
public class OnlineAccountRepository implements AccountRepository {

    /** Τα βήματα μιας ενέργειας, το ένα μετά το άλλο. */
    private interface Steps {
        void run() throws Exception;
    }

    private static final int TIMEOUT_SECONDS = 15;

    private final FirebaseAuth auth;
    private final ServerClient server;
    private final LocalCopy copy;
    private final SessionRepository session;
    /** Ένα μόνο νήμα, ώστε οι ενέργειες να τελειώνουν με τη σειρά που ζητήθηκαν. */
    private final Executor networkExecutor;
    private final Executor mainExecutor;

    OnlineAccountRepository(FirebaseAuth auth, ServerClient server, LocalCopy copy,
                            SessionRepository session, Executor networkExecutor,
                            Executor mainExecutor) {
        this.auth = auth;
        this.server = server;
        this.copy = copy;
        this.session = session;
        this.networkExecutor = networkExecutor;
        this.mainExecutor = mainExecutor;
    }

    /**
     * Καλείται στην εκκίνηση. Το Firebase θυμάται μόνο του τη σύνδεση. Αν διαφωνεί με τη δική
     * μας, π.χ. επειδή η εφαρμογή έκλεισε στη μέση μιας εγγραφής, αρχίζουμε από επισκέπτη.
     */
    void restoreSession() {
        if (session.isSignedIn() != (auth.getCurrentUser() != null)) {
            signOut();
        }
        // Από εδώ και πέρα το Firebase μπορεί να τερματίσει τη σύνδεση και χωρίς δικό μας αίτημα.
        auth.addAuthStateListener(changed -> {
            if (changed.getCurrentUser() == null) {
                expireSession();
            }
        });
    }

    // ----- Σύνδεση και εγγραφή -----

    @Override
    public void signIn(String email, String password, Consumer<AccountError> onResult) {
        runSignIn(onResult, () -> {
            await(auth.signInWithEmailAndPassword(email, password));
            startSession(server.get("/account"));
        });
    }

    @Override
    public void signUp(SignUpForm form, Consumer<AccountError> onResult) {
        runSignIn(onResult, () -> {
            createOrResume(form.getEmail(), form.getPassword());
            startSession(server.post("/account", UserJson.writeForm(form.getProfile())));
        });
    }

    /**
     * Η εγγραφή έχει δύο βήματα: λογαριασμός στο Firebase και προφίλ στον server. Αν την
     * προηγούμενη φορά έγινε μόνο το πρώτο, το email υπάρχει ήδη. Με τον ίδιο κωδικό συνεχίζουμε
     * από εκεί.
     */
    private void createOrResume(String email, String password) throws Exception {
        try {
            await(auth.createUserWithEmailAndPassword(email, password));
        } catch (ExecutionException creationError) {
            if (AccountErrors.from(creationError) != AccountError.EMAIL_IN_USE) {
                throw creationError;
            }
            try {
                await(auth.signInWithEmailAndPassword(email, password));
            } catch (ExecutionException wrongPassword) {
                throw creationError;
            }
        }
    }

    private void startSession(JSONObject profile) throws JSONException {
        User user = save(profile);
        mainExecutor.execute(() -> session.start(user.getId()));
    }

    private User save(JSONObject profile) throws JSONException {
        User user = UserJson.read(profile);
        copy.saveUser(user);
        return user;
    }

    // ----- Προφίλ και κωδικός -----

    @Override
    public void updateProfile(ProfileForm form, Consumer<AccountError> onResult) {
        run(onResult, () -> save(server.post("/account/update", UserJson.writeForm(form))));
    }

    @Override
    public void changePassword(String currentPassword, String newPassword,
                               Consumer<AccountError> onResult) {
        run(onResult, () -> {
            FirebaseUser user = server.requireUser();
            await(user.reauthenticate(
                    EmailAuthProvider.getCredential(user.getEmail(), currentPassword)));
            await(user.updatePassword(newPassword));
        });
    }

    /** Αν δεν υπάρχει τέτοιος λογαριασμός δεν το λέμε, για να μη μαθαίνει κανείς ποιος έχει. */
    @Override
    public void sendPasswordReset(String email, Consumer<AccountError> onResult) {
        run(error -> onResult.accept(error == AccountError.WRONG_CREDENTIALS ? null : error),
                () -> await(auth.sendPasswordResetEmail(email)));
    }

    // ----- Αποσύνδεση -----

    /**
     * Πρώτα τελειώνει η δική μας σύνδεση, ώστε να σταματήσουν οι listeners της Firestore όσο έχουν
     * ακόμη δικαίωμα ανάγνωσης. Τα αντίγραφα σβήνονται στο νήμα των αιτημάτων, άρα μετά από κάθε
     * ενέργεια που εκκρεμεί.
     */
    @Override
    public void signOut() {
        session.end();
        auth.signOut();
        networkExecutor.execute(copy::deletePersonalData);
    }

    /** Η σύνδεση δεν ισχύει πια. Αν έχει ήδη τερματιστεί, δεν κάνει τίποτα. */
    void expireSession() {
        if (session.isSignedIn()) {
            signOut();
            session.expire();
        }
    }

    // ----- Έτοιμοι χρήστες: μόνο στην έκδοση demo -----

    @Override
    public LiveData<List<User>> getDemoUsers() {
        return new MutableLiveData<>(Collections.emptyList());
    }

    @Override
    public void signInAsDemo(User user) {
        throw new UnsupportedOperationException("Υπάρχει μόνο στην έκδοση demo");
    }

    // ----- Εκτέλεση στο παρασκήνιο -----

    /** Αν η σύνδεση δεν ολοκληρώθηκε και με τον server, δεν αφήνουμε μισή σύνδεση στο Firebase. */
    private void runSignIn(Consumer<AccountError> onResult, Steps steps) {
        run(onResult, () -> {
            try {
                steps.run();
            } catch (Exception e) {
                auth.signOut();
                throw e;
            }
        });
    }

    private void run(Consumer<AccountError> onResult, Steps steps) {
        networkExecutor.execute(() -> {
            AccountError error = findError(steps);
            mainExecutor.execute(() -> {
                if (error == AccountError.SESSION_EXPIRED) {
                    expireSession();
                }
                onResult.accept(error);
            });
        });
    }

    private static AccountError findError(Steps steps) {
        try {
            steps.run();
            return null;
        } catch (Exception e) {
            AccountError error = AccountErrors.from(e);
            Diagnostics.report("Λογαριασμός", error + " από " + Diagnostics.nameOf(e));
            return error;
        }
    }

    private static <T> T await(Task<T> task) throws Exception {
        return Tasks.await(task, TIMEOUT_SECONDS, TimeUnit.SECONDS);
    }
}
