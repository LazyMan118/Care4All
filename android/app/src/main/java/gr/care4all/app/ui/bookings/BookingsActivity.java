package gr.care4all.app.ui.bookings;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.annotation.StringRes;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.tabs.TabLayout;

import java.util.List;

import gr.care4all.app.R;
import gr.care4all.app.booking.BookingGroup;
import gr.care4all.app.data.local.Booking;
import gr.care4all.app.databinding.ActivityBookingsBinding;
import gr.care4all.app.ui.account.SignInActivity;
import gr.care4all.app.ui.branch.BranchActivity;
import gr.care4all.app.ui.common.BottomNavigation;
import gr.care4all.app.ui.common.OtherApps;
import gr.care4all.app.ui.common.ScreenInsets;
import gr.care4all.app.ui.common.SyncBanner;
import gr.care4all.app.ui.services.ServiceSelectionActivity;

/** C12: επόμενες, προηγούμενες και ακυρωμένες κρατήσεις. */
public class BookingsActivity extends AppCompatActivity {

    private ActivityBookingsBinding binding;
    private BookingsViewModel viewModel;
    private BookingAdapter adapter;

    private final BookingAdapter.BookingActions actions = new BookingAdapter.BookingActions() {
        @Override
        public void openDetails(Booking booking) {
            startActivity(BookingDetailsActivity.createIntent(
                    BookingsActivity.this, booking.getId()));
        }

        @Override
        public void openDirections(Booking booking) {
            OtherApps.openDirections(binding.newSearchButton,
                    booking.branch.getLocation(), booking.branch.name);
        }

        @Override
        public void review(Booking booking) {
            startActivity(ReviewActivity.createIntent(BookingsActivity.this, booking.getId()));
        }

        @Override
        public void repeat(Booking booking) {
            startActivity(BranchActivity.createIntent(BookingsActivity.this,
                    booking.record.branchId, viewModel.createRepeatCriteria(booking)));
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        binding = ActivityBookingsBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        ScreenInsets.apply(binding.getRoot(), null);

        viewModel = new ViewModelProvider(this).get(BookingsViewModel.class);

        binding.toolbar.setNavigationOnClickListener(
                view -> getOnBackPressedDispatcher().onBackPressed());
        BottomNavigation.setUp(this, binding.bottomNavigation, R.id.nav_bookings,
                () -> binding.bookingsList.smoothScrollToPosition(0));
        setUpTabs();
        setUpNewSearchButton();

        // Ένας adapter για όλη τη ζωή της οθόνης. Με νέο κάθε φορά, η λίστα θα γύριζε στην αρχή
        // μετά από κάθε επιστροφή από τα στοιχεία μιας κράτησης.
        adapter = new BookingAdapter(actions);
        binding.bookingsList.setLayoutManager(new LinearLayoutManager(this));
        binding.bookingsList.setItemAnimator(null);
        binding.bookingsList.setAdapter(adapter);
        viewModel.getUserId().observe(this, userId -> showBookings());
        viewModel.getServices().observe(this, services -> showBookings());
        viewModel.getVisibleBookings().observe(this, bookings -> showBookings());
        SyncBanner.setUp(this, binding.syncBanner.getRoot());
    }

    @Override
    protected void onStart() {
        super.onStart();
        viewModel.update();
    }

    private void setUpTabs() {
        // Πρώτα η αποθηκευμένη καρτέλα και μετά ο listener, για να μην ακούσει τη δική μας επιλογή.
        binding.tabs.selectTab(binding.tabs.getTabAt(viewModel.getGroup().getValue().ordinal()));
        binding.tabs.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override
            public void onTabSelected(TabLayout.Tab tab) {
                viewModel.showGroup(BookingGroup.values()[tab.getPosition()]);
                binding.bookingsList.scrollToPosition(0);
            }

            @Override
            public void onTabUnselected(TabLayout.Tab tab) {
            }

            @Override
            public void onTabReselected(TabLayout.Tab tab) {
                binding.bookingsList.smoothScrollToPosition(0);
            }
        });
    }

    /** Καθώς ο χρήστης κατεβαίνει στη λίστα, από το κουμπί μένει μόνο το εικονίδιο. */
    private void setUpNewSearchButton() {
        binding.newSearchButton.setOnClickListener(
                view -> startActivity(new Intent(this, ServiceSelectionActivity.class)));
        binding.bookingsList.addOnScrollListener(new RecyclerView.OnScrollListener() {
            @Override
            public void onScrolled(@NonNull RecyclerView list, int dx, int dy) {
                if (dy > 0) {
                    binding.newSearchButton.shrink();
                } else if (dy < 0) {
                    binding.newSearchButton.extend();
                }
            }
        });
    }

    private void showBookings() {
        List<Booking> bookings = viewModel.getVisibleBookings().getValue();
        if (bookings == null) {
            return;
        }
        adapter.show(bookings, viewModel.getServices().getValue(), viewModel.getNow());
        binding.emptyState.getRoot().setVisibility(bookings.isEmpty() ? View.VISIBLE : View.GONE);
        boolean guest = viewModel.isGuest();
        BookingGroup group = viewModel.getGroup().getValue();
        binding.emptyState.emptyIcon.setImageResource(R.drawable.ic_calendar);
        binding.emptyState.emptyTitle.setText(
                guest ? R.string.bookings_guest : emptyTitleFor(group));
        binding.emptyState.emptyMessage.setText(
                guest ? R.string.bookings_guest_message : emptyMessageFor(group));
        // Μία κύρια ενέργεια τη φορά: ο επισκέπτης συνδέεται, ο συνδεδεμένος κλείνει το επόμενο
        // ραντεβού. Στις άλλες καρτέλες το κουμπί θα σκέπαζε τα κουμπιά των καρτών.
        binding.newSearchButton.setVisibility(
                !guest && group == BookingGroup.UPCOMING ? View.VISIBLE : View.GONE);
        binding.emptyState.emptyButton.setVisibility(guest ? View.VISIBLE : View.GONE);
        binding.emptyState.emptyButton.setText(R.string.action_sign_in);
        binding.emptyState.emptyButton.setOnClickListener(
                view -> startActivity(SignInActivity.createIntent(this)));
    }

    @StringRes
    private static int emptyTitleFor(BookingGroup group) {
        switch (group) {
            case HISTORY:
                return R.string.bookings_empty_history;
            case CANCELLED:
                return R.string.bookings_empty_cancelled;
            case UPCOMING:
            default:
                return R.string.bookings_empty_upcoming;
        }
    }

    @StringRes
    private static int emptyMessageFor(BookingGroup group) {
        switch (group) {
            case HISTORY:
                return R.string.bookings_empty_history_message;
            case CANCELLED:
                return R.string.bookings_empty_cancelled_message;
            case UPCOMING:
            default:
                return R.string.bookings_empty_upcoming_message;
        }
    }
}
