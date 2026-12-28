package gr.care4all.app.ui.results;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;

import androidx.activity.EdgeToEdge;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.DrawableRes;
import androidx.annotation.StringRes;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;

import java.util.Arrays;
import java.util.List;

import gr.care4all.app.R;
import gr.care4all.app.data.model.Branch;
import gr.care4all.app.databinding.ActivitySearchResultsBinding;
import gr.care4all.app.databinding.ItemLinkCardBinding;
import gr.care4all.app.search.FilterSuggestion;
import gr.care4all.app.search.SearchCriteria;
import gr.care4all.app.search.SearchOrigin;
import gr.care4all.app.search.SearchOutcome;
import gr.care4all.app.search.SearchResult;
import gr.care4all.app.search.SortOption;
import gr.care4all.app.ui.branch.BranchActivity;
import gr.care4all.app.ui.common.BottomNavigation;
import gr.care4all.app.ui.common.FavoriteViews;
import gr.care4all.app.ui.common.Formatters;
import gr.care4all.app.ui.common.LinkCard;
import gr.care4all.app.ui.common.OriginTexts;
import gr.care4all.app.ui.common.ScreenInsets;
import gr.care4all.app.ui.common.SearchExtras;
import gr.care4all.app.ui.common.SortDialog;
import gr.care4all.app.ui.common.SyncBanner;
import gr.care4all.app.ui.home.HomeActivity;
import gr.care4all.app.ui.map.MapActivity;

/** C06: τα καταστήματα που καλύπτουν ολόκληρη την επίσκεψη. */
public class SearchResultsActivity extends AppCompatActivity {

    private ActivitySearchResultsBinding binding;
    private SearchResultsViewModel viewModel;
    private ResultAdapter adapter;

