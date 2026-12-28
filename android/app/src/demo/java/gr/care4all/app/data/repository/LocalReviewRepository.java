package gr.care4all.app.data.repository;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Executor;
import java.util.function.Consumer;

import gr.care4all.app.data.local.AppDatabase;
import gr.care4all.app.data.local.Booking;
import gr.care4all.app.data.local.ReviewEntity;
import gr.care4all.app.data.local.ReviewImageEntity;
import gr.care4all.app.data.local.ReviewPhotoStore;
import gr.care4all.app.review.ReviewDraft;
import gr.care4all.app.review.ReviewError;
import gr.care4all.app.review.ReviewRules;

/**
 * Οι αξιολογήσεις της επίδειξης. Όπως και οι κρατήσεις του {@link LocalBookingRepository}, μένουν
 * σε αυτό το κινητό και δεν τις βλέπουν άλλοι χρήστες.
 */
public class LocalReviewRepository implements ReviewRepository {

    private final AppDatabase database;
    private final ReviewPhotoStore photoStore;
    private final SessionRepository session;
    private final Clock clock;
    private final Executor diskExecutor;
    private final Executor mainExecutor;

    public LocalReviewRepository(AppDatabase database, ReviewPhotoStore photoStore,
                                 SessionRepository session, Clock clock,
                                 Executor diskExecutor, Executor mainExecutor) {
        this.database = database;
        this.photoStore = photoStore;
        this.session = session;
        this.clock = clock;
        this.diskExecutor = diskExecutor;
        this.mainExecutor = mainExecutor;
    }

    /** Ο έλεγχος και η εγγραφή γίνονται σε μία συναλλαγή. */
    @Override
    public void submit(ReviewDraft draft, Consumer<ReviewError> onResult) {
        int authorId = session.getCurrentUserId();
        diskExecutor.execute(() -> {
            ReviewError error = database.runInTransaction(() -> submitNow(draft, authorId));
            mainExecutor.execute(() -> onResult.accept(error));
        });
    }

    private ReviewError submitNow(ReviewDraft draft, int authorId) {
        Booking booking = database.bookingDao().findBooking(draft.getBookingId());
        boolean ownVisit = authorId == booking.record.userId;
        ReviewError error = ReviewRules.findVisitError(
                ownVisit, booking.getStatus(), booking.review != null);
        if (error == null) {
            error = ReviewRules.findContentError(draft);
        }
        if (error != null) {
            return error;
        }

        ReviewEntity review = new ReviewEntity();
        review.bookingId = draft.getBookingId();
        review.rating = draft.getRating();
        review.comment = draft.getComment();
        review.createdAt = LocalDateTime.now(clock);
        int reviewId = (int) database.reviewDao().insertReview(review);

        List<ReviewImageEntity> images = new ArrayList<>();
        for (String fileName : photoStore.keepDrafts(draft.getPhotoNames())) {
            ReviewImageEntity image = new ReviewImageEntity();
            image.reviewId = reviewId;
            image.fileName = fileName;
            images.add(image);
        }
        database.reviewDao().insertImages(images);
        return null;
    }
}
