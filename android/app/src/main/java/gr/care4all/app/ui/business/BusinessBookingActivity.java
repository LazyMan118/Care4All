package gr.care4all.app.ui.business;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;

import androidx.activity.EdgeToEdge;
import androidx.annotation.StringRes;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;

import java.time.LocalDateTime;

import gr.care4all.app.R;
import gr.care4all.app.booking.BookingRules;
import gr.care4all.app.data.local.Booking;
import gr.care4all.app.data.model.BookingStatus;
import gr.care4all.app.databinding.ActivityBusinessBookingBinding;
import gr.care4all.app.ui.common.BookingExtras;
import gr.care4all.app.ui.common.BookingRows;
import gr.care4all.app.ui.common.BookingTexts;
import gr.care4all.app.ui.common.FailureDialog;
import gr.care4all.app.ui.common.Formatters;
import gr.care4all.app.ui.common.ScreenInsets;

/**
 * B03: η ίδια κράτηση που βλέπει ο πελάτης, από την πλευρά του καταστήματος. Εδώ δηλώνονται η
 * άφιξη, η ολοκλήρωση, η μη προσέλευση και η ακύρωση από την επιχείρηση.
 *
 * Δείχνει την κράτηση μόνο στον ιδιοκτήτη του καταστήματος. Αυτό διευκολύνει τον χρήστη, αλλά δεν
 * είναι προστασία: η εφαρμογή βρίσκεται στα χέρια του. Στην έκδοση online κάθε δήλωση την ελέγχει
 * ξανά ο server.
 */
public class BusinessBookingActivity extends AppCompatActivity {

    private ActivityBusinessBookingBinding binding;
    private BusinessBookingViewModel viewModel;

    public static Intent createIntent(Context context, int bookingId) {
        return new Intent(context, BusinessBookingActivity.class)
                .putExtra(BookingExtras.BOOKING_ID, bookingId);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        binding = ActivityBusinessBookingBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        ScreenInsets.apply(binding.getRoot(), binding.bottomBar);

        viewModel = new ViewModelProvider(this).get(BusinessBookingViewModel.class);

        binding.toolbar.setNavigationOnClickListener(
                view -> getOnBackPressedDispatcher().onBackPressed());
        binding.arrivedButton.setOnClickListener(view -> viewModel.changeStatus(
                BookingStatus.ARRIVED, R.string.business_arrived_done));
        binding.completedButton.setOnClickListener(view -> askToComplete());
        binding.noShowButton.setOnClickListener(view -> askForNoShow());
        binding.cancelButton.setOnClickListener(view -> askToCancel());

        viewModel.getBooking().observe(this, booking -> {
            if (booking == null) {
                finish();
            } else {
                show(booking);
            }
        });
        viewModel.isBusy().observe(this, this::showBusy);
        viewModel.getMessage().observe(this, this::showMessage);
        viewModel.getError().observe(this, error -> {
            if (error != null) {
                viewModel.clearError();
                FailureDialog.show(this, error,
                        R.string.business_failed, R.string.business_not_confirmed);
            }
        });
    }

    /** Όσο η οθόνη ήταν κρυμμένη μπορεί να έφτασε η ώρα του ραντεβού. */
    @Override
    protected void onStart() {
        super.onStart();
        show(viewModel.getBooking().getValue());
    }

    private void show(Booking booking) {
        if (booking == null) {
            return;
        }
        LocalDateTime now = viewModel.getNow();
        String customer = booking.record.customerName;
        binding.initialsText.setText(Formatters.initials(customer));
        binding.customerName.setText(customer);
        binding.codeText.setText(getString(R.string.text_with_dot,
                BookingTexts.code(this, booking), booking.branch.name));
        binding.dateText.setText(Formatters.longDate(booking.getStart().toLocalDate()));
        binding.timeText.setText(Formatters.timeRange(
                booking.getStart().toLocalTime(), booking.getEnd().toLocalTime()));
        binding.durationText.setText(Formatters.minutes(this, booking.getDurationMinutes()));
        BookingTexts.showStatus(binding.statusText, booking, now);
        BookingRows.showServices(binding.serviceRows, booking);
        BookingRows.showAmounts(binding.amountRows, booking);
        showActions(booking, now);
        binding.content.setVisibility(View.VISIBLE);
    }

