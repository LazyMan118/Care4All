package gr.care4all.app.data.repository;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.Transformations;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.Executor;

import gr.care4all.app.data.local.RecentSearchDao;
import gr.care4all.app.data.local.RecentSearchEntity;

/** Τι αναζήτησε πρόσφατα ο χρήστης σε αυτό το κινητό. Ο επισκέπτης έχει τη δική του λίστα. */
public class RecentSearchRepository {

    private static final int SHOWN = 5;

    private final RecentSearchDao dao;
    private final SessionRepository session;
    private final Clock clock;
    private final Executor diskExecutor;
    private final LiveData<List<String>> texts;

    public RecentSearchRepository(RecentSearchDao dao, SessionRepository session, Clock clock,
                                  Executor diskExecutor) {
        this.dao = dao;
        this.session = session;
        this.clock = clock;
        this.diskExecutor = diskExecutor;
        this.texts = Transformations.switchMap(session.getUserId(),
                id -> dao.observeTexts(orNull(id), SHOWN));
    }

    /** Τα τελευταία κείμενα αναζήτησης, με πρώτο το νεότερο. */
    public LiveData<List<String>> getTexts() {
        return texts;
    }

    public void save(String text) {
        RecentSearchEntity search = new RecentSearchEntity();
        search.userId = orNull(session.getCurrentUserId());
        search.searchText = text;
        search.searchedAt = LocalDateTime.now(clock);
        diskExecutor.execute(() -> dao.save(search));
    }

    public void clear() {
        Integer userId = orNull(session.getCurrentUserId());
        diskExecutor.execute(() -> dao.deleteAll(userId));
    }

    /** Στον πίνακα οι αναζητήσεις του επισκέπτη έχουν κενό user_id. */
    private static Integer orNull(int userId) {
        return userId == SessionRepository.GUEST ? null : userId;
    }
}
