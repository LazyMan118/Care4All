package gr.care4all.app.ui.services;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;

import androidx.activity.EdgeToEdge;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.google.android.material.snackbar.Snackbar;

import java.util.Collections;
import java.util.List;
import java.util.Set;

import gr.care4all.app.R;
import gr.care4all.app.data.model.Service;
import gr.care4all.app.data.model.ServiceCategory;
import gr.care4all.app.databinding.ActivityServiceSelectionBinding;
import gr.care4all.app.search.SearchCriteria;
import gr.care4all.app.ui.common.CategoryChips;
import gr.care4all.app.ui.common.CategoryInfo;
import gr.care4all.app.ui.common.Formatters;
import gr.care4all.app.ui.common.RecentSearchChips;
import gr.care4all.app.ui.common.ScreenInsets;
import gr.care4all.app.ui.common.SearchExtras;
import gr.care4all.app.ui.filters.SearchFiltersActivity;

/** C04: ο πελάτης διαλέγει μία ή περισσότερες υπηρεσίες. */
public class ServiceSelectionActivity extends AppCompatActivity {

    private ActivityServiceSelectionBinding binding;
    private ServiceSelectionViewModel viewModel;
    private ServiceAdapter adapter;
    private CategoryChips categoryChips;
    private List<String> recentSearches = Collections.emptyList();

    /** Ανοίγει τα φίλτρα και παίρνει πίσω την ημερομηνία, την ώρα και τα όρια που ορίστηκαν εκεί. */
    private final ActivityResultLauncher<Intent> filtersLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(), result -> {
                SearchCriteria returned = SearchExtras.readCriteria(result.getData());
                if (returned != null) {
                    viewModel.setCriteria(returned);
                }
            });

    /**
     * @param criteria όσα έχει ήδη επιλέξει ο πελάτης, μαζί με τις υπηρεσίες
     * @param category ποιες υπηρεσίες φαίνονται πρώτες
     */
    public static Intent createIntent(Context context, SearchCriteria criteria,
                                      ServiceCategory category) {
        return new Intent(context, ServiceSelectionActivity.class)
                .putExtra(SearchExtras.CRITERIA, criteria)
                .putExtra(SearchExtras.CATEGORY, category);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        binding = ActivityServiceSelectionBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        ScreenInsets.apply(binding.getRoot(), binding.bottomBar);

        viewModel = new ViewModelProvider(this).get(ServiceSelectionViewModel.class);

        setUpList();
        setUpListeners();
        observeViewModel();
    }

    private void setUpList() {
        adapter = new ServiceAdapter(serviceId -> viewModel.toggleService(serviceId));
        binding.servicesList.setLayoutManager(new LinearLayoutManager(this));
        binding.servicesList.setAdapter(adapter);
        // Χωρίς animation, για να μην τρεμοπαίζει η γραμμή όταν αλλάζει το τετράγωνο.
        binding.servicesList.setItemAnimator(null);
    }

    private void setUpListeners() {
        // Ίδια διαδρομή με το κουμπί «πίσω» της συσκευής.
        binding.toolbar.setNavigationOnClickListener(
                view -> getOnBackPressedDispatcher().onBackPressed());

        // Επαναφέρουμε το κείμενο πριν μπει ο listener.
        binding.searchInput.setText(viewModel.getQuery().getValue());
        binding.searchInput.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence text, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence text, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable text) {
                viewModel.setQuery(text.toString());
            }
        });

        // Το «Τέλος» του πληκτρολογίου κρατά την αναζήτηση και το κλείνει (return false).
        binding.searchInput.setOnEditorActionListener((view, actionId, event) -> {
            viewModel.saveSearch();
            return false;
        });
        binding.recentSection.clearRecentButton.setOnClickListener(
                view -> viewModel.clearRecentSearches());
        categoryChips = new CategoryChips(binding.categoryRow, category -> {
            binding.searchInput.setText("");
            viewModel.setCategory(category);
        });

        binding.continueButton.setOnClickListener(view -> openFilters());
    }

    private void observeViewModel() {
        viewModel.getVisibleServices().observe(this, this::showServices);
        viewModel.getCategories().observe(this, categories -> {
            categoryChips.showForServices(categories);
            showHeading();
        });
        viewModel.getCategory().observe(this, category -> showHeading());
        viewModel.getQuery().observe(this, query -> {
            showHeading();
            showRecentSearches();
        });
        viewModel.getRecentSearches().observe(this, texts -> {
            recentSearches = texts;
            showRecentSearches();
        });
        viewModel.getServices().observe(this, services -> showSelection());
        viewModel.getCriteria().observe(this, criteria -> {
            showSelection();
            // Έτοιμο αποτέλεσμα για την προηγούμενη Activity, όποτε κι αν πατηθεί το «πίσω».
            setResult(RESULT_OK, SearchExtras.resultWith(criteria));
        });
    }

    /** Οι πρόσφατες αναζητήσεις χρησιμεύουν μόνο πριν αρχίσει ο χρήστης να γράφει. */
    private void showRecentSearches() {
        boolean writing = !viewModel.getQuery().getValue().isEmpty();
        RecentSearchChips.show(binding.recentSection,
                writing ? Collections.emptyList() : recentSearches, text -> {
                    binding.searchInput.setText(text);
                    binding.searchInput.setSelection(text.length());
                });
    }

    private void showServices(List<ServiceListItem> items) {
        adapter.submitList(items);
        binding.servicesCard.setVisibility(items.isEmpty() ? View.GONE : View.VISIBLE);
        binding.noMatchText.setVisibility(items.isEmpty() ? View.VISIBLE : View.GONE);
    }

    private void showHeading() {
        ServiceCategory category = viewModel.getCategory().getValue();
        if (viewModel.getQuery().getValue().trim().isEmpty()) {
            categoryChips.check(category);
            binding.sectionTitle.setText(CategoryInfo.of(category).heading);
        } else {
            categoryChips.clearCheck();
            binding.sectionTitle.setText(R.string.services_search_results);
        }
    }

    private void showSelection() {
        Set<Integer> selectedIds = viewModel.getCriteria().getValue().getServiceIds();
        List<Service> catalog = viewModel.getServices().getValue();
        if (selectedIds.isEmpty()) {
            binding.selectionCount.setText(R.string.services_none_selected);
            binding.selectionNames.setText(R.string.services_none_selected_hint);
        } else if (catalog != null) {
            binding.selectionCount.setText(getResources().getQuantityString(
                    R.plurals.services_selected, selectedIds.size(), selectedIds.size()));
            binding.selectionNames.setText(Formatters.serviceNames(catalog, selectedIds));
        }
    }

    private void openFilters() {
        SearchCriteria criteria = viewModel.getCriteria().getValue();
        if (criteria.getServiceIds().isEmpty()) {
            Snackbar.make(binding.getRoot(), R.string.error_no_services, Snackbar.LENGTH_SHORT)
                    .setAnchorView(binding.bottomBar)
                    .show();
            return;
        }
        Intent intent = new Intent(this, SearchFiltersActivity.class);
        intent.putExtra(SearchExtras.CRITERIA, criteria);
        filtersLauncher.launch(intent);
    }
}
