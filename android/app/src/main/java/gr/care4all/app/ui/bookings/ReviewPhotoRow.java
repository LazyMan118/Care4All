package gr.care4all.app.ui.bookings;

import android.net.Uri;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.LinearLayout;

import java.util.List;
import java.util.function.Consumer;

import gr.care4all.app.data.local.ReviewPhotoStore;
import gr.care4all.app.data.repository.RepositoryProvider;
import gr.care4all.app.databinding.ItemReviewPhotoBinding;

/** Οι μικρογραφίες μιας αξιολόγησης, στη φόρμα (C15) και στα στοιχεία της κράτησης (C26). */
final class ReviewPhotoRow {

    private ReviewPhotoRow() {
    }

    /** @param onRemove καλείται με το «Χ» μιας φωτογραφίας ή null αν δεν επιτρέπεται αφαίρεση */
    static void show(LinearLayout row, List<String> photoNames, Consumer<String> onRemove) {
        ReviewPhotoStore photoStore = RepositoryProvider.getReviewPhotoStore();
        row.removeAllViews();
        row.setVisibility(photoNames.isEmpty() ? View.GONE : View.VISIBLE);
        for (String name : photoNames) {
            ItemReviewPhotoBinding photo = ItemReviewPhotoBinding.inflate(
                    LayoutInflater.from(row.getContext()), row, true);
            photo.photoView.setImageURI(Uri.fromFile(photoStore.getFile(name)));
            photo.removeButton.setVisibility(onRemove == null ? View.GONE : View.VISIBLE);
            photo.removeButton.setOnClickListener(view -> onRemove.accept(name));
        }
    }
}
