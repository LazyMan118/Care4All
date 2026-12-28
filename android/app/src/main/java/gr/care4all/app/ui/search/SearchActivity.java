package gr.care4all.app.ui.search;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;

import androidx.activity.EdgeToEdge;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.ConcatAdapter;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.Collections;

import gr.care4all.app.R;
import gr.care4all.app.data.model.Branch;
import gr.care4all.app.data.model.Service;
import gr.care4all.app.databinding.ActivitySearchBinding;
import gr.care4all.app.search.SearchCriteria;
import gr.care4all.app.ui.branch.BranchActivity;
import gr.care4all.app.ui.branches.BranchListActivity;
import gr.care4all.app.ui.common.BranchAdapter;
import gr.care4all.app.ui.common.DefaultSearch;
import gr.care4all.app.ui.common.FavoriteViews;
import gr.care4all.app.ui.common.LinkCard;
import gr.care4all.app.ui.common.RecentSearchChips;
import gr.care4all.app.ui.common.ScreenInsets;
import gr.care4all.app.ui.common.SearchExtras;
import gr.care4all.app.ui.common.SyncBanner;
import gr.care4all.app.ui.services.ServiceSelectionActivity;

/**
 * Η αναζήτηση της αρχικής. Το ίδιο πεδίο εξυπηρετεί όποιον ξέρει τι θέλει να κάνει και όποιον ξέρει
 * σε ποιο κατάστημα θέλει να πάει, γι' αυτό τα αποτελέσματα έχουν δύο ενότητες.
 */
public class SearchActivity extends AppCompatActivity {

    private ActivitySearchBinding binding;
    private SearchViewModel viewModel;
    private SectionTitleAdapter servicesTitle;
    private FoundServiceAdapter servicesAdapter;
    private SectionTitleAdapter branchesTitle;
    private BranchAdapter branchesAdapter;
    private String shownText;

