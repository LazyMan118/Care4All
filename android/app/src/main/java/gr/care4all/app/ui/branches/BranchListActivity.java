package gr.care4all.app.ui.branches;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;

import androidx.activity.EdgeToEdge;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;

import java.util.Arrays;
import java.util.List;

import gr.care4all.app.R;
import gr.care4all.app.data.model.Branch;
import gr.care4all.app.data.model.ServiceCategory;
import gr.care4all.app.databinding.ActivityBranchListBinding;
import gr.care4all.app.search.BranchSort;
import gr.care4all.app.search.SearchOrigin;
import gr.care4all.app.ui.area.AreaActivity;
import gr.care4all.app.ui.branch.BranchActivity;
import gr.care4all.app.ui.common.BottomNavigation;
import gr.care4all.app.ui.common.BranchAdapter;
import gr.care4all.app.ui.common.CategoryChips;
import gr.care4all.app.ui.common.DefaultSearch;
import gr.care4all.app.ui.common.DirectoryExtras;
import gr.care4all.app.ui.common.FavoriteViews;
import gr.care4all.app.ui.common.OriginTexts;
import gr.care4all.app.ui.common.ScreenInsets;
import gr.care4all.app.ui.common.SearchExtras;
import gr.care4all.app.ui.common.SortDialog;
import gr.care4all.app.ui.common.SyncBanner;
import gr.care4all.app.ui.home.HomeActivity;
import gr.care4all.app.ui.map.MapActivity;

/**
 * Όλα τα δημοσιευμένα καταστήματα, για όποιον ξέρει ποιο ψάχνει ή θέλει απλώς να τα δει. Δεν ζητά
 * υπηρεσία, ημερομηνία ή ώρα. Αυτά τα διαλέγει ο πελάτης μέσα στο κατάστημα (C08).
 */
public class BranchListActivity extends AppCompatActivity {

    private ActivityBranchListBinding binding;
    private BranchListViewModel viewModel;
    private BranchAdapter adapter;
    private CategoryChips categoryChips;
    /** Κατηγορία, ταξινόμηση και σημείο της λίστας που φαίνεται τώρα. */
    private List<Object> shownFilters;
    private boolean startFromTop;

