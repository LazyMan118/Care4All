package gr.care4all.app.ui.branch;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.widget.TextViewCompat;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.viewpager2.widget.ViewPager2;

import java.time.LocalDate;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import gr.care4all.app.R;
import gr.care4all.app.data.model.Branch;
import gr.care4all.app.data.model.BranchRating;
import gr.care4all.app.data.model.SpecialDays;
import gr.care4all.app.data.model.TimeRange;
import gr.care4all.app.databinding.ActivityBranchBinding;
import gr.care4all.app.search.SearchCriteria;
import gr.care4all.app.search.VisitPlan;
import gr.care4all.app.ui.common.BookingExtras;
import gr.care4all.app.ui.common.FavoriteViews;
import gr.care4all.app.ui.common.Formatters;
import gr.care4all.app.ui.common.OtherApps;
import gr.care4all.app.ui.common.ScreenInsets;
import gr.care4all.app.ui.common.SearchExtras;
import gr.care4all.app.ui.time.TimeSelectionActivity;

/** C08: στοιχεία, φωτογραφίες και υπηρεσίες ενός καταστήματος. */
public class BranchActivity extends AppCompatActivity {

    private ActivityBranchBinding binding;
    private BranchViewModel viewModel;
    private BranchServiceAdapter serviceAdapter;
    private BranchReviewAdapter reviewAdapter;

