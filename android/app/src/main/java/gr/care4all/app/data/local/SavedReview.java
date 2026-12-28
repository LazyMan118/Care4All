package gr.care4all.app.data.local;

import java.time.LocalDateTime;

import gr.care4all.app.review.ReviewRecord;

/** Μία αξιολόγηση μαζί με το κατάστημα και τον πελάτη της κράτησής της. Δεν είναι πίνακας. */
public class SavedReview {

    public int branchId;
    public String customerName;
    public int rating;
    public String comment;
    public LocalDateTime createdAt;

    public ReviewRecord toRecord() {
        return new ReviewRecord(rating, comment, createdAt);
    }
}
