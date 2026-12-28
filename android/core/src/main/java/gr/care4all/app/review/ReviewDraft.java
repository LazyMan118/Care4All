package gr.care4all.app.review;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Όσα συμπλήρωσε ο χρήστης στη φόρμα αξιολόγησης, πριν ελεγχθούν και αποθηκευτούν. */
public final class ReviewDraft {

    private final int bookingId;
    private final int rating;
    private final String comment;
    private final List<String> photoNames;

    /** @param rating από 1 έως 5 ή 0 αν δεν έχει πατηθεί αστέρι */
    public ReviewDraft(int bookingId, int rating, String comment, List<String> photoNames) {
        this.bookingId = bookingId;
        this.rating = rating;
        this.comment = comment;
        this.photoNames = Collections.unmodifiableList(new ArrayList<>(photoNames));
    }

    public int getBookingId() {
        return bookingId;
    }

    public int getRating() {
        return rating;
    }

    public String getComment() {
        return comment;
    }

    public List<String> getPhotoNames() {
        return photoNames;
    }
}
