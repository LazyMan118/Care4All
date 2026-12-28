package gr.care4all.app.data.repository;

import java.util.function.Consumer;

import gr.care4all.app.review.ReviewDraft;
import gr.care4all.app.review.ReviewError;

/** Υποβολή αξιολογήσεων. Η ανάγνωσή τους γίνεται μαζί με την κράτηση, από το πεδίο της review. */
public interface ReviewRepository {

    /**
     * Ελέγχει και αποθηκεύει μία αξιολόγηση.
     *
     * @param onResult καλείται στο κύριο νήμα. Παίρνει null αν η αξιολόγηση αποθηκεύτηκε, αλλιώς
     *                 τον λόγο που απορρίφθηκε.
     */
    void submit(ReviewDraft draft, Consumer<ReviewError> onResult);
}
