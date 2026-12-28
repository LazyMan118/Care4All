package gr.care4all.app.review;

import java.time.LocalDateTime;

/** Μία αξιολόγηση που έχει υποβληθεί (πίνακας REVIEWS). Ανήκει σε μία ολοκληρωμένη κράτηση. */
public final class ReviewRecord {

    /** Από 1 έως 5 αστέρια. */
    public final int rating;
    /** Κενό αν ο πελάτης έδωσε μόνο βαθμολογία. */
    public final String comment;
    public final LocalDateTime createdAt;

    public ReviewRecord(int rating, String comment, LocalDateTime createdAt) {
        this.rating = rating;
        this.comment = comment;
        this.createdAt = createdAt;
    }
}
