package gr.care4all.app.ui.bookings;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;

import java.time.LocalDateTime;

import gr.care4all.app.R;
import gr.care4all.app.booking.Actor;
import gr.care4all.app.booking.BookingError;
import gr.care4all.app.booking.BookingGroup;
import gr.care4all.app.booking.BookingLists;
import gr.care4all.app.booking.BookingResult;
import gr.care4all.app.booking.BookingRules;
import gr.care4all.app.data.local.Booking;
import gr.care4all.app.data.local.BranchEntity;
import gr.care4all.app.data.local.Review;
import gr.care4all.app.databinding.ActivityBookingDetailsBinding;
import gr.care4all.app.review.ReviewRules;
import gr.care4all.app.ui.branch.BranchActivity;
import gr.care4all.app.ui.common.BookingExtras;
import gr.care4all.app.ui.common.BookingRows;
import gr.care4all.app.ui.common.BookingTexts;
import gr.care4all.app.ui.common.FailureDialog;
import gr.care4all.app.ui.common.Formatters;
import gr.care4all.app.ui.common.OtherApps;
import gr.care4all.app.ui.common.Photos;
import gr.care4all.app.ui.common.ScreenInsets;
import gr.care4all.app.ui.time.TimeSelectionActivity;

/** C26: τα στοιχεία μίας κράτησης και όσα μπορεί ακόμη να κάνει ο πελάτης με αυτήν. */
public class BookingDetailsActivity extends AppCompatActivity {

    private ActivityBookingDetailsBinding binding;
    private BookingViewModel viewModel;

    public static Intent createIntent(Context context, int bookingId) {
        return new Intent(context, BookingDetailsActivity.class)
                .putExtra(BookingExtras.BOOKING_ID, bookingId);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        binding = ActivityBookingDetailsBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        ScreenInsets.apply(binding.getRoot(), binding.bottomBar);

        viewModel = new ViewModelProvider(this).get(BookingViewModel.class);

        binding.toolbar.setNavigationOnClickListener(
                view -> getOnBackPressedDispatcher().onBackPressed());
        binding.directionsButton.setOnClickListener(view -> {
            BranchEntity branch = viewModel.getBooking().getValue().branch;
            OtherApps.openDirections(view, branch.getLocation(), branch.name);
        });
        binding.changeTimeButton.setOnClickListener(view -> startActivity(
                TimeSelectionActivity.createChangeIntent(this, viewModel.getBooking().getValue())));
        binding.cancelButton.setOnClickListener(view -> askToCancel());
        binding.reviewButton.setOnClickListener(view -> startActivity(
                ReviewActivity.createIntent(this, viewModel.getBooking().getValue().getId())));
        binding.repeatButton.setOnClickListener(view -> startActivity(BranchActivity.createIntent(
                this, viewModel.getBooking().getValue().record.branchId,
                viewModel.createRepeatCriteria())));

        viewModel.getBooking().observe(this, booking -> {
            if (booking == null) {
                finish();
            } else {
                show(booking);
            }
        });
        viewModel.isCancelling().observe(this, cancelling -> {
            binding.progress.setVisibility(cancelling ? View.VISIBLE : View.INVISIBLE);
            binding.cancelButton.setEnabled(!cancelling);
            binding.changeTimeButton.setEnabled(!cancelling);
        });
        viewModel.getCancelResult().observe(this, this::showCancelResult);
    }

    /** Όσο η οθόνη ήταν κρυμμένη μπορεί να πέρασε το όριο των δύο ωρών. */
    @Override
    protected void onStart() {
        super.onStart();
        show(viewModel.getBooking().getValue());
    }

    // ----- Εμφάνιση -----

    private void show(Booking booking) {
        if (booking == null) {
            return;
        }
        LocalDateTime now = viewModel.getNow();
        Photos.showSmall(binding.branchSummary.summaryPhoto, booking.branch.photo);
        binding.branchSummary.summaryName.setText(booking.branch.name);
        binding.branchSummary.summaryDetail.setText(booking.branch.address);
        binding.whenText.setText(Formatters.dateAndTimes(booking.getStart(), booking.getEnd()));
        // Οδηγίες χρειάζονται μόνο όσο το ραντεβού είναι μπροστά.
        binding.directionsButton.setVisibility(BookingLists.groupOf(booking.getStatus(),
                booking.getEnd(), now) == BookingGroup.UPCOMING ? View.VISIBLE : View.GONE);
        binding.codeText.setText(getString(R.string.details_code, booking.getCode()));
        BookingTexts.showStatus(binding.statusText, booking, now);

        BookingRows.showServices(binding.serviceRows, booking);
        BookingRows.showAmounts(binding.amountRows, booking);
        showReview(booking.review);
        showNotes(booking, now);
        showActions(booking, now);
        binding.content.setVisibility(View.VISIBLE);
    }

