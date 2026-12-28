package gr.care4all.app.data.local;

import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Transaction;

import java.util.List;

/**
 * Τα ερωτήματα για τις πρόσφατες αναζητήσεις.
 * Το IS, αντίθετα με το =, βρίσκει και τις γραμμές του επισκέπτη, που έχουν user_id NULL.
 */
@Dao
public interface RecentSearchDao {

    @Query("SELECT search_text FROM recent_searches WHERE user_id IS :userId"
            + " ORDER BY searched_at DESC, search_id DESC LIMIT :limit")
    LiveData<List<String>> observeTexts(@Nullable Integer userId, int limit);

    @Insert
    void insert(RecentSearchEntity search);

    @Query("DELETE FROM recent_searches WHERE user_id IS :userId AND search_text = :text")
    void delete(@Nullable Integer userId, String text);

    @Query("DELETE FROM recent_searches WHERE user_id IS :userId")
    void deleteAll(@Nullable Integer userId);

    /** Οι αναζητήσεις του επισκέπτη μένουν, γιατί δεν ανήκουν σε κανέναν λογαριασμό. */
    @Query("DELETE FROM recent_searches WHERE user_id IS NOT NULL")
    void deleteAllOfUsers();

    /** Η ίδια αναζήτηση δεν γράφεται δεύτερη φορά: ανεβαίνει πρώτη στη λίστα. */
    @Transaction
    default void save(RecentSearchEntity search) {
        delete(search.userId, search.searchText);
        insert(search);
    }
}
