package gr.care4all.app.ui.bookings;

import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.text.Editable;
import android.text.InputFilter;
import android.text.TextWatcher;
import android.view.View;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.PickVisualMediaRequest;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.StringRes;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;

import com.google.android.material.snackbar.Snackbar;

import java.util.List;

import gr.care4all.app.R;
import gr.care4all.app.data.local.Booking;
import gr.care4all.app.data.model.Service;
import gr.care4all.app.databinding.ActivityReviewBinding;
import gr.care4all.app.review.ReviewRules;
import gr.care4all.app.ui.common.BookingExtras;
import gr.care4all.app.ui.common.BookingTexts;
import gr.care4all.app.ui.common.FailureDialog;
import gr.care4all.app.ui.common.Formatters;
import gr.care4all.app.ui.common.Photos;
import gr.care4all.app.ui.common.ScreenInsets;

/** C15: βαθμολογία, σχόλιο και φωτογραφίες για μία ολοκληρωμένη επίσκεψη. */
public class ReviewActivity extends AppCompatActivity {

    private ActivityReviewBinding binding;
    private ReviewViewModel viewModel;

    // Η φωτογραφία βγαίνει από την εφαρμογή κάμερας του κινητού, άρα δεν χρειάζεται άδεια CAMERA.
    private final ActivityResultLauncher<Uri> cameraLauncher = registerForActivityResult(
            new ActivityResultContracts.TakePicture(),
            pictureTaken -> viewModel.onCameraClosed(pictureTaken));

    // Η συλλογή του Android δίνει στην εφαρμογή μόνο τη φωτογραφία που διάλεξε ο χρήστης.
    private final ActivityResultLauncher<PickVisualMediaRequest> galleryLauncher =
            registerForActivityResult(new ActivityResultContracts.PickVisualMedia(), photo -> {
                if (photo != null) {
                    viewModel.addPhoto(photo);
                }
            });

    public static Intent createIntent(Context context, int bookingId) {
        return new Intent(context, ReviewActivity.class)
                .putExtra(BookingExtras.BOOKING_ID, bookingId);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        binding = ActivityReviewBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        ScreenInsets.apply(binding.getRoot(), binding.bottomBar);

        viewModel = new ViewModelProvider(this).get(ReviewViewModel.class);
        binding.noteText.setText(getString(R.string.review_note, ReviewRules.MAX_PHOTOS));
        setUpComment();
        setUpListeners();
        observeViewModel();
    }

    private void setUpComment() {
        binding.commentInput.setFilters(new InputFilter[]{
                new InputFilter.LengthFilter(ReviewRules.MAX_COMMENT_LENGTH)});
        binding.commentInput.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence text, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence text, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable text) {
                showCommentLength(text.length());
            }
        });
        showCommentLength(binding.commentInput.length());
    }

    private void setUpListeners() {
        binding.toolbar.setNavigationOnClickListener(
                view -> getOnBackPressedDispatcher().onBackPressed());
        binding.ratingBar.setOnRatingBarChangeListener(
                (ratingBar, stars, fromUser) -> viewModel.setRating((int) stars));
        binding.cameraButton.setOnClickListener(view -> openCamera());
        binding.galleryButton.setOnClickListener(view -> galleryLauncher.launch(
                new PickVisualMediaRequest.Builder()
                        .setMediaType(ActivityResultContracts.PickVisualMedia.ImageOnly.INSTANCE)
                        .build()));
        binding.submitButton.setOnClickListener(view -> viewModel.submit(
                binding.commentInput.getText().toString().trim()));
    }

    private void observeViewModel() {
        viewModel.getBooking().observe(this, this::showBooking);
        viewModel.getServices().observe(this, services -> showVisit());
        viewModel.getRating().observe(this, stars -> {
            binding.ratingBar.setRating(stars);
            binding.ratingText.setText(BookingTexts.rating(this, stars));
            showButtons();
        });
        viewModel.getPhotoNames().observe(this, names -> {
            ReviewPhotoRow.show(binding.photoRow, names, viewModel::removePhoto);
            showButtons();
        });
        viewModel.isBusy().observe(this, busy -> {
            binding.progress.setVisibility(busy ? View.VISIBLE : View.INVISIBLE);
            showButtons();
        });
        viewModel.getError().observe(this, error -> {
            if (error != null) {
                viewModel.clearError();
                FailureDialog.show(this, error);
            }
        });
        viewModel.getMessage().observe(this, message -> {
            if (message != null) {
                viewModel.clearMessage();
                showMessage(message);
            }
        });
    }

    // ----- Εμφάνιση -----

    /** Η οθόνη δεν έχει νόημα αν άλλαξε ο χρήστης ή αν η επίσκεψη έχει ήδη αξιολογηθεί. */
    private void showBooking(Booking booking) {
        if (booking == null) {
            finish();
        } else if (booking.review != null) {
            if (viewModel.isMaybeSaved()) {
                // Το Toast μένει στην οθόνη και αφού κλείσει η Activity. Το Snackbar δεν θα φαινόταν.
                Toast.makeText(this, R.string.review_saved, Toast.LENGTH_LONG).show();
            }
            finish();
        } else {
            showVisit();
        }
    }

    private void showVisit() {
        Booking booking = viewModel.getBooking().getValue();
        List<Service> services = viewModel.getServices().getValue();
        if (booking == null || services == null) {
            return;
        }
        Photos.showSmall(binding.branchPhoto, booking.branch.photo);
        binding.branchNameText.setText(booking.branch.name);
        binding.visitText.setText(getString(R.string.text_with_dot,
                Formatters.serviceNames(services, booking),
                Formatters.dateWithYear(booking.getStart().toLocalDate())));
        binding.codeText.setText(BookingTexts.code(this, booking));
        binding.publicNoteText.setText(getString(R.string.review_public_note,
                ReviewRules.publicName(booking.record.customerName)));
    }

    private void showCommentLength(int length) {
        binding.counterText.setText(getString(
                R.string.review_comment_length, length, ReviewRules.MAX_COMMENT_LENGTH));
    }

    private void showButtons() {
        boolean ready = !viewModel.isBusy().getValue();
        boolean hasSpace = viewModel.getPhotoNames().getValue().size() < ReviewRules.MAX_PHOTOS;
        binding.cameraButton.setEnabled(ready && hasSpace);
        binding.galleryButton.setEnabled(ready && hasSpace);
        binding.submitButton.setEnabled(ready && viewModel.getRating().getValue() > 0);
    }

    private void showMessage(@StringRes int message) {
        Snackbar.make(binding.getRoot(), message, Snackbar.LENGTH_LONG)
                .setAnchorView(binding.bottomBar).show();
    }

    // ----- Κάμερα -----

    private void openCamera() {
        try {
            cameraLauncher.launch(viewModel.createCameraFile());
        } catch (ActivityNotFoundException e) {
            // Το κινητό δεν έχει κάμερα ή εφαρμογή κάμερας. Μένει η επιλογή από τη συλλογή.
            viewModel.onCameraClosed(false);
            showMessage(R.string.review_no_camera);
        }
    }
}