    /** Ο χάρτης δείχνει τα ίδια αποτελέσματα. Αν αλλάξει εκεί το σημείο, αλλάζει και η λίστα. */
    private final ActivityResultLauncher<Intent> mapLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(), result -> {
                SearchCriteria returned = SearchExtras.readCriteria(result.getData());
                if (returned != null) {
                    SearchOrigin oldOrigin = viewModel.getCriteria().getValue().getOrigin();
                    viewModel.setCriteria(returned);
                    if (!returned.getOrigin().equals(oldOrigin)) {
                        binding.scrollView.scrollTo(0, 0);
                    }
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        binding = ActivitySearchResultsBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        ScreenInsets.apply(binding.getRoot(), null);

        viewModel = new ViewModelProvider(this).get(SearchResultsViewModel.class);

        adapter = new ResultAdapter(new ResultAdapter.OnResultClickListener() {
            @Override
            public void onResultClick(SearchResult result) {
                startActivity(BranchActivity.createIntent(SearchResultsActivity.this,
                        result.getBranch().getId(), viewModel.getCriteria().getValue()));
            }

            @Override
            public void onFavoriteClick(Branch branch, boolean favorite) {
                if (!viewModel.setFavorite(branch.getId(), favorite)) {
                    FavoriteViews.showSignInMessage(binding.bottomNavigation);
                }
            }
        });
        binding.resultsList.setLayoutManager(new LinearLayoutManager(this));
        binding.resultsList.setAdapter(adapter);

        setUpListeners();
        observeViewModel();
        SyncBanner.setUp(this, binding.syncBanner.getRoot());
    }

    private void setUpListeners() {
        binding.toolbar.setNavigationOnClickListener(view -> returnToFilters());
        binding.toolbar.setOnMenuItemClickListener(item -> {
            returnToFilters();
            return true;
        });
        binding.otherTimeCard.setOnClickListener(view -> returnToFilters());
        binding.emptyChangeFiltersButton.setOnClickListener(view -> returnToFilters());
        binding.sortButton.setOnClickListener(view -> chooseSortOption());
        binding.viewToggle.getRoot().check(R.id.listButton);
        binding.viewToggle.mapButton.setOnClickListener(view -> openMap());
        BottomNavigation.setUp(this, binding.bottomNavigation, R.id.nav_home, this::openHome);
    }

    private void observeViewModel() {
        viewModel.getCriteria().observe(this, criteria -> {
            showCriteria(criteria);
            showServiceNames();
            setResult(RESULT_OK, SearchExtras.resultWith(criteria));
        });
        viewModel.getServices().observe(this, services -> showServiceNames());
        viewModel.getOutcome().observe(this, this::showOutcome);
        viewModel.getSuggestions().observe(this, this::showSuggestions);
        viewModel.getFavoriteIds().observe(this, adapter::setFavoriteIds);
    }

    private void showCriteria(SearchCriteria criteria) {
        binding.limitsText.setText(getString(R.string.results_limits,
                Formatters.money(criteria.getMaxCostCents()),
                Formatters.distance(criteria.getRadiusMeters())));
        binding.whenText.setText(Formatters.when(this, criteria));
        binding.sortButton.setText(labelFor(criteria.getSortOption()));

        SearchOrigin origin = criteria.getOrigin();
        binding.originText.setText(OriginTexts.nameOf(this, origin));
        binding.originText.setVisibility(origin.getSource() == SearchOrigin.Source.DEFAULT
                ? View.GONE : View.VISIBLE);
    }

    private void showServiceNames() {
        if (viewModel.getServices().getValue() != null) {
            binding.servicesText.setText(Formatters.serviceNames(viewModel.getServices().getValue(),
                    viewModel.getCriteria().getValue().getServiceIds()));
        }
    }

    private void showOutcome(SearchOutcome outcome) {
        int available = outcome.getResults().size();
        int candidates = outcome.getCandidateCount();
        boolean empty = available == 0;

        adapter.submitList(outcome.getResults());
        binding.countText.setText(getString(R.string.results_count, available, candidates));
        binding.sortButton.setVisibility(empty ? View.GONE : View.VISIBLE);
        binding.resultsContent.setVisibility(empty ? View.GONE : View.VISIBLE);
        binding.emptyState.setVisibility(empty ? View.VISIBLE : View.GONE);
        if (empty) {
            binding.emptyMessage.setText(candidates == 0
                    ? getString(R.string.empty_no_candidates)
                    : getResources().getQuantityString(
                            R.plurals.empty_with_candidates, candidates, candidates));
        }
    }

    /** Μία κάρτα για κάθε αλλαγή που φέρνει αποτελέσματα. Με ένα πάτημα γεμίζει η λίστα. */
    private void showSuggestions(List<FilterSuggestion> suggestions) {
        binding.suggestionCards.removeAllViews();
        for (FilterSuggestion suggestion : suggestions) {
            int count = suggestion.getResultCount();
            LinkCard.show(
                    ItemLinkCardBinding.inflate(getLayoutInflater(), binding.suggestionCards, true),
                    iconFor(suggestion.getFilter()), describe(suggestion),
                    getResources().getQuantityString(R.plurals.suggestion_results, count, count),
                    () -> viewModel.setCriteria(suggestion.getCriteria()));
        }
    }

    @DrawableRes
    private static int iconFor(FilterSuggestion.Filter filter) {
        switch (filter) {
            case TIME:
                return R.drawable.ic_clock;
            case RADIUS:
                return R.drawable.ic_map_pin;
            case COST:
            default:
                return R.drawable.ic_wallet;
        }
    }

    private String describe(FilterSuggestion suggestion) {
        SearchCriteria criteria = suggestion.getCriteria();
        switch (suggestion.getFilter()) {
            case TIME:
                return getString(R.string.suggestion_whole_day);
            case RADIUS:
                return getString(R.string.suggestion_radius,
                        Formatters.distance(criteria.getRadiusMeters()));
            case COST:
            default:
                return getString(R.string.suggestion_cost,
                        Formatters.money(criteria.getMaxCostCents()));
        }
    }

    private void chooseSortOption() {
        SortOption[] options = SortOption.values();
        int[] labels = Arrays.stream(options).mapToInt(SearchResultsActivity::labelFor).toArray();
        SortDialog.show(this, labels, viewModel.getCriteria().getValue().getSortOption().ordinal(),
                position -> viewModel.setSortOption(options[position]));
    }

    @StringRes
    private static int labelFor(SortOption option) {
        switch (option) {
            case EARLIEST_TIME:
                return R.string.sort_time;
            case SHORTEST_DISTANCE:
                return R.string.sort_distance;
            case LOWEST_PRICE:
            default:
                return R.string.sort_price;
        }
    }

    private void openMap() {
        mapLauncher.launch(MapActivity.createIntent(this, viewModel.getCriteria().getValue()));
        // Όταν ο χρήστης επιστρέψει εδώ, σημειωμένη πρέπει να είναι πάλι η «Λίστα».
        binding.viewToggle.getRoot().check(R.id.listButton);
    }

    private void returnToFilters() {
        getOnBackPressedDispatcher().onBackPressed();
    }

    /** Η αρχική κρατά τα κριτήρια για την επόμενη αναζήτηση. */
    private void openHome() {
        startActivity(HomeActivity.createIntent(this)
                .putExtra(SearchExtras.CRITERIA, viewModel.getCriteria().getValue()));
    }
}
