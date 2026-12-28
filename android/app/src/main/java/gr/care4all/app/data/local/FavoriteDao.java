package gr.care4all.app.data.local;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;

import java.util.List;

/** Τα ερωτήματα για τα αγαπημένα. */
@Dao
public interface FavoriteDao {

    @Query("SELECT branch_id FROM local_favorites WHERE user_id = :userId ORDER BY saved_at DESC")
    LiveData<List<Integer>> observeBranchIds(int userId);

    /** IGNORE: αν το κατάστημα είναι ήδη αγαπημένο, δεν αλλάζει τίποτα. */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    void insert(FavoriteEntity favorite);

    @Query("DELETE FROM local_favorites WHERE user_id = :userId AND branch_id = :branchId")
    void delete(int userId, int branchId);

    @Query("DELETE FROM local_favorites")
    void deleteAll();
}