    /** Όσα επέλεξε ο χρήστης στις υπηρεσίες ή στον κατάλογο περνούν από εδώ και στην αρχική. */
    private final ActivityResultLauncher<Intent> nextScreenLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> viewModel.setCriteria(SearchExtras.withChangesOf(
                    result.getData(), viewModel.getCriteria().getValue())));

    public static Intent createIntent(Context context, SearchCriteria criteria) {
        return new Intent(context, SearchActivity.class).putExtra(SearchExtras.CRITERIA, criteria);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        binding = ActivitySearchBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        ScreenInsets.apply(binding.getRoot(), binding.content);

        viewModel = new ViewModelProvider(this).get(SearchViewModel.class);

        setUpInput();
        setUpResults();
        setUpStartContent();
        observeViewModel();
        SyncBanner.setUp(this, binding.syncBanner.getRoot());

        boolean firstOpening = savedInstanceState == null;
        if (firstOpening) {
            binding.searchInput.requestFocus();
        }
    }

    // ----- Πεδίο αναζήτησης -----

    private void setUpInput() {
        binding.toolbar.setNavigationOnClickListener(
                view -> getOnBackPressedDispatcher().onBackPressed());
        // Επαναφέρουμε το κείμενο πριν μπει ο listener.
        binding.searchInput.setText(viewModel.getText());
        binding.searchInput.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence text, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence text, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable text) {
                viewModel.setText(text.toString());
            }
        });
        // Τα αποτελέσματα φαίνονται ήδη. Ο φακός του πληκτρολογίου απλώς το κλείνει.
        binding.searchInput.setOnEditorActionListener((view, actionId, event) -> {
            hideKeyboard();
            return true;
        });
    }

    private void write(String text) {
        binding.searchInput.setText(text);
        binding.searchInput.setSelection(text.length());
    }

    private void hideKeyboard() {
        WindowCompat.getInsetsController(getWindow(), binding.searchInput)
                .hide(WindowInsetsCompat.Type.ime());
    }

    // ----- Αποτελέσματα -----

    private void setUpResults() {
        servicesTitle = new SectionTitleAdapter(
                R.string.search_services, viewModel::showAllServices);
        servicesAdapter = new FoundServiceAdapter(this::openService);
        branchesTitle = new SectionTitleAdapter(R.string.search_branches, null);
        branchesAdapter = new BranchAdapter(new BranchAdapter.OnBranchClickListener() {
            @Override
            public void onBranchClick(Branch branch) {
                openBranch(branch);
            }

            @Override
            public void onFavoriteClick(Branch branch, boolean favorite) {
                if (!viewModel.setFavorite(branch.getId(), favorite)) {
                    FavoriteViews.showSignInMessage(binding.content);
                }
            }
        });
        binding.resultsList.setLayoutManager(new LinearLayoutManager(this));
        // Τέσσερις μικρές λίστες εμφανίζονται ως μία, η μία κάτω από την άλλη.
        binding.resultsList.setAdapter(new ConcatAdapter(
                servicesTitle, servicesAdapter, branchesTitle, branchesAdapter));
        // Χωρίς animation, για να μην τρεμοπαίζουν οι κάρτες με κάθε γράμμα.
        binding.resultsList.setItemAnimator(null);
        binding.resultsList.addOnScrollListener(new RecyclerView.OnScrollListener() {
            @Override
            public void onScrollStateChanged(@NonNull RecyclerView list, int newState) {
                if (newState == RecyclerView.SCROLL_STATE_DRAGGING) {
                    hideKeyboard();
                }
            }
        });

        binding.emptyState.emptyIcon.setImageResource(R.drawable.ic_search_empty);
        binding.emptyState.emptyMessage.setText(R.string.search_empty_message);
        binding.emptyState.emptyButton.setText(R.string.branches_all);
        binding.emptyState.emptyButton.setOnClickListener(view -> openAllBranches());
    }

    private void observeViewModel() {
        viewModel.getState().observe(this, this::show);
        viewModel.getFavoriteIds().observe(this, branchesAdapter::setFavoriteIds);
        viewModel.getRecentSearches().observe(this, texts ->
                RecentSearchChips.show(binding.recentSection, texts, this::write));
        viewModel.getCriteria().observe(this, criteria -> {
            branchesAdapter.setOrigin(criteria.getOrigin());
            setResult(RESULT_OK, SearchExtras.resultWith(criteria));
        });
    }

    private void show(SearchState state) {
        boolean searching = !state.text.isEmpty();
        boolean found = !state.services.isEmpty() || !state.branches.isEmpty();
        binding.startContent.setVisibility(searching ? View.GONE : View.VISIBLE);
        binding.resultsList.setVisibility(searching && found ? View.VISIBLE : View.GONE);
        binding.emptyState.getRoot().setVisibility(
                searching && !found ? View.VISIBLE : View.GONE);
        binding.emptyState.emptyTitle.setText(getString(R.string.search_empty, state.text));

        showTitles(state);
        // Με νέο κείμενο ξεκινάμε από την αρχή. Μετά από περιστροφή η λίστα μένει εκεί που ήταν.
        boolean startFromTop = shownText != null && !shownText.equals(state.text);
        shownText = state.text;
        servicesAdapter.submitList(state.services);
        branchesAdapter.submitList(state.branches, () -> {
            if (startFromTop) {
                binding.resultsList.scrollToPosition(0);
            }
        });
    }

    private void showTitles(SearchState state) {
        if (state.services.isEmpty()) {
            servicesTitle.hide();
        } else {
            servicesTitle.show(state.hasMoreServices()
                    ? getString(R.string.search_all_services, state.foundServices) : "");
        }
        if (state.branches.isEmpty()) {
            branchesTitle.hide();
        } else {
            branchesTitle.show("");
        }
    }

    // ----- Πριν γράψει ο χρήστης -----

    private void setUpStartContent() {
        binding.recentSection.clearRecentButton.setOnClickListener(
                view -> viewModel.clearRecentSearches());
        LinkCard.show(binding.allBranchesCard, R.drawable.ic_store,
                getString(R.string.branches_all), getString(R.string.branches_all_subtitle),
                this::openAllBranches);
    }

    // ----- Επόμενη οθόνη -----

    /** Νέα αναζήτηση με μία υπηρεσία. Στην επόμενη οθόνη ο πελάτης μπορεί να προσθέσει κι άλλες. */
    private void openService(Service service) {
        viewModel.rememberChoice(service.getName());
        nextScreenLauncher.launch(ServiceSelectionActivity.createIntent(this,
                viewModel.getCriteria().getValue().withServiceIds(
                        Collections.singleton(service.getId())),
                service.getCategories().iterator().next()));
    }

    private void openBranch(Branch branch) {
        viewModel.rememberChoice(branch.getName());
        startActivity(BranchActivity.createIntent(
                this, branch.getId(), DefaultSearch.forBranch(branch)));
    }

    private void openAllBranches() {
        nextScreenLauncher.launch(BranchListActivity.createIntent(
                this, viewModel.getCriteria().getValue().getOrigin(), null));
    }
}