    /** Ανοίγει τις ώρες και κρατά την ημερομηνία αν ο πελάτης την άλλαξε εκεί. */
    private final ActivityResultLauncher<Intent> timeLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(), result -> {
                SearchCriteria returned = SearchExtras.readCriteria(result.getData());
                if (returned != null) {
                    viewModel.setDate(returned.getDate());
                }
            });

    /** Όποια οθόνη ανοίγει ένα κατάστημα χρησιμοποιεί αυτό το Intent, με τα ίδια πάντα extras. */
    public static Intent createIntent(Context context, int branchId, SearchCriteria criteria) {
        return new Intent(context, BranchActivity.class)
                .putExtra(BookingExtras.BRANCH_ID, branchId)
                .putExtra(SearchExtras.CRITERIA, criteria);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        binding = ActivityBranchBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        ScreenInsets.applyBehindPhoto(binding.getRoot(), binding.toolbar,
                binding.bookingBar.getRoot());

        viewModel = new ViewModelProvider(this).get(BranchViewModel.class);

        serviceAdapter = new BranchServiceAdapter(viewModel::toggleService);
        binding.servicesList.setLayoutManager(new LinearLayoutManager(this));
        binding.servicesList.setAdapter(serviceAdapter);
        reviewAdapter = new BranchReviewAdapter();
        binding.reviewsList.setLayoutManager(new LinearLayoutManager(this));
        binding.reviewsList.setAdapter(reviewAdapter);

        binding.toolbar.setNavigationOnClickListener(
                view -> getOnBackPressedDispatcher().onBackPressed());
        binding.favoriteButton.setOnClickListener(this::changeFavorite);
        binding.shareButton.setOnClickListener(view -> share());
        binding.moreReviewsButton.setOnClickListener(view -> viewModel.showAllReviews());
        binding.bookingBar.nextButton.setText(R.string.branch_choose_time);
        binding.bookingBar.nextButton.setOnClickListener(view -> openTimes());
        binding.photosPager.registerOnPageChangeCallback(new ViewPager2.OnPageChangeCallback() {
            @Override
            public void onPageSelected(int position) {
                showPhotoCount(position);
            }
        });

        viewModel.isMissing().observe(this, missing -> {
            if (missing) {
                Toast.makeText(this, R.string.branch_missing, Toast.LENGTH_LONG).show();
                finish();
            }
        });
        viewModel.getState().observe(this, this::show);
        viewModel.isFavorite().observe(this, favorite -> showFavorite());
    }

    /** Χρειάζεται δύο πληροφορίες, που έρχονται με όποια σειρά: το κατάστημα και τα αγαπημένα. */
    private void showFavorite() {
        BranchState state = viewModel.getState().getValue();
        Boolean favorite = viewModel.isFavorite().getValue();
        if (state != null && favorite != null) {
            FavoriteViews.show(binding.favoriteButton, favorite, state.branch.getName());
        }
    }

    private void changeFavorite(View button) {
        FavoriteViews.animatePress(button);
        if (!viewModel.toggleFavorite()) {
            FavoriteViews.showSignInMessage(binding.bookingBar.getRoot());
        }
    }

    /** Στέλνει όνομα, διεύθυνση, τις επιλεγμένες υπηρεσίες με την τιμή τους και σύνδεσμο χάρτη. */
    private void share() {
        BranchState state = viewModel.getState().getValue();
        List<String> lines = new ArrayList<>();
        lines.add(state.branch.getName());
        lines.add(state.branch.getAddress());
        if (state.hasSelection()) {
            List<String> names = new ArrayList<>();
            for (BranchServiceRow row : state.rows) {
                if (row.selected) {
                    names.add(row.service.getName());
                }
            }
            lines.add(getString(R.string.text_with_dot, String.join(", ", names),
                    Formatters.money(state.getTotalPriceCents())));
        }
        lines.add(OtherApps.mapLink(state.branch.getLocation()));
        lines.add(getString(R.string.branch_share_note));
        OtherApps.share(this, state.branch.getName(), String.join("\n", lines));
    }

    private void show(BranchState state) {
        showBranch(state.branch, state.criteria.getDate());
        showFavorite();
        // Από τον κατάλογο ή τον χάρτη ο πελάτης φτάνει εδώ χωρίς να έχει διαλέξει κάτι.
        binding.servicesTitle.setText(state.hasSelection()
                ? R.string.branch_your_services : R.string.branch_services);
        serviceAdapter.submitList(state.rows);
        showSpecialDays(state.specialDays);
        showFirstTime(state);
        showReviews(state);

        // Πριν από την πρώτη επιλογή το «0 €» θα έμοιαζε με τιμή.
        binding.bookingBar.totalText.setText(state.hasSelection()
                ? Formatters.money(state.getTotalPriceCents())
                : getString(R.string.services_none_selected));
        binding.bookingBar.totalDetailText.setText(state.hasSelection()
                ? Formatters.minutes(this, state.getTotalMinutes())
                : getString(R.string.branch_none_selected_hint));
        binding.bookingBar.nextButton.setEnabled(state.hasSelection());
    }

    private void showBranch(Branch branch, LocalDate date) {
        binding.collapsingToolbar.setTitle(branch.getName());
        binding.nameText.setText(branch.getName());
        BranchRating rating = branch.getRating();
        binding.ratingText.setText(getResources().getQuantityString(R.plurals.branch_rating,
                rating.getCount(), Formatters.rating(rating), rating.getCount()));
        binding.addressText.setText(branch.getAddress());
        binding.hoursText.setText(describeHours(branch, date));

        // Οι φωτογραφίες δεν αλλάζουν, άρα η συλλογή μένει στη σελίδα που βλέπει ο χρήστης.
        if (binding.photosPager.getAdapter() == null) {
            binding.photosPager.setAdapter(new PhotoAdapter(
                    branch.getPhotos(), branch.getName()));
            showPhotoCount(binding.photosPager.getCurrentItem());
        }
    }

    private void showPhotoCount(int position) {
        if (binding.photosPager.getAdapter() != null) {
            binding.photoCountText.setText(getString(R.string.branch_photo_count,
                    position + 1, binding.photosPager.getAdapter().getItemCount()));
        }
    }

    /** «Τρίτη 09:00 – 14:00 / 17:30 – 21:00» για την ημέρα που ζητά ο πελάτης. */
    private String describeHours(Branch branch, LocalDate date) {
        String day = date.getDayOfWeek().getDisplayName(
                TextStyle.FULL_STANDALONE, Locale.forLanguageTag("el-GR"));
        return day + " " + describeRanges(branch.getOpeningHours(date));
    }

    private String describeRanges(List<TimeRange> ranges) {
        List<String> texts = new ArrayList<>();
        for (TimeRange range : ranges) {
            texts.add(Formatters.timeRange(range.getStart(), range.getEnd()));
        }
        return texts.isEmpty() ? getString(R.string.branch_closed) : String.join(" / ", texts);
    }

    /** Μία γραμμή για κάθε αλλαγή, π.χ. «Πέμπτη 31 Δεκ 09:00 – 16:00» ή «1 Ιαν – 6 Ιαν κλειστά». */
    private void showSpecialDays(List<SpecialDays> specialDays) {
        List<String> lines = new ArrayList<>();
        for (SpecialDays days : specialDays) {
            lines.add(Formatters.dates(days.getFirst(), days.getLast())
                    + " " + describeRanges(days.getHours()));
        }
        binding.specialDaysText.setText(String.join("\n", lines));
        binding.specialDaysRow.setVisibility(lines.isEmpty() ? View.GONE : View.VISIBLE);
    }

    private void showReviews(BranchState state) {
        reviewAdapter.submitList(state.reviews);
        binding.reviewsSection.setVisibility(state.reviews.isEmpty() ? View.GONE : View.VISIBLE);
        binding.moreReviewsButton.setVisibility(state.hasMoreReviews() ? View.VISIBLE : View.GONE);
    }

    private void showFirstTime(BranchState state) {
        VisitPlan plan = state.firstPlan;
        SearchCriteria criteria = state.criteria;
        String text;
        if (!state.hasSelection()) {
            text = getString(R.string.branch_choose_services);
        } else if (plan == null && criteria.isWholeDay()) {
            text = getString(R.string.branch_no_time_day, Formatters.date(criteria.getDate()));
        } else if (plan == null) {
            text = getString(R.string.branch_no_time, Formatters.date(criteria.getDate()),
                    Formatters.timeRange(criteria.getStartTime(), criteria.getEndTime()));
        } else {
            text = Formatters.dateAndTimes(plan.getDate(), plan.getStart(), plan.getEnd());
        }
        binding.firstTimeText.setText(text);
        // Πράσινο μόνο όταν υπάρχει πράγματι ελεύθερη ώρα.
        binding.firstTimeText.setTextColor(
                getColor(plan == null ? R.color.text_primary : R.color.success));
        TextViewCompat.setCompoundDrawableTintList(binding.firstTimeText,
                getColorStateList(plan == null ? R.color.primary : R.color.success));
        binding.firstTimeCard.setCardBackgroundColor(
                getColor(plan == null ? R.color.primary_soft : R.color.success_soft));
    }

    private void openTimes() {
        BranchState state = viewModel.getState().getValue();
        timeLauncher.launch(TimeSelectionActivity.createIntent(
                this, state.branch.getId(), state.criteria));
    }
}
