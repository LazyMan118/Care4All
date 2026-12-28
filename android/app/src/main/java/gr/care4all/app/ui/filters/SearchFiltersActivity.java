package gr.care4all.app.ui.filters;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;

import androidx.activity.EdgeToEdge;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.StringRes;
import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.GridLayoutManager;

import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.timepicker.MaterialTimePicker;
import com.google.android.material.timepicker.TimeFormat;

import java.time.LocalTime;

import gr.care4all.app.R;
import gr.care4all.app.databinding.ActivitySearchFiltersBinding;
import gr.care4all.app.search.PriceRange;
import gr.care4all.app.search.SearchCriteria;
import gr.care4all.app.search.SearchError;
import gr.care4all.app.search.SearchOrigin;
import gr.care4all.app.ui.area.AreaActivity;
import gr.care4all.app.ui.common.DayAdapter;
import gr.care4all.app.ui.common.Formatters;
import gr.care4all.app.ui.common.FutureDatePicker;
import gr.care4all.app.ui.common.OriginTexts;
import gr.care4all.app.ui.common.ScreenInsets;
import gr.care4all.app.ui.common.SearchExtras;
import gr.care4all.app.ui.results.SearchResultsActivity;

/** C05: ημερομηνία, χρονικό διάστημα, ακτίνα και μέγιστο κόστος. */
public class SearchFiltersActivity extends AppCompatActivity {

    private static final String TAG_START_PICKER = "start_picker";
    private static final String TAG_END_PICKER = "end_picker";

    private ActivitySearchFiltersBinding binding;
    private SearchFiltersViewModel viewModel;
    private DayAdapter dayAdapter;