    private void showReview(Review review) {
        binding.reviewSection.setVisibility(review == null ? View.GONE : View.VISIBLE);
        if (review == null) {
            return;
        }
        binding.ratingBar.setRating(review.record.rating);
        binding.ratingText.setText(BookingTexts.rating(this, review.record.rating));
        binding.commentText.setText(review.record.comment);
        binding.commentText.setVisibility(
                review.record.comment.isEmpty() ? View.GONE : View.VISIBLE);
        ReviewPhotoRow.show(binding.reviewPhotoRow, review.getPhotoNames(), null);
    }

    /** Οι όροι όπως αποθηκεύτηκαν και μία γραμμή για το τι ισχύει τώρα. */
    private void showNotes(Booking booking, LocalDateTime now) {
        binding.termsText.setText(booking.record.cancellationTerms);
        binding.termsText.setVisibility(
                booking.record.cancellationTerms.isEmpty() ? View.GONE : View.VISIBLE);

        String note = findNote(booking, now);
        binding.statusNoteText.setText(note);
        binding.statusNoteText.setVisibility(note == null ? View.GONE : View.VISIBLE);
    }

    private String findNote(Booking booking, LocalDateTime now) {
        if (booking.record.demo) {
            return getString(R.string.details_demo);
        }
        if (BookingTexts.isWaitingForBranch(booking, now)) {
            return getString(R.string.details_waiting_branch);
        }
        switch (booking.getStatus()) {
            case CONFIRMED:
                BookingError error = findChangeError(booking, now);
                return error == null || error == BookingError.TOO_LATE_TO_CHANGE
                        ? BookingTexts.freeUntil(this, booking.getStart(), now)
                        : getString(BookingTexts.error(error));
            case ARRIVED:
                return getString(R.string.details_arrived);
            case NO_SHOW:
                return getString(R.string.details_no_show);
            case CANCELLED:
                return booking.record.cancelledBy == Actor.BRANCH
                        ? getString(R.string.details_cancelled_by_branch) : null;
            default:
                return null;
        }
    }

    /** Φαίνονται μόνο οι ενέργειες που θα δεχόταν τώρα το repository. */
    private void showActions(Booking booking, LocalDateTime now) {
        boolean canChange = findChangeError(booking, now) == null;
        boolean canCancel = BookingRules.findCancelError(
                Actor.CUSTOMER, booking.getStatus(), booking.getStart(), now) == null;
        boolean canReview = ReviewRules.findVisitError(
                true, booking.getStatus(), booking.review != null) == null;
        binding.changeTimeButton.setVisibility(canChange ? View.VISIBLE : View.GONE);
        binding.cancelButton.setVisibility(canCancel ? View.VISIBLE : View.GONE);
        binding.reviewButton.setVisibility(canReview ? View.VISIBLE : View.GONE);
        binding.repeatButton.setVisibility(canChange || canCancel ? View.GONE : View.VISIBLE);
    }

    private static BookingError findChangeError(Booking booking, LocalDateTime now) {
        return BookingRules.findChangeError(Actor.CUSTOMER, booking.getStatus(),
                booking.getStart(), booking.record.changedAt != null, now);
    }

    // ----- Ακύρωση -----

    private void askToCancel() {
        Booking booking = viewModel.getBooking().getValue();
        boolean free = BookingRules.isCancellationFree(
                Actor.CUSTOMER, booking.getStart(), viewModel.getNow());
        String refund = Formatters.money(BookingRules.refundCents(
                booking.record.paidCents, booking.record.lateFeeCents, free));
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.cancel_question)
                .setMessage(free
                        ? getString(R.string.cancel_free, refund)
                        : getString(R.string.cancel_late,
                                Formatters.money(booking.record.lateFeeCents), refund))
                .setPositiveButton(R.string.cancel_confirm, (dialog, which) -> viewModel.cancel())
                .setNegativeButton(R.string.cancel_keep, null)
                .show();
    }

    private void showCancelResult(BookingResult result) {
        if (result == null) {
            return;
        }
        viewModel.clearCancelResult();
        if (result.isSuccess()) {
            // Η νέα κατάσταση φαίνεται ήδη, γιατί η Room στέλνει την αλλαγμένη κράτηση.
            Snackbar.make(binding.getRoot(), R.string.cancel_done, Snackbar.LENGTH_LONG).show();
        } else {
            FailureDialog.show(this, result.getError(),
                    R.string.cancel_failed, R.string.cancel_not_confirmed);
        }
    }
}
