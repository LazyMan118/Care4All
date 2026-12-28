package gr.care4all.app.review;

import gr.care4all.app.data.model.BookingStatus;
import gr.care4all.app.data.model.BranchReview;

/**
 * Ποιος μπορεί να αξιολογήσει μία επίσκεψη και τι μπορεί να γράψει (διάγραμμα 08).
 * Είναι απλή Java και ελέγχεται με unit tests, όπως οι κανόνες των κρατήσεων.
 */
public final class ReviewRules {

    public static final int MAX_RATING = 5;
    public static final int MAX_COMMENT_LENGTH = 500;
    public static final int MAX_PHOTOS = 3;

    private ReviewRules() {
    }

    /** Γιατί δεν μπορεί να αξιολογηθεί η επίσκεψη ή null αν μπορεί. */
    public static ReviewError findVisitError(boolean ownVisit, BookingStatus status,
                                             boolean alreadyReviewed) {
        if (!ownVisit) {
            return ReviewError.NOT_YOUR_VISIT;
        }
        if (status != BookingStatus.COMPLETED) {
            return ReviewError.NOT_COMPLETED;
        }
        return alreadyReviewed ? ReviewError.ALREADY_REVIEWED : null;
    }

    /** Τι δεν είναι σωστό σε όσα έγραψε ο χρήστης ή null αν είναι όλα σωστά. */
    public static ReviewError findContentError(ReviewDraft draft) {
        if (draft.getRating() < 1 || draft.getRating() > MAX_RATING) {
            return ReviewError.NO_RATING;
        }
        if (draft.getComment().length() > MAX_COMMENT_LENGTH) {
            return ReviewError.COMMENT_TOO_LONG;
        }
        return draft.getPhotoNames().size() > MAX_PHOTOS ? ReviewError.TOO_MANY_PHOTOS : null;
    }

    /**
     * Η αξιολόγηση όπως θα τη δουν οι άλλοι. Χάνει ό,τι δείχνει ποιος ακριβώς την έγραψε: το
     * επώνυμο γίνεται αρχικό και ο κωδικός της κράτησης δεν υπάρχει πουθενά.
     */
    public static BranchReview publish(String customerName, ReviewRecord review) {
        return new BranchReview(publicName(customerName), review.rating, review.comment,
                review.createdAt);
    }

    /** Με ποιο όνομα φαίνεται σε όλους: «Άρης Μάρκου» -> «Άρης Μ.». */
    public static String publicName(String fullName) {
        String[] parts = fullName.trim().split("\\s+");
        String first = parts[0];
        return parts.length == 1 ? first
                : first + " " + parts[parts.length - 1].charAt(0) + ".";
    }
}
