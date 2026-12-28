package gr.care4all.app.data.repository;

import java.util.function.Consumer;

import gr.care4all.app.booking.BookingJson;
import gr.care4all.app.booking.BookingRecord;
import gr.care4all.app.review.ReviewDraft;
import gr.care4all.app.review.ReviewError;

/**
 * Οι αξιολογήσεις της έκδοσης online. Στον server πηγαίνουν η βαθμολογία και το σχόλιο. Για τις
 * φωτογραφίες θα χρειαζόταν υπηρεσία αποθήκευσης αρχείων, άρα μένουν στο κινητό.
 */
class OnlineReviewRepository implements ReviewRepository {

    private final SessionRepository session;
    private final LocalCopy copy;
    private final ServerActions actions;

    OnlineReviewRepository(SessionRepository session, LocalCopy copy, ServerActions actions) {
        this.session = session;
        this.copy = copy;
        this.actions = actions;
    }

    @Override
    public void submit(ReviewDraft draft, Consumer<ReviewError> onResult) {
        int userId = session.getCurrentUserId();
        actions.run(server -> {
            BookingRecord booking = BookingJson.read(server.post(
                    "/bookings/review", BookingJson.writeReviewDraft(draft)));
            copy.saveBooking(userId, booking);
            copy.keepReviewPhotos(userId, booking.id, draft.getPhotoNames());
            return booking;
        }, booking -> onResult.accept(null),
                e -> onResult.accept(ServerActions.reasonOf(e, ReviewError.class)));
    }
}