    private final ActivityResultLauncher<Intent> areaLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(), result -> {
                SearchOrigin origin = SearchExtras.readOrigin(result.getData());
                if (origin != null) {
                    viewModel.setOrigin(origin);
                }
            });

    /** Στον χάρτη ο χρήστης μπορεί να άλλαξε σημείο ή κατηγορία. Η λίστα τα ακολουθεί. */
    private final ActivityResultLauncher<Intent> mapLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(), result -> {
                SearchOrigin origin = SearchExtras.readOrigin(result.getData());
                if (origin != null) {
                    viewModel.setOrigin(origin);
                    viewModel.setCategory(DirectoryExtras.readCategory(result.getData()));
                }
            });

    /** @param category η κατηγορία που φαίνεται πρώτη ή null για όλα τα καταστήματα */
    public static Intent createIntent(Context context, SearchOrigin origin,
                                      @Nullable ServiceCategory category) {
        return DirectoryExtras.put(
                new Intent(context, BranchListActivity.class), origin, category);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        binding = ActivityBranchListBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        ScreenInsets.apply(binding.getRoot(), null);

        viewModel = new ViewModelProvider(this).get(BranchListViewModel.class);

        setUpList();
        setUpListeners();
        viewModel.getState().observe(this, this::show);
        viewModel.getFavoriteIds().observe(this, adapter::setFavoriteIds);
        SyncBanner.setUp(this, binding.syncBanner.getRoot());
    }

    private void setUpList() {
        adapter = new BranchAdapter(new BranchAdapter.OnBranchClickListener() {
            @Override
            public void onBranchClick(Branch branch) {
                startActivity(BranchActivity.createIntent(BranchListActivity.this,
                        branch.getId(), DefaultSearch.forBranch(branch)));
            }

            @Override
            public void onFavoriteClick(Branch branch, boolean favorite) {
                if (!viewModel.setFavorite(branch.getId(), favorite)) {
                    FavoriteViews.showSignInMessage(binding.bottomNavigation);
                }
            }
        });
        binding.branchesList.setLayoutManager(new LinearLayoutManager(this));
        binding.branchesList.setAdapter(adapter);
        // Με νέα ταξινόμηση αλλάζουν θέση όλες οι κάρτες. Αν κινούνταν, η λίστα δεν θα σταματούσε
        // πάντα στην αρχή της.
        binding.branchesList.setItemAnimator(null);
    }

    private void setUpListeners() {
        binding.toolbar.setNavigationOnClickListener(
                view -> getOnBackPressedDispatcher().onBackPressed());
        binding.viewToggle.getRoot().check(R.id.listButton);
        binding.viewToggle.mapButton.setOnClickListener(view -> showMap());
        categoryChips = new CategoryChips(binding.categoryRow, viewModel::setCategory);
        binding.sortButton.setOnClickListener(view -> chooseSort());
        binding.originButton.setOnClickListener(view -> areaLauncher.launch(
                AreaActivity.createIntent(this, viewModel.getOrigin())));
        binding.emptyState.emptyIcon.setImageResource(R.drawable.ic_store);
        binding.emptyState.emptyTitle.setText(R.string.branches_empty);
        binding.emptyState.emptyButton.setText(R.string.branches_all);
        binding.emptyState.emptyButton.setOnClickListener(view -> viewModel.setCategory(null));
        BottomNavigation.setUp(this, binding.bottomNavigation, R.id.nav_home, () ->
                startActivity(HomeActivity.createIntent(this).putExtras(createResult())));
    }

    private void show(BranchListState state) {
        categoryChips.showForBranches(state.categories);
        categoryChips.check(state.category);
        binding.sortButton.setText(labelFor(state.sort));
        binding.originButton.setText(getString(
                R.string.map_from, OriginTexts.nameOf(this, state.origin)));
        int count = state.branches.size();
        binding.countText.setText(
                getResources().getQuantityString(R.plurals.branches_count, count, count));
        showBranches(state);
        showEmptyState(state);
        setResult(RESULT_OK, createResult());
    }

    /** Με νέα φίλτρα η λίστα ξεκινά από την αρχή. Μετά από περιστροφή μένει εκεί όπου ήταν. */
    private void showBranches(BranchListState state) {
        List<Object> filters = Arrays.asList(state.category, state.sort, state.origin);
        startFromTop |= shownFilters != null && !shownFilters.equals(filters);
        shownFilters = filters;

        adapter.setOrigin(state.origin);
        adapter.submitList(state.branches, () -> {
            if (startFromTop) {
                startFromTop = false;
                binding.branchesList.scrollToPosition(0);
            }
        });
    }

    /** Χωρίς κατηγορία η λίστα αδειάζει μόνο αν το κινητό δεν έχει συνδεθεί ποτέ με τον server. */
    private void showEmptyState(BranchListState state) {
        boolean empty = state.branches.isEmpty();
        boolean hasCategory = state.category != null;
        binding.branchesList.setVisibility(empty ? View.GONE : View.VISIBLE);
        binding.emptyState.getRoot().setVisibility(empty ? View.VISIBLE : View.GONE);
        binding.emptyState.emptyMessage.setText(hasCategory
                ? R.string.branches_empty_category : R.string.branches_empty_catalogue);
        binding.emptyState.emptyButton.setVisibility(hasCategory ? View.VISIBLE : View.GONE);
    }

    private void chooseSort() {
        BranchSort[] options = BranchSort.values();
        int[] labels = Arrays.stream(options).mapToInt(BranchListActivity::labelFor).toArray();
        SortDialog.show(this, labels, viewModel.getSort().ordinal(),
                position -> viewModel.setSort(options[position]));
    }

    @StringRes
    private static int labelFor(BranchSort sort) {
        switch (sort) {
            case BEST_RATING:
                return R.string.sort_rating;
            case NAME:
                return R.string.sort_name;
            case SHORTEST_DISTANCE:
            default:
                return R.string.sort_distance;
        }
    }

    private void showMap() {
        if (DirectoryExtras.isSwitched(getIntent())) {
            finish(); // Ο χάρτης είναι ακριβώς από κάτω.
            return;
        }
        mapLauncher.launch(DirectoryExtras.markSwitched(MapActivity.createIntentForAll(
                this, viewModel.getOrigin(), viewModel.getCategory())));
        // Όταν ο χρήστης επιστρέψει εδώ, σημειωμένη πρέπει να είναι πάλι η «Λίστα».
        binding.viewToggle.getRoot().check(R.id.listButton);
    }

    /** Όσα μαθαίνει η προηγούμενη οθόνη: η αρχική, η αναζήτηση ή ο χάρτης. */
    private Intent createResult() {
        return DirectoryExtras.put(new Intent(), viewModel.getOrigin(), viewModel.getCategory());
    }
}
