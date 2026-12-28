package gr.care4all.app.ui.home;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;

import androidx.activity.EdgeToEdge;
import androidx.activity.OnBackPressedCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.IdRes;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.drawerlayout.widget.DrawerLayout;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.List;

import gr.care4all.app.BuildConfig;
import gr.care4all.app.R;
import gr.care4all.app.data.local.Booking;
import gr.care4all.app.data.model.Branch;
import gr.care4all.app.data.model.Service;
import gr.care4all.app.data.model.ServiceCategory;
import gr.care4all.app.data.model.User;
import gr.care4all.app.databinding.ActivityHomeBinding;
import gr.care4all.app.databinding.ViewDrawerHeaderBinding;
import gr.care4all.app.search.SearchOrigin;
import gr.care4all.app.ui.bookings.BookingsActivity;
import gr.care4all.app.ui.branch.BranchActivity;
import gr.care4all.app.ui.branches.BranchListActivity;
import gr.care4all.app.ui.business.BusinessCalendarActivity;
import gr.care4all.app.ui.common.BottomNavigation;
import gr.care4all.app.ui.common.Formatters;
import gr.care4all.app.ui.common.LinkCard;
import gr.care4all.app.ui.common.OriginTexts;
import gr.care4all.app.ui.common.Photos;
import gr.care4all.app.ui.common.ScreenInsets;
import gr.care4all.app.ui.common.SearchExtras;
import gr.care4all.app.ui.common.SyncBanner;
import gr.care4all.app.ui.favorites.FavoritesActivity;
import gr.care4all.app.ui.map.MapActivity;
import gr.care4all.app.ui.profile.ProfileActivity;
import gr.care4all.app.ui.search.SearchActivity;
import gr.care4all.app.ui.services.ServiceSelectionActivity;

/**
 * C01: η αρχική οθόνη. Από εδώ ξεκινούν οι τρεις τρόποι για να κλείσει κάποιος ραντεβού: από τις
 * υπηρεσίες, από ένα κατάστημα ή από τον χάρτη.
 */
public class HomeActivity extends AppCompatActivity {

    private ActivityHomeBinding binding;
    private HomeViewModel viewModel;

    /** Όσο το πλαϊνό μενού είναι ανοιχτό, το Back το κλείνει αντί να βγάζει από την εφαρμογή. */
    private final OnBackPressedCallback closeDrawerOnBack = new OnBackPressedCallback(false) {
        @Override
        public void handleOnBackPressed() {
            binding.drawerLayout.close();
        }
    };