    /** Φαίνονται μόνο οι δηλώσεις που θα δεχόταν τώρα το repository. */
    private void showActions(Booking booking, LocalDateTime now) {
        boolean confirmed = booking.getStatus() == BookingStatus.CONFIRMED;
        boolean canArrive = isAllowed(booking, BookingStatus.ARRIVED, now);
        boolean canMissIt = isAllowed(booking, BookingStatus.NO_SHOW, now);
        setVisible(binding.arrivedButton, canArrive);
        setVisible(binding.arrivalNoteText, confirmed && !canArrive);
        setVisible(binding.completedButton, isAllowed(booking, BookingStatus.COMPLETED, now));
        setVisible(binding.noShowButton, canMissIt);
        // Μετά την έναρξη δεν έχει νόημα ακύρωση: ο πελάτης ή ήρθε ή δεν ήρθε.
        setVisible(binding.cancelButton, confirmed && !canMissIt);
    }

    private static boolean isAllowed(Booking booking, BookingStatus next, LocalDateTime now) {
        return BookingRules.findStatusError(
                booking.getStatus(), next, booking.getStart(), now) == null;
    }

    private static void setVisible(View view, boolean visible) {
        view.setVisibility(visible ? View.VISIBLE : View.GONE);
    }

    // ----- Δηλώσεις που δεν αναιρούνται: ζητούν πρώτα επιβεβαίωση -----

    private void askToComplete() {
        String remaining = Formatters.money(viewModel.getBooking().getValue().getRemainingCents());
        ask(R.string.business_completed_question,
                getString(R.string.business_completed_message, remaining),
                R.string.business_completed,
                () -> viewModel.changeStatus(
                        BookingStatus.COMPLETED, R.string.business_completed_done));
    }

    private void askForNoShow() {
        Booking booking = viewModel.getBooking().getValue();
        int refund = BookingRules.refundCents(
                booking.record.paidCents, booking.record.lateFeeCents, false);
        ask(R.string.business_no_show_question,
                getString(R.string.business_no_show_message,
                        Formatters.money(booking.record.paidCents - refund),
                        Formatters.money(refund)),
                R.string.business_no_show,
                () -> viewModel.changeStatus(
                        BookingStatus.NO_SHOW, R.string.business_no_show_done));
    }

    private void askToCancel() {
        String paid = Formatters.money(viewModel.getBooking().getValue().record.paidCents);
        ask(R.string.cancel_question, getString(R.string.business_cancel_message, paid),
                R.string.cancel_confirm, () -> viewModel.cancel(R.string.business_cancel_done));
    }

    private void ask(@StringRes int question, String message, @StringRes int confirmText,
                     Runnable onConfirm) {
        new MaterialAlertDialogBuilder(this)
                .setTitle(question)
                .setMessage(message)
                .setPositiveButton(confirmText, (dialog, which) -> onConfirm.run())
                .setNegativeButton(R.string.action_back, null)
                .show();
    }

    private void showBusy(boolean busy) {
        binding.progress.setVisibility(busy ? View.VISIBLE : View.INVISIBLE);
        binding.arrivedButton.setEnabled(!busy);
        binding.completedButton.setEnabled(!busy);
        binding.noShowButton.setEnabled(!busy);
        binding.cancelButton.setEnabled(!busy);
    }

    private void showMessage(Integer message) {
        if (message == null) {
            return;
        }
        viewModel.clearMessage();
        Snackbar.make(binding.getRoot(), message, Snackbar.LENGTH_LONG).show();
    }
}
