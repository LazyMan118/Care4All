package gr.care4all.app.data.local;

import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Index;

import java.time.LocalDateTime;

/**
 * Ένα κατάστημα που αποθήκευσε ένας χρήστης (LOCAL_FAVORITES, διάγραμμα 15).
 * Το κλειδί είναι ο συνδυασμός χρήστη και καταστήματος, άρα το ίδιο αγαπημένο δεν υπάρχει δύο
 * φορές.
 */
@Entity(tableName = "local_favorites",
        primaryKeys = {"user_id", "branch_id"},
        foreignKeys = @ForeignKey(entity = BranchEntity.class,
                parentColumns = "branch_id", childColumns = "branch_id"),
        indices = @Index("branch_id"))
public class FavoriteEntity {

    @ColumnInfo(name = "user_id")
    public int userId;

    @ColumnInfo(name = "branch_id")
    public int branchId;

    @ColumnInfo(name = "saved_at")
    public LocalDateTime savedAt;

    public static FavoriteEntity create(int userId, int branchId, LocalDateTime savedAt) {
        FavoriteEntity favorite = new FavoriteEntity();
        favorite.userId = userId;
        favorite.branchId = branchId;
        favorite.savedAt = savedAt;
        return favorite;
    }
}