    /** Ανοίγει την επόμενη οθόνη και κρατά τις επιλογές όταν ο χρήστης επιστρέψει. */
    private final ActivityResultLauncher<Intent> searchLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> keepChoicesFrom(result.getData()));

    /** Επιστρέφει στην υπάρχουσα αρχική οθόνη και κλείνει όσες βρίσκονται από πάνω της. */
    public static Intent createIntent(Context context) {
        return new Intent(context, HomeActivity.class)
                .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
    }

    /** Για την αποσύνδεση: κλείνει κάθε προηγούμενη οθόνη και ξεκινά από την αρχή. */
    public static Intent createFreshIntent(Context context) {
        return new Intent(context, HomeActivity.class)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        binding = ActivityHomeBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        ScreenInsets.apply(binding.mainContent, null);

        viewModel = new ViewModelProvider(this).get(HomeViewModel.class);

        setUpDrawer();
        Photos.showLarge(binding.heroPhoto, "shaving_brush_bowl");
        setUpListeners();
        setUpNearbyBranches();
        viewModel.getCategories().observe(this, categories -> binding.categoryList.setAdapter(
                new CategoryAdapter(categories, this::openServices)));
        SyncBanner.setUp(this, binding.syncBanner.getRoot());
        viewModel.getUser().observe(this, this::showUserInDrawer);
        viewModel.getDefaultRadiusKm().observe(this, viewModel::applyDefaultRadius);
        viewModel.getServices().observe(this, services -> showLastVisit());
        viewModel.getLastVisit().observe(this, visit -> showLastVisit());
    }

    /**
     * Μετά από περιστροφή το πλαϊνό μενού ξανανοίγει μόνο του, αλλά χωρίς να ειδοποιήσει τον
     * listener. Εδώ έχει ήδη επανέλθει, άρα ξέρουμε αν είναι ανοιχτό.
     */
    @Override
    protected void onPostCreate(Bundle savedInstanceState) {
        super.onPostCreate(savedInstanceState);
        closeDrawerOnBack.setEnabled(binding.drawerLayout.isOpen());
    }

    /** Καλείται αντί για την onCreate όταν η αρχική ήταν ήδη ανοιχτή (launchMode singleTop). */
    @Override
    protected void onNewIntent(@NonNull Intent intent) {
        super.onNewIntent(intent);
        keepChoicesFrom(intent);
    }

    private void keepChoicesFrom(Intent intent) {
        viewModel.setCriteria(SearchExtras.withChangesOf(intent, viewModel.getCriteria()));
    }

    // ----- Πλαϊνό μενού -----

    private void setUpDrawer() {
        ScreenInsets.applyToDrawer(binding.drawer, binding.drawer.getHeaderView(0));
        binding.menuButton.setOnClickListener(view -> binding.drawerLayout.open());
        binding.drawer.setNavigationItemSelectedListener(item -> {
            binding.drawerLayout.close();
            openFromDrawer(item.getItemId());
            return false;
        });
        binding.drawerLayout.addDrawerListener(new DrawerLayout.SimpleDrawerListener() {
            @Override
            public void onDrawerOpened(@NonNull View drawer) {
                closeDrawerOnBack.setEnabled(true);
            }

            @Override
            public void onDrawerClosed(@NonNull View drawer) {
                closeDrawerOnBack.setEnabled(false);
            }
        });
        getOnBackPressedDispatcher().addCallback(this, closeDrawerOnBack);
    }

    private void openFromDrawer(@IdRes int item) {
        if (item == R.id.drawer_map) {
            openMap();
        } else if (item == R.id.drawer_bookings) {
            startActivity(new Intent(this, BookingsActivity.class));
        } else if (item == R.id.drawer_favorites) {
            startActivity(new Intent(this, FavoritesActivity.class));
        } else if (item == R.id.drawer_profile) {
            startActivity(new Intent(this, ProfileActivity.class));
        } else if (item == R.id.drawer_calendar) {
            startActivity(new Intent(this, BusinessCalendarActivity.class));
        } else if (item == R.id.drawer_about) {
            new MaterialAlertDialogBuilder(this)
                    .setTitle(R.string.app_name)
                    .setMessage(getString(R.string.about_message, BuildConfig.VERSION_NAME))
                    .setPositiveButton(R.string.action_ok, null)
                    .show();
        }
    }

    private void showUserInDrawer(User user) {
        ViewDrawerHeaderBinding header = ViewDrawerHeaderBinding.bind(
                binding.drawer.getHeaderView(0));
        String name = user == null ? getString(R.string.profile_guest) : user.getName();
        header.initialsText.setText(Formatters.initials(name));
        header.userName.setText(name);
        header.userDetail.setText(user == null
                ? getString(R.string.profile_guest_detail) : user.getEmail());
        // Το ημερολόγιο υπάρχει μόνο για όσους έχουν επιχείρηση.
        binding.drawer.getMenu().findItem(R.id.drawer_business)
                .setVisible(user != null && user.isOwner());
    }

    // ----- Περιεχόμενο -----

    private void setUpListeners() {
        binding.searchCard.setOnClickListener(view -> searchLauncher.launch(
                SearchActivity.createIntent(this, viewModel.getCriteria())));
        binding.findAppointmentButton.setOnClickListener(
                view -> openServices(ServiceCategory.BARBER));
        binding.allBranchesButton.setOnClickListener(view -> searchLauncher.launch(
                BranchListActivity.createIntent(this, viewModel.getCriteria().getOrigin(), null)));
        binding.mapButton.setOnClickListener(view -> openMap());
        LinkCard.show(binding.quickSearchCard, R.drawable.ic_beard,
                getString(R.string.home_quick_search_title),
                getString(R.string.home_quick_search_subtitle), this::openQuickSearch);
        BottomNavigation.setUp(this, binding.bottomNavigation, R.id.nav_home,
                () -> binding.scrollView.smoothScrollTo(0, 0));
    }

    private void setUpNearbyBranches() {
        binding.nearbyList.setLayoutManager(
                new LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false));
        viewModel.getNearbyBranches().observe(this, branches -> {
            SearchOrigin origin = viewModel.getCriteria().getOrigin();
            binding.nearbyTitle.setText(OriginTexts.titleNear(this, origin));
            binding.nearbyList.setAdapter(
                    new NearbyBranchAdapter(branches, origin, this::openNearbyBranch));
        });
    }

    private void openNearbyBranch(Branch branch) {
        startActivity(BranchActivity.createIntent(
                this, branch.getId(), viewModel.getCriteriaFor(branch)));
    }

    /** Η κάρτα «Κλείσε ξανά» υπάρχει μόνο όταν ο χρήστης έχει ολοκληρωμένη επίσκεψη. */
    private void showLastVisit() {
        Booking visit = viewModel.getLastVisit().getValue();
        List<Service> catalog = viewModel.getServices().getValue();
        if (visit == null || catalog == null) {
            binding.repeatSection.setVisibility(View.GONE);
            return;
        }
        binding.repeatSection.setVisibility(View.VISIBLE);
        Photos.showSmall(binding.repeatSummary.summaryPhoto, visit.branch.photo);
        binding.repeatSummary.summaryName.setText(visit.branch.name);
        binding.repeatSummary.summaryDetail.setText(getString(R.string.text_with_dot,
                Formatters.serviceNames(catalog, visit),
                Formatters.money(visit.record.finalTotalCents)));
        // Ανοίγει το κατάστημα με τις ίδιες υπηρεσίες, σε σημερινές τιμές και νέες ώρες.
        binding.repeatCard.setOnClickListener(view -> startActivity(BranchActivity.createIntent(
                this, visit.record.branchId,
                viewModel.getCriteria().withServiceIds(visit.getServiceIds()))));
    }

    private void openServices(ServiceCategory category) {
        // Explicit Intent: ορίζουμε ακριβώς ποια Activity θα ανοίξει.
        searchLauncher.launch(ServiceSelectionActivity.createIntent(
                this, viewModel.getCriteria(), category));
    }

    /** Ανοίγει τις υπηρεσίες με το κούρεμα και τα γένια ήδη επιλεγμένα. */
    private void openQuickSearch() {
        viewModel.selectHaircutAndBeard();
        openServices(ServiceCategory.BARBER);
    }

    /** Όλα τα καταστήματα στον χάρτη, από το κουμπί «Χάρτης» και από το πλαϊνό μενού. */
    private void openMap() {
        searchLauncher.launch(MapActivity.createIntentForAll(
                this, viewModel.getCriteria().getOrigin(), null));
    }
}
