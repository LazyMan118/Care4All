package gr.care4all.app.ui.area;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.RadioButton;

import androidx.activity.EdgeToEdge;
import androidx.annotation.StringRes;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.lifecycle.ViewModelProvider;

import gr.care4all.app.R;
import gr.care4all.app.data.location.LocationProblem;
import gr.care4all.app.data.model.Place;
import gr.care4all.app.data.remote.OpenStreetMap;
import gr.care4all.app.data.repository.PlaceSearch;
import gr.care4all.app.databinding.ActivityAreaBinding;
import gr.care4all.app.databinding.ItemPlaceBinding;
import gr.care4all.app.search.SearchOrigin;
import gr.care4all.app.ui.common.LocationPermission;
import gr.care4all.app.ui.common.OriginTexts;
import gr.care4all.app.ui.common.OtherApps;
import gr.care4all.app.ui.common.ScreenInsets;
import gr.care4all.app.ui.common.SearchExtras;

/**
 * Από ποιο σημείο μετρά η απόσταση: Πλατεία Γεωργίου, η θέση του κινητού ή μια διεύθυνση που
 * βρίσκεται μέσω Web Service. Ανοίγει από τα φίλτρα (C05) και από τον χάρτη (C07).
 */
public class AreaActivity extends AppCompatActivity {

    private static final int MIN_TEXT_LENGTH = 3;

    private ActivityAreaBinding binding;
    private AreaViewModel viewModel;
    private LocationPermission locationPermission;

    public static Intent createIntent(Context context, SearchOrigin current) {
        return new Intent(context, AreaActivity.class).putExtra(SearchExtras.ORIGIN, current);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        binding = ActivityAreaBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        ScreenInsets.apply(binding.getRoot(), binding.bottomBar);

        viewModel = new ViewModelProvider(this).get(AreaViewModel.class);
        locationPermission = new LocationPermission(this,
                viewModel::chooseCurrentLocation, viewModel::useDefaultBecauseOf);

        setUpListeners();
        observeViewModel();
    }

    private void setUpListeners() {
        binding.toolbar.setNavigationOnClickListener(
                view -> getOnBackPressedDispatcher().onBackPressed());

        // Ένα RadioGroup αφήνει σημειωμένο ένα μόνο από τα RadioButton του.
        binding.defaultButton.setOnClickListener(view -> viewModel.chooseDefault());
        binding.currentLocationButton.setOnClickListener(view -> locationPermission.request());
        binding.addressButton.setOnClickListener(view -> {
            viewModel.chooseAddress();
            binding.addressInput.requestFocus();
        });

        binding.searchButton.setOnClickListener(view -> searchPlaces());
        // Το κουμπί αναζήτησης του πληκτρολογίου κάνει το ίδιο.
        binding.addressInput.setOnEditorActionListener((view, actionId, event) -> {
            searchPlaces();
            return true;
        });
        binding.copyrightText.setOnClickListener(
                view -> OtherApps.openPage(view, OpenStreetMap.COPYRIGHT_PAGE));

        binding.useButton.setOnClickListener(view -> {
            setResult(RESULT_OK, new Intent().putExtra(
                    SearchExtras.ORIGIN, viewModel.getOrigin().getValue()));
            finish();
        });
    }

    private void observeViewModel() {
        viewModel.getChoice().observe(this, choice -> {
            binding.areaGroup.check(buttonFor(choice));
            binding.addressSection.setVisibility(
                    choice == SearchOrigin.Source.ADDRESS ? View.VISIBLE : View.GONE);
        });
        viewModel.getOrigin().observe(this, this::showOrigin);
        viewModel.isLocating().observe(this, locating ->
                binding.locationProgress.setVisibility(locating ? View.VISIBLE : View.GONE));
        viewModel.getLocationProblem().observe(this, this::showLocationProblem);
        viewModel.getPlaceSearch().observe(this, this::showPlaceSearch);
    }

    private void showLocationProblem(LocationProblem problem) {
        binding.locationProblem.setVisibility(problem == null ? View.GONE : View.VISIBLE);
        if (problem == null) {
            return;
        }
        binding.locationProblemText.setText(getString(R.string.area_kept_default,
                getString(OriginTexts.messageFor(problem))));
        binding.locationSettingsButton.setVisibility(
                problem.isFixedInSettings() ? View.VISIBLE : View.GONE);
        binding.locationSettingsButton.setOnClickListener(
                view -> OtherApps.openLocationSettings(view, problem));
    }

    private static int buttonFor(SearchOrigin.Source choice) {
        switch (choice) {
            case CURRENT_LOCATION:
                return R.id.currentLocationButton;
            case ADDRESS:
                return R.id.addressButton;
            case DEFAULT:
            default:
                return R.id.defaultButton;
        }
    }

    private void showOrigin(SearchOrigin origin) {
        binding.useButton.setEnabled(origin != null);
        binding.chosenText.setText(origin == null
                ? getString(R.string.area_nothing_chosen) : OriginTexts.nameOf(this, origin));
        if (origin == null) {
            binding.placesGroup.clearCheck();
        }
    }

    // ----- Αναζήτηση διεύθυνσης -----

    private void searchPlaces() {
        String text = binding.addressInput.getText().toString().trim();
        if (text.length() < MIN_TEXT_LENGTH) {
            binding.addressInput.setError(getString(R.string.area_text_too_short));
            return;
        }
        hideKeyboard();
        viewModel.searchPlaces(text);
    }

    private void hideKeyboard() {
        WindowCompat.getInsetsController(getWindow(), binding.addressInput)
                .hide(WindowInsetsCompat.Type.ime());
    }

    private void showPlaceSearch(PlaceSearch search) {
        boolean loading = search.getStatus() == PlaceSearch.Status.LOADING;
        binding.searchProgress.setVisibility(loading ? View.VISIBLE : View.GONE);
        // Όσο περιμένουμε απάντηση δεν ξεκινά δεύτερο αίτημα.
        binding.searchButton.setEnabled(!loading);
        binding.searchMessage.setText(messageFor(search.getStatus()));

        binding.placesGroup.removeAllViews();
        for (Place place : search.getPlaces()) {
            binding.placesGroup.addView(createPlaceButton(place));
        }
    }

    /** Τα αποτελέσματα δεν είναι γνωστά από πριν, άρα τα RadioButton τους δημιουργούνται εδώ. */
    private RadioButton createPlaceButton(Place place) {
        RadioButton button = ItemPlaceBinding.inflate(
                getLayoutInflater(), binding.placesGroup, false).getRoot();
        button.setId(View.generateViewId());
        button.setText(place.getDetails().isEmpty() ? place.getName()
                : getString(R.string.area_place, place.getName(), place.getDetails()));
        SearchOrigin origin = viewModel.getOrigin().getValue();
        button.setChecked(origin != null && origin.getPoint() == place.getLocation());
        button.setOnClickListener(view -> viewModel.choosePlace(place));
        return button;
    }

    @StringRes
    private static int messageFor(PlaceSearch.Status status) {
        switch (status) {
            case LOADING:
                return R.string.area_searching;
            case FOUND:
                return R.string.area_choose_result;
            case NO_RESULTS:
                return R.string.area_no_results;
            case OFFLINE:
                return R.string.area_offline;
            case TIMEOUT:
                return R.string.area_timeout;
            case SERVICE_ERROR:
            default:
                return R.string.area_service_error;
        }
    }
}
