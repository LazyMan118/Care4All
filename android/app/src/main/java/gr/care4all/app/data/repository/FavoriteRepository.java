package gr.care4all.app.data.repository;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.Transformations;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.Executor;

import gr.care4all.app.data.local.FavoriteDao;
import gr.care4all.app.data.local.FavoriteEntity;

/**
 * Τα αγαπημένα καταστήματα του συνδεδεμένου χρήστη. Ο επισκέπτης δεν αποθηκεύει αγαπημένα.
 *
 * Όπως γράφεται εδώ, αρκεί για την έκδοση demo. Η online την επεκτείνει, ώστε κάθε αλλαγή να
 * περνά πρώτα από τον server.
 */
public class FavoriteRepository {

    private final FavoriteDao dao;
    private final SessionRepository session;
    private final Clock clock;
    private final Executor diskExecutor;
    private final LiveData<List<Integer>> branchIds;
    private final MutableLiveData<Boolean> failed = new MutableLiveData<>(false);

    public FavoriteRepository(FavoriteDao dao, SessionRepository session, Clock clock,
                              Executor diskExecutor) {
        this.dao = dao;
        this.session = session;
        this.clock = clock;
        this.diskExecutor = diskExecutor;
        // Όταν αλλάξει ο χρήστης, η switchMap αφήνει τα αγαπημένα του προηγούμενου.
        this.branchIds = Transformations.switchMap(session.getUserId(),
                id -> id == SessionRepository.GUEST
                        ? new MutableLiveData<>(Collections.emptyList())
                        : dao.observeBranchIds(id));
    }

    /** Τα id των καταστημάτων, με πρώτο αυτό που αποθηκεύτηκε τελευταίο. */
    public LiveData<List<Integer>> getBranchIds() {
        return branchIds;
    }

    /** Επιστρέφει false αν δεν έχει συνδεθεί χρήστης, οπότε δεν αλλάζει τίποτα. */
    public boolean setFavorite(int branchId, boolean favorite) {
        int userId = session.getCurrentUserId();
        if (userId == SessionRepository.GUEST) {
            return false;
        }
        change(userId, branchId, favorite);
        return true;
    }

    /** Γίνεται true κάθε φορά που μια αλλαγή δεν αποθηκεύτηκε, ώστε να το μάθει ο χρήστης. */
    public LiveData<Boolean> hasFailed() {
        return failed;
    }

    protected void reportFailure() {
        failed.setValue(true);
    }

    /** Γράφει την αλλαγή στη Room. Οι οθόνες ενημερώνονται μόνες τους από το LiveData. */
    protected void change(int userId, int branchId, boolean favorite) {
        diskExecutor.execute(() -> {
            if (favorite) {
                dao.insert(FavoriteEntity.create(userId, branchId, LocalDateTime.now(clock)));
            } else {
                dao.delete(userId, branchId);
            }
        });
    }
}