    /** Ανοίγει τα αποτελέσματα και παίρνει πίσω την ταξινόμηση που επιλέχθηκε εκεί. */
    private final ActivityResultLauncher<Intent> resultsLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(), result -> {
                SearchCriteria returned = SearchExtras.readCriteria(result.getData());
                if (returned != null) {
                    viewModel.setCriteria(returned);
                }
            });

    private final ActivityResultLauncher<Intent> areaLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(), result -> {
                SearchOrigin origin = SearchExtras.readOrigin(result.getData());
                if (origin != null) {
                    viewModel.setOrigin(origin);
                }
            });

    /** Επιστρέφει στα ήδη ανοιχτά φίλτρα και κλείνει τις οθόνες που βρίσκονται από πάνω τους. */
    public static Intent createReturnIntent(Context context, SearchCriteria criteria) {
        return new Intent(context, SearchFiltersActivity.class)
                .putExtra(SearchExtras.CRITERIA, criteria)
                .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        binding = ActivitySearchFiltersBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        ScreenInsets.apply(binding.getRoot(), binding.bottomBar);

        viewModel = new ViewModelProvider(this).get(SearchFiltersViewModel.class);

        setUpDays();
        setUpListeners();
        reconnectOpenPickers();
        observeViewModel();
    }

    /** Επιστροφή από τον χάρτη με «Αλλαγή φίλτρων»: η οθόνη υπάρχει ήδη και απλώς έρχεται μπροστά. */
    @Override
    protected void onNewIntent(@NonNull Intent intent) {
        super.onNewIntent(intent);
        SearchCriteria returned = SearchExtras.readCriteria(intent);
        if (returned != null) {
            viewModel.setCriteria(returned);
        }
    }

    private void setUpDays() {
        dayAdapter = new DayAdapter(SearchFiltersViewModel.VISIBLE_DAYS,
                viewModel.getFirstVisibleDay().getValue(),
                viewModel.getCriteria().getValue().getDate(), viewModel::setDate);
        binding.daysList.setLayoutManager(new GridLayoutManager(
                this, SearchFiltersViewModel.VISIBLE_DAYS));
        binding.daysList.setAdapter(dayAdapter);
        binding.daysList.setItemAnimator(null);
    }

    private void setUpListeners() {
        binding.toolbar.setNavigationOnClickListener(
                view -> getOnBackPressedDispatcher().onBackPressed());
        // Οι υπηρεσίες αλλάζουν στην προηγούμενη οθόνη, άρα αρκεί η επιστροφή.
        binding.servicesCard.setOnClickListener(
                view -> getOnBackPressedDispatcher().onBackPressed());

        binding.previousDaysButton.setOnClickListener(view -> viewModel.showPreviousDays());
        binding.nextDaysButton.setOnClickListener(view -> viewModel.showNextDays());
        binding.monthText.setOnClickListener(view -> openDatePicker());
        binding.startTimeCard.setOnClickListener(view -> openTimePicker(
                TAG_START_PICKER, R.string.filters_pick_start,
                viewModel.getCriteria().getValue().getStartTime()));
        binding.endTimeCard.setOnClickListener(view -> openTimePicker(
                TAG_END_PICKER, R.string.filters_pick_end,
                viewModel.getCriteria().getValue().getEndTime()));

        binding.areaCard.setOnClickListener(view -> areaLauncher.launch(AreaActivity.createIntent(
                this, viewModel.getCriteria().getValue().getOrigin())));

        // fromUser: true όταν σύρει ο χρήστης, false όταν αλλάζει την τιμή ο κώδικάς μας.
        binding.radiusSlider.addOnChangeListener((slider, value, fromUser) -> {
            if (fromUser) {
                viewModel.setRadiusKilometers((int) value);
            }
        });
        binding.costSlider.addOnChangeListener((slider, value, fromUser) -> {
            if (fromUser) {
                viewModel.setMaxCostEuros((int) value);
            }
        });

        binding.showResultsButton.setOnClickListener(view -> openResults());
    }

    private void observeViewModel() {
        viewModel.getCriteria().observe(this, criteria -> {
            showCriteria(criteria);
            showServiceNames();
            setResult(RESULT_OK, SearchExtras.resultWith(criteria));
        });
        viewModel.getServices().observe(this, services -> showServiceNames());
        viewModel.getPrices().observe(this, prices -> {
            viewModel.raiseLimitIfTooLow(prices);
            showCost();
            showPrices(prices);
        });
        viewModel.getFirstVisibleDay().observe(this, firstDay -> {
            dayAdapter.show(firstDay, viewModel.getCriteria().getValue().getDate());
            binding.monthText.setText(Formatters.month(firstDay));
            binding.previousDaysButton.setEnabled(viewModel.canShowPreviousDays());
        });
    }

    private void showCriteria(SearchCriteria criteria) {
        dayAdapter.show(viewModel.getFirstVisibleDay().getValue(), criteria.getDate());
        binding.startTimeText.setText(Formatters.time(criteria.getStartTime()));
        binding.endTimeText.setText(Formatters.time(criteria.getEndTime()));
        binding.areaText.setText(OriginTexts.nameOf(this, criteria.getOrigin()));
        binding.radiusText.setText(Formatters.distance(criteria.getRadiusMeters()));
        binding.radiusSlider.setValue(criteria.getRadiusMeters() / 1000f);
        showCost();

        // Το λάθος φαίνεται αμέσως, πριν πατηθεί το κουμπί.
        SearchError error = viewModel.findError();
        binding.errorText.setVisibility(error == null ? View.GONE : View.VISIBLE);
        if (error != null) {
            binding.errorText.setText(messageFor(error));
        }
    }

    private void showCost() {
        int limitCents = viewModel.getCriteria().getValue().getMaxCostCents();
        binding.costText.setText(Formatters.money(limitCents));
        // Πρώτα το τέλος της γραμμής, γιατί ο Slider δεν δέχεται τιμή έξω από αυτήν.
        binding.costSlider.setValueTo(viewModel.getLargestCostEuros());
        binding.costSlider.setValue(limitCents / 100f);
    }

    private void showPrices(PriceRange prices) {
        if (viewModel.getCriteria().getValue().getServiceIds().isEmpty()) {
            binding.pricesText.setText("");
        } else if (prices == null) {
            binding.pricesText.setText(R.string.filters_no_branch);
        } else {
            binding.pricesText.setText(getString(R.string.filters_prices, Formatters.moneyRange(
                    prices.getLowestCents(), prices.getHighestCents())));
        }
    }

    private void showServiceNames() {
        if (viewModel.getServices().getValue() != null) {
            binding.servicesText.setText(Formatters.serviceNames(viewModel.getServices().getValue(),
                    viewModel.getCriteria().getValue().getServiceIds()));
        }
    }

    // ----- Ημερολόγιο και ρολόι -----

    private void openDatePicker() {
        FutureDatePicker.show(getSupportFragmentManager(), viewModel.getToday(),
                viewModel.getCriteria().getValue().getDate(), viewModel::setDateFromCalendar);
    }

    private void openTimePicker(String tag, @StringRes int title, LocalTime current) {
        if (getSupportFragmentManager().findFragmentByTag(tag) != null) {
            return;
        }
        MaterialTimePicker picker = new MaterialTimePicker.Builder()
                .setTimeFormat(TimeFormat.CLOCK_24H)
                .setHour(current.getHour())
                .setMinute(current.getMinute())
                .setTitleText(title)
                .build();
        listenToTimePicker(picker, tag);
        picker.show(getSupportFragmentManager(), tag);
    }

    private void listenToTimePicker(MaterialTimePicker picker, String tag) {
        picker.addOnPositiveButtonClickListener(view -> {
            LocalTime time = LocalTime.of(picker.getHour(), picker.getMinute());
            if (TAG_START_PICKER.equals(tag)) {
                viewModel.setStartTime(time);
            } else {
                viewModel.setEndTime(time);
            }
        });
    }

    /**
     * Μετά από περιστροφή το Android ξανανοίγει μόνο του ένα ανοιχτό παράθυρο επιλογής, αλλά χωρίς
     * τους listeners, γιατί ανήκαν στην παλιά Activity. Εδώ τους συνδέουμε ξανά.
     */
    private void reconnectOpenPickers() {
        FutureDatePicker.reconnect(getSupportFragmentManager(), viewModel::setDateFromCalendar);
        for (String tag : new String[]{TAG_START_PICKER, TAG_END_PICKER}) {
            Fragment timePicker = getSupportFragmentManager().findFragmentByTag(tag);
            if (timePicker != null) {
                listenToTimePicker((MaterialTimePicker) timePicker, tag);
            }
        }
    }

    // ----- Μετάβαση στα αποτελέσματα -----

    private void openResults() {
        SearchError error = viewModel.findError();
        if (error != null) {
            Snackbar.make(binding.getRoot(), messageFor(error), Snackbar.LENGTH_LONG)
                    .setAnchorView(binding.bottomBar)
                    .show();
            return;
        }
        Intent intent = new Intent(this, SearchResultsActivity.class);
        intent.putExtra(SearchExtras.CRITERIA, viewModel.getCriteria().getValue());
        resultsLauncher.launch(intent);
    }

    @StringRes
    private static int messageFor(SearchError error) {
        switch (error) {
            case NO_SERVICES:
                return R.string.error_no_services;
            case DATE_IN_PAST:
                return R.string.error_date_in_past;
            case START_TIME_PASSED:
                return R.string.error_start_time_passed;
            case INVALID_TIME_RANGE:
                return R.string.error_time_range;
            case INVALID_RADIUS:
                return R.string.error_radius;
            case INVALID_MAX_COST:
            default:
                return R.string.error_max_cost;
        }
    }
}
