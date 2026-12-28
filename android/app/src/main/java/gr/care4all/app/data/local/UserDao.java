package gr.care4all.app.data.local;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import androidx.room.Upsert;

import java.util.List;

/** Τα ερωτήματα για τα στοιχεία των χρηστών. */
@Dao
public interface UserDao {

    /** Δίνει null αν δεν υπάρχει αντίγραφο αυτού του χρήστη. */
    @Query("SELECT * FROM cached_users WHERE user_id = :userId")
    LiveData<UserEntity> observe(int userId);

    @Query("SELECT * FROM cached_users ORDER BY user_id")
    LiveData<List<UserEntity>> observeAll();

    @Query("SELECT * FROM cached_users WHERE user_id = :userId")
    UserEntity find(int userId);

    @Upsert
    void save(UserEntity user);

    /** IGNORE: όσοι υπάρχουν ήδη κρατούν τα στοιχεία που έχουν αλλάξει. */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    void addMissing(List<UserEntity> users);

    @Query("DELETE FROM cached_users")
    void deleteAll();
}
