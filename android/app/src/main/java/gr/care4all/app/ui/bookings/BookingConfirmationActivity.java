package gr.care4all.app.ui.bookings;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.view.animation.OvershootInterpolator;

import androidx.activity.EdgeToEdge;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;

import gr.care4all.app.R;
import gr.care4all.app.data.local.Booking;
import gr.care4all.app.data.local.BookingItemEntity;
import gr.care4all.app.databinding.ActivityBookingConfirmationBinding;
import gr.care4all.app.databinding.ViewLabelValueBinding;
import gr.care4all.app.notifications.BookingNotifications;
import gr.care4all.app.ui.common.BookingExtras;
import gr.care4all.app.ui.common.Formatters;
import gr.care4all.app.ui.common.LabelRows;
import gr.care4all.app.ui.common.Photos;
import gr.care4all.app.ui.common.ScreenInsets;
import gr.care4all.app.ui.home.HomeActivity;

/** C11: δείχνει την κράτηση όπως αποθηκεύτηκε, μετά από νέα κράτηση ή αλλαγή ώρας. */
public class BookingConfirmationActivity extends AppCompatActivity {

    private static final long BADGE_DURATION = 350;

    private ActivityBookingConfirmationBinding binding;
    private BookingViewModel viewModel;
    private boolean timeChanged;

    private final ActivityResultLauncher<String> permissionLauncher = registerForActivityResult(
            new ActivityResultContracts.RequestPermission(), granted -> notifyOnce());

    /**
     * Ανοίγει την επιβεβαίωση ακριβώς πάνω από την αρχική. Οι οθόνες της κράτησης κλείνουν, οπότε
     * το Back δεν μπορεί να οδηγήσει πίσω στη σύνοψη και σε δεύτερη υποβολή.
     */
    public static void open(Context context, int bookingId, boolean timeChanged) {
        Intent confirmation = new Intent(context, BookingConfirmationActivity.class)
                .putExtra(BookingExtras.BOOKING_ID, bookingId)
                .putExtra(BookingExtras.TIME_CHANGED, timeChanged);
        context.startActivities(new Intent[]{HomeActivity.createIntent(context), confirmation});
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        binding = ActivityBookingConfirmationBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        ScreenInsets.apply(binding.getRoot(), binding.bottomBar);

        timeChanged = getIntent().getBooleanExtra(BookingExtras.TIME_CHANGED, false);
        binding.titleText.setText(timeChanged
                ? R.string.confirmation_changed_title : R.string.confirmation_title);
        // Από κάτω βρίσκεται πάντα η αρχική, άρα για να πάμε εκεί αρκεί να κλείσουμε.
        binding.toolbar.setOnMenuItemClickListener(item -> {
            finish();
            return true;
        });
        binding.homeButton.setOnClickListener(view -> finish());
        binding.myBookingsButton.setOnClickListener(view -> {
            startActivity(new Intent(this, BookingsActivity.class));
            finish();
        });

        viewModel = new ViewModelProvider(this).get(BookingViewModel.class);
        viewModel.getBooking().observe(this, booking -> {
            show(booking);
            notifyOnce();
        });

        if (savedInstanceState == null) {
            showBadgeGrowing();
            // Τώρα ο χρήστης έχει ραντεβού, άρα καταλαβαίνει γιατί ζητάμε άδεια για ειδοποιήσεις.
            if (!BookingNotifications.checkPermission(this)) {
                BookingNotifications.askForPermission(permissionLauncher);
            }
        }
    }

    /** Μία φορά, όχι σε κάθε περιστροφή. Αν το κινητό έχει κλειστά τα εφέ, φαίνεται αμέσως. */
    private void showBadgeGrowing() {
        binding.successBadge.setAlpha(0f);
        binding.successBadge.setScaleX(0.6f);
        binding.successBadge.setScaleY(0.6f);
        binding.successBadge.animate().alpha(1f).scaleX(1f).scaleY(1f)
                .setDuration(BADGE_DURATION).setInterpolator(new OvershootInterpolator());
    }

    /** Χωρίς άδεια δεν γίνεται τίποτα: η κράτηση υπάρχει και φαίνεται στις κρατήσεις. */
    private void notifyOnce() {
        Booking booking = viewModel.getBooking().getValue();
        if (booking != null && !viewModel.isNotified() && BookingNotifications.checkPermission(this)) {
            BookingNotifications.showConfirmation(this, booking, timeChanged);
            viewModel.setNotified();
        }
    }

    private void show(Booking booking) {
        if (booking == null) {
            return;
        }
        binding.whenText.setText(getString(R.string.date_at_time,
                Formatters.longDate(booking.getStart().toLocalDate()),
                Formatters.time(booking.getStart().toLocalTime())));
        Photos.showLarge(binding.photo, booking.branch.photo);
        binding.nameText.setText(booking.branch.name);
        binding.addressText.setText(booking.branch.address);

        binding.bookingRows.removeAllViews();
        for (BookingItemEntity item : booking.getItemsInOrder()) {
            LabelRows.add(binding.bookingRows, item.serviceName, item.employeeName,
                    Formatters.timeRange(item.startsAt.toLocalTime(), item.endsAt.toLocalTime()));
        }
        LabelRows.add(binding.bookingRows,
                getString(R.string.confirmation_remaining,
                        Formatters.money(booking.record.paidCents)),
                null, Formatters.money(booking.getRemainingCents()));
        ViewLabelValueBinding code = LabelRows.add(binding.bookingRows,
                getString(R.string.confirmation_code), null, booking.getCode());
        LabelRows.emphasize(code);
        binding.bookingCard.setVisibility(View.VISIBLE);
    }
}
