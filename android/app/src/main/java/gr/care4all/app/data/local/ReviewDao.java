package gr.care4all.app.data.local;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Transaction;
import androidx.room.Upsert;

import java.util.List;

/** Οι αξιολογήσεις. Οι οθόνες τις διαβάζουν μαζί με την κράτησή τους, από το Booking.review. */
@Dao
public interface ReviewDao {

    /** Επιστρέφει το review_id που έδωσε η βάση. */
    @Insert
    long insertReview(ReviewEntity review);

    @Insert
    void insertImages(List<ReviewImageEntity> images);

    /** Προσθέτει ή ενημερώνει μια αξιολόγηση που ήρθε από τον server. */
    @Upsert
    void saveReview(ReviewEntity review);

    /** Πρώτα οι φωτογραφίες, γιατί το ξένο κλειδί τους δείχνει στην αξιολόγηση. */
    @Transaction
    default void deleteAll() {
        deleteAllImages();
        deleteAllReviews();
    }

    @Query("DELETE FROM cached_review_images")
    void deleteAllImages();

    @Query("DELETE FROM cached_reviews")
    void deleteAllReviews();

    // ----- Για την έκδοση demo -----

    /** Όσες έγραψαν οι χρήστες του κινητού, από την παλιότερη προς τη νεότερη. */
    @Query("SELECT branch_id AS branchId, customer_name AS customerName, rating, comment,"
            + " cached_reviews.created_at AS createdAt FROM cached_reviews"
            + " INNER JOIN cached_bookings ON cached_bookings.booking_id = cached_reviews.booking_id"
            + " WHERE cached_reviews.booking_id >= :firstBookingId"
            + " ORDER BY cached_reviews.created_at")
    LiveData<List<SavedReview>> observeReviews(int firstBookingId);

    @Insert
    void insertReviews(List<ReviewEntity> reviews);

    @Query("DELETE FROM cached_reviews WHERE booking_id < :firstBookingId")
    void deleteReviewsBefore(int firstBookingId);
}
