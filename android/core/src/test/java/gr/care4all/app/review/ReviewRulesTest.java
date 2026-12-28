package gr.care4all.app.review;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import org.junit.Test;

import java.time.LocalDateTime;
import java.util.Collections;

import gr.care4all.app.data.model.BookingStatus;
import gr.care4all.app.data.model.BranchReview;

public class ReviewRulesTest {

    @Test
    public void onlyCompletedOwnVisit_isReviewedOnce() {
        assertNull(ReviewRules.findVisitError(true, BookingStatus.COMPLETED, false));

        assertEquals(ReviewError.NOT_YOUR_VISIT,
                ReviewRules.findVisitError(false, BookingStatus.COMPLETED, false));
        assertEquals(ReviewError.ALREADY_REVIEWED,
                ReviewRules.findVisitError(true, BookingStatus.COMPLETED, true));
        for (BookingStatus status : BookingStatus.values()) {
            if (status != BookingStatus.COMPLETED) {
                assertEquals(ReviewError.NOT_COMPLETED,
                        ReviewRules.findVisitError(true, status, false));
            }
        }
    }

    @Test
    public void rating_isFromOneToFive() {
        assertEquals(ReviewError.NO_RATING, findError(0, 0, 0));
        assertNull(findError(1, 0, 0));
        assertNull(findError(5, 0, 0));
        assertEquals(ReviewError.NO_RATING, findError(6, 0, 0));
    }

    @Test
    public void commentAndPhotos_haveLimits() {
        assertNull(findError(4, 500, 3));
        assertEquals(ReviewError.COMMENT_TOO_LONG, findError(4, 501, 0));
        assertEquals(ReviewError.TOO_MANY_PHOTOS, findError(4, 0, 4));
    }

    /** Οι άλλοι χρήστες δεν μαθαίνουν ποιος ακριβώς πήγε στο κατάστημα. */
    @Test
    public void publishedReview_hidesTheSurname() {
        BranchReview published = ReviewRules.publish(" Άννα Μαρία  Δήμου", new ReviewRecord(
                4, "Ωραία", LocalDateTime.of(2026, 12, 1, 10, 0)));
        assertEquals("Άννα Δ.", published.getAuthor());
        assertEquals("Ωραία", published.getComment());
        assertEquals("Άρης", ReviewRules.publicName("Άρης"));
    }

    private static ReviewError findError(int rating, int commentLength, int photos) {
        return ReviewRules.findContentError(new ReviewDraft(1, rating,
                String.join("", Collections.nCopies(commentLength, "α")),
                Collections.nCopies(photos, "photo.jpg")));
    }
}
