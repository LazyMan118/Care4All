package gr.care4all.app.data.local;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.Index;
import androidx.room.PrimaryKey;

import java.time.LocalDateTime;

/** Ένα κείμενο που αναζητήθηκε σε αυτό το κινητό (RECENT_SEARCHES, διάγραμμα 15). */
@Entity(tableName = "recent_searches", indices = @Index({"user_id", "searched_at"}))
public class RecentSearchEntity {

    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "search_id")
    public int searchId;

    /** Integer και όχι int, γιατί για τον επισκέπτη είναι null. */
    @Nullable
    @ColumnInfo(name = "user_id")
    public Integer userId;

    @NonNull
    @ColumnInfo(name = "search_text")
    public String searchText = "";

    @ColumnInfo(name = "searched_at")
    public LocalDateTime searchedAt;
}
