package gr.care4all.app.data.local;

import androidx.annotation.NonNull;
import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Index;
import androidx.room.PrimaryKey;

import java.time.LocalDateTime;

import gr.care4all.app.review.ReviewRecord;

/**
 * Μία αξιολόγηση (πίνακας REVIEWS, διάγραμμα 08).
 *
 * Το διάγραμμα 15 δεν προβλέπει τοπικό αντίγραφο. Υπάρχει ώστε η επίσκεψη να φαίνεται ολόκληρη και
 * χωρίς σύνδεση. Στην έκδοση demo είναι και η μοναδική αποθήκευση.
 */
@Entity(tableName = "cached_reviews",
        foreignKeys = @ForeignKey(entity = BookingEntity.class,
                parentColumns = "booking_id", childColumns = "booking_id"),
        // Μοναδικό: η ίδια επίσκεψη δεν αξιολογείται δεύτερη φορά.
        indices = @Index(value = "booking_id", unique = true))
public class ReviewEntity {

    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "review_id")
    public int reviewId;

    @ColumnInfo(name = "booking_id")
    public int bookingId;

    /** Από 1 έως 5 αστέρια. */
    public int rating;

    /** Κενό αν ο πελάτης έδωσε μόνο βαθμολογία. */
    @NonNull
    public String comment = "";

    @ColumnInfo(name = "created_at")
    public LocalDateTime createdAt;

    /** Κάθε επίσκεψη έχει το πολύ μία αξιολόγηση, άρα αρκεί ο αριθμός της κράτησης ως κλειδί. */
    public static ReviewEntity from(int bookingId, ReviewRecord record) {
        ReviewEntity review = new ReviewEntity();
        review.reviewId = bookingId;
        review.bookingId = bookingId;
        review.rating = record.rating;
        review.comment = record.comment;
        review.createdAt = record.createdAt;
        return review;
    }
}
