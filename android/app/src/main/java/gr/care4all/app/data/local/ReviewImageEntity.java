package gr.care4all.app.data.local;

import androidx.annotation.NonNull;
import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Index;
import androidx.room.PrimaryKey;

/**
 * Μία φωτογραφία αξιολόγησης (πίνακας REVIEW_IMAGES, διάγραμμα 08).
 * Στη βάση μπαίνει μόνο το όνομα του αρχείου. Την εικόνα την κρατά το ReviewPhotoStore.
 */
@Entity(tableName = "cached_review_images",
        foreignKeys = @ForeignKey(entity = ReviewEntity.class,
                parentColumns = "review_id", childColumns = "review_id"),
        indices = @Index("review_id"))
public class ReviewImageEntity {

    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "image_id")
    public int imageId;

    @ColumnInfo(name = "review_id")
    public int reviewId;

    @NonNull
    @ColumnInfo(name = "file_name")
    public String fileName = "";
}
