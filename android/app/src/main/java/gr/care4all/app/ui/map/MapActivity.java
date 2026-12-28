package gr.care4all.app.ui.map;

import android.content.Context;
import android.content.Intent;
import android.net.ConnectivityManager;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageButton;

import androidx.activity.EdgeToEdge;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;

import com.google.android.material.snackbar.Snackbar;

import org.osmdroid.events.DelayedMapListener;
import org.osmdroid.events.MapListener;
import org.osmdroid.events.ScrollEvent;
import org.osmdroid.events.ZoomEvent;
import org.osmdroid.util.BoundingBox;
import org.osmdroid.util.GeoPoint;
import org.osmdroid.views.MapView;
import org.osmdroid.views.overlay.Marker;
import org.osmdroid.views.overlay.Overlay;

import java.util.ArrayList;
import java.util.List;

import gr.care4all.app.R;
import gr.care4all.app.data.location.LocationProblem;
import gr.care4all.app.data.model.Branch;
import gr.care4all.app.data.model.ServiceCategory;
import gr.care4all.app.data.remote.OpenStreetMap;
import gr.care4all.app.databinding.ActivityMapBinding;
import gr.care4all.app.search.SearchCriteria;
import gr.care4all.app.search.SearchOrigin;
import gr.care4all.app.ui.area.AreaActivity;
import gr.care4all.app.ui.branch.BranchActivity;
import gr.care4all.app.ui.branches.BranchListActivity;
import gr.care4all.app.ui.common.BottomNavigation;
import gr.care4all.app.ui.common.CategoryChips;
import gr.care4all.app.ui.common.DefaultSearch;
import gr.care4all.app.ui.common.DirectoryExtras;
import gr.care4all.app.ui.common.FavoriteViews;
import gr.care4all.app.ui.common.Formatters;
import gr.care4all.app.ui.common.LargeText;
import gr.care4all.app.ui.common.LocationPermission;
import gr.care4all.app.ui.common.OriginTexts;
import gr.care4all.app.ui.common.OtherApps;
import gr.care4all.app.ui.common.ScreenInsets;
import gr.care4all.app.ui.common.SearchExtras;
import gr.care4all.app.ui.common.ThemeMode;
import gr.care4all.app.ui.filters.SearchFiltersActivity;
import gr.care4all.app.ui.home.HomeActivity;
import gr.care4all.app.ui.results.ResultCard;

/**
 * C07: καταστήματα πάνω στον χάρτη. Όταν ανοίγει από τη C06 δείχνει τα αποτελέσματά της. Από την
 * αρχική και τον κατάλογο ανοίγει χωρίς υπηρεσίες και δείχνει όλα τα καταστήματα.
 */
public class MapActivity extends AppCompatActivity {

    private static final String STATE_LATITUDE = "map_latitude";
    private static final String STATE_LONGITUDE = "map_longitude";
    private static final String STATE_ZOOM = "map_zoom";
    /** Για ένα μόνο κατάστημα δεν μεγεθύνουμε περισσότερο από αυτό. */
    private static final double CLOSEST_ZOOM = 17.0;
    /** Σε πολύ χαμηλή οθόνη τα κουμπιά δεν παίρνουν περισσότερο από αυτό το μέρος του χάρτη. */
    private static final double MAX_SHARE_OF_CONTROLS = 0.6;
    /** Χιλιοστά του δευτερολέπτου από το τέλος της μεγέθυνσης ως τις νέες ετικέτες. */
    private static final long REDRAW_DELAY = 150;

    private ActivityMapBinding binding;
    private MapViewModel viewModel;
    private MapView map;
    private LocationPermission locationPermission;
    private CategoryChips categoryChips;
    /** Για ποιο σημείο και ποια κατηγορία έχει ήδη τοποθετηθεί ο χάρτης. */
    private SearchOrigin framedOrigin;
    private ServiceCategory framedCategory;
    /** Με ποια μεγέθυνση υπολογίστηκε ποιες ετικέτες χωρούν. */
    private double drawnZoom;

    private final ActivityResultLauncher<Intent> areaLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(), result -> {
                SearchOrigin origin = SearchExtras.readOrigin(result.getData());
                if (origin != null) {
                    viewModel.setOrigin(origin);
                }
            });

    /** Στη λίστα ο χρήστης μπορεί να άλλαξε σημείο ή κατηγορία. Ο χάρτης τα ακολουθεί. */
    private final ActivityResultLauncher<Intent> listLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(), result -> {
                SearchOrigin origin = SearchExtras.readOrigin(result.getData());
                if (origin != null) {
                    viewModel.setOrigin(origin);
                    viewModel.setCategory(DirectoryExtras.readCategory(result.getData()));
                }
            });

    /** Για τα αποτελέσματα μιας αναζήτησης. */
    public static Intent createIntent(Context context, SearchCriteria criteria) {
        return new Intent(context, MapActivity.class).putExtra(SearchExtras.CRITERIA, criteria);
    }

    /**
     * Για όλα τα δημοσιευμένα καταστήματα. Χωρίς υπηρεσίες δεν γίνεται αναζήτηση, άρα κανένα δεν
     * λείπει επειδή είναι γεμάτο ή ακριβό.
     */
    public static Intent createIntentForAll(Context context, SearchOrigin origin,
                                            @Nullable ServiceCategory category) {
        return createIntent(context, DefaultSearch.create().withOrigin(origin))
                .putExtra(SearchExtras.CATEGORY, category);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        MapSetup.configure(this);
        binding = ActivityMapBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        ScreenInsets.apply(binding.getRoot(), null);

        viewModel = new ViewModelProvider(this).get(MapViewModel.class);
        locationPermission = new LocationPermission(this,
                viewModel::findCurrentLocation, viewModel::reportLocationProblem);
        map = binding.mapArea.map;
        MapSetup.prepare(map, ThemeMode.isDark(this));

        if (savedInstanceState != null) {
            restoreCamera(savedInstanceState);
        }
        setUpListeners();
        observeViewModel();
    }

    private void setUpListeners() {
        binding.toolbar.setNavigationOnClickListener(
                view -> getOnBackPressedDispatcher().onBackPressed());
        binding.toolbar.setOnMenuItemClickListener(item -> {
            openFilters();
            return true;
        });
        binding.viewToggle.getRoot().check(R.id.mapButton);
        binding.viewToggle.listButton.setOnClickListener(view -> showList());
        categoryChips = new CategoryChips(binding.categoryRow, viewModel::setCategory);

        binding.mapArea.originButton.setOnClickListener(view -> chooseOrigin());
        binding.mapArea.locationButton.setOnClickListener(view -> locationPermission.request());
        binding.mapArea.copyrightText.setOnClickListener(
                view -> OtherApps.openPage(view, OpenStreetMap.COPYRIGHT_PAGE));
        binding.panel.changeFiltersButton.setOnClickListener(view -> changeFilters());
        // Όσο τα δάχτυλα κινούνται έρχονται δεκάδες ειδοποιήσεις. Περιμένουμε να σταματήσουν.
        map.addMapListener(new DelayedMapListener(new MapListener() {
            @Override
            public boolean onZoom(ZoomEvent event) {
                redrawAfterZoom();
                return true;
            }

            @Override
            public boolean onScroll(ScrollEvent event) {
                // Το τσίμπημα συχνά τελειώνει με μικρή μετακίνηση, που ακυρώνει το onZoom.
                redrawAfterZoom();
                return true;
            }
        }, REDRAW_DELAY));
        BottomNavigation.setUp(this, binding.bottomNavigation, R.id.nav_home, () ->
                startActivity(addChoicesTo(HomeActivity.createIntent(this))));
    }

    private void observeViewModel() {
        viewModel.getState().observe(this, this::showState);
        viewModel.getFavoriteIds().observe(this, ids -> showFavorite());
        viewModel.isLocating().observe(this, locating -> {
            binding.mapArea.locationProgress.setVisibility(locating ? View.VISIBLE : View.GONE);
            binding.mapArea.locationButton.setEnabled(!locating);
        });
        viewModel.getLocationProblem().observe(this, this::showLocationProblem);
    }

    // ----- Εμφάνιση -----

    private void showState(MapUiState state) {
        boolean allBranches = viewModel.showsAllBranches();
        SearchCriteria criteria = state.criteria;
        binding.toolbar.setTitle(allBranches ? R.string.map_title_all : R.string.results_title);
        binding.toolbar.getMenu().findItem(R.id.action_filters).setVisible(!allBranches);
        // Στα αποτελέσματα οι κατηγορίες περισσεύουν: ο πελάτης έχει ήδη διαλέξει υπηρεσίες.
        binding.categoryRow.getRoot().setVisibility(allBranches ? View.VISIBLE : View.GONE);
        categoryChips.showForBranches(state.categories);
        categoryChips.check(state.category);
        // Σε χαμηλή οθόνη ή με πολύ μεγάλα γράμματα η ημερομηνία θα έκρυβε τον μισό χάρτη. Υπάρχει
        // ήδη στη C06.
        boolean showDate = !allBranches && getResources().getBoolean(R.bool.tall_screen)
                && !LargeText.isOn(this);
        binding.mapArea.whenText.setVisibility(showDate ? View.VISIBLE : View.GONE);
        binding.mapArea.whenText.setText(Formatters.when(this, criteria));
        binding.mapArea.originButton.setText(getString(
                R.string.map_from, OriginTexts.nameOf(this, criteria.getOrigin())));

        drawMarkers(state);
        showSelected(state);
        if (!criteria.getOrigin().equals(framedOrigin) || state.category != framedCategory) {
            framedOrigin = criteria.getOrigin();
            framedCategory = state.category;
            frameNearby();
        }
        setResult(RESULT_OK, addChoicesTo(new Intent()));
    }

    /**
     * Πρώτα πιάνει θέση η επιλεγμένη επιχείρηση, μετά το σημείο αναφοράς και μετά οι πιο κοντινές.
     * Όσες δεν χωρούν γίνονται κουκκίδες. Πάνω από όλα σχεδιάζεται η επιλεγμένη.
     */
    private void drawMarkers(MapUiState state) {
        LabelSpace space = new LabelSpace();
        Marker selected = null;
        if (state.selected != null) {
            selected = createMarker(state.selected, true);
            space.take(MapMarkers.findBounds(map, selected));
        }
        Marker origin = MapMarkers.forOrigin(map, state.criteria.getOrigin());
        space.take(MapMarkers.findBounds(map, origin));
        List<Marker> dots = new ArrayList<>();
        List<Marker> labels = new ArrayList<>();
        for (MapPoint point : state.points) {
            if (point == state.selected) {
                continue;
            }
            Marker marker = createMarker(point, false);
            if (space.take(MapMarkers.findBounds(map, marker))) {
                labels.add(marker);
            } else {
                MapMarkers.shrinkToDot(marker, this);
                dots.add(marker);
            }
        }

        List<Overlay> overlays = map.getOverlays();
        overlays.clear();
        overlays.add(origin);
        overlays.addAll(dots);
        overlays.addAll(labels);
        if (selected != null) {
            overlays.add(selected);
        }
        drawnZoom = map.getZoomLevelDouble();
        map.invalidate();
    }

    private Marker createMarker(MapPoint point, boolean selected) {
        return MapMarkers.forBranch(map, point, selected,
                clicked -> viewModel.selectBranch(clicked.branch.getId()));
    }

    /** Με άλλη μεγέθυνση αλλάζουν οι αποστάσεις στην οθόνη, άρα και ποιες ετικέτες χωρούν. */
    private void redrawAfterZoom() {
        MapUiState state = viewModel.getState().getValue();
        if (state != null && !isDestroyed() && map.getZoomLevelDouble() != drawnZoom) {
            drawMarkers(state);
        }
    }

    private void showSelected(MapUiState state) {
        MapPoint selected = state.selected;
        binding.panel.emptyState.setVisibility(selected == null ? View.VISIBLE : View.GONE);
        binding.panel.branchCard.getRoot().setVisibility(
                selected == null ? View.GONE : View.VISIBLE);
        if (selected == null) {
            showEmptyState(state);
            return;
        }
        Branch branch = selected.branch;
        ResultCard.show(binding.panel.branchCard, branch, selected.distanceMeters, selected.result);
        showFavorite();
        binding.panel.branchCard.getRoot().setOnClickListener(view -> startActivity(
                BranchActivity.createIntent(this, branch.getId(), viewModel.showsAllBranches()
                        ? DefaultSearch.forBranch(branch) : state.criteria)));
    }

    private void showEmptyState(MapUiState state) {
        boolean allBranches = viewModel.showsAllBranches();
        binding.panel.emptyTitle.setText(
                allBranches ? R.string.branches_empty : R.string.empty_title);
        binding.panel.changeFiltersButton.setText(
                allBranches ? R.string.branches_all : R.string.action_change_filters);
        // Όταν φαίνονται ήδη όλες οι κατηγορίες, δεν υπάρχει φίλτρο για να αλλάξει.
        boolean hasFilters = !allBranches || state.category != null;
        binding.panel.changeFiltersButton.setVisibility(hasFilters ? View.VISIBLE : View.GONE);
    }

    private void showFavorite() {
        MapUiState state = viewModel.getState().getValue();
        List<Integer> favoriteIds = viewModel.getFavoriteIds().getValue();
        if (state == null || state.selected == null || favoriteIds == null) {
            return;
        }
        Branch branch = state.selected.branch;
        int branchId = branch.getId();
        boolean favorite = favoriteIds.contains(branchId);
        ImageButton favoriteButton = binding.panel.branchCard.header.favoriteButton;
        FavoriteViews.show(favoriteButton, favorite, branch.getName());
        favoriteButton.setOnClickListener(view -> {
            FavoriteViews.animatePress(view);
            if (!viewModel.setFavorite(branchId, !favorite)) {
                FavoriteViews.showSignInMessage(binding.bottomNavigation);
            }
        });
    }

    private void showLocationProblem(LocationProblem problem) {
        if (problem == null) {
            return;
        }
        Snackbar message = Snackbar.make(binding.getRoot(),
                OriginTexts.messageFor(problem), Snackbar.LENGTH_LONG);
        message.setAnchorView(binding.bottomNavigation);
        if (problem.isFixedInSettings()) {
            message.setAction(R.string.action_open_settings,
                    view -> OtherApps.openLocationSettings(binding.getRoot(), problem));
        } else {
            message.setAction(R.string.map_other_origin, view -> chooseOrigin());
        }
        message.show();
        viewModel.clearLocationProblem();
    }

    // ----- Τμήμα του χάρτη που φαίνεται -----

    /**
     * Μετακινεί τον χάρτη ώστε να χωρούν το σημείο αναφοράς και όσα καταστήματα είναι μέσα στην
     * ακτίνα. Αν χωρούσαν και τα πιο μακρινά, οι ετικέτες του κέντρου θα έπεφταν η μία στην άλλη.
     * Αν μέσα στην ακτίνα δεν υπάρχει κανένα, χωρά τουλάχιστον εκείνο που δείχνει η κάρτα.
     */
    private void frameNearby() {
        // Το post περιμένει να σχεδιαστεί η οθόνη: νωρίτερα ο χάρτης δεν ξέρει το μέγεθός του.
        map.post(() -> {
            MapUiState state = viewModel.getState().getValue();
            List<GeoPoint> places = new ArrayList<>();
            places.add(MapMarkers.toMapPoint(state.criteria.getOrigin().getPoint()));
            for (MapPoint point : state.points) {
                if (point.distanceMeters <= state.criteria.getRadiusMeters()) {
                    places.add(MapMarkers.toMapPoint(point.branch.getLocation()));
                }
            }
            if (places.size() == 1 && state.selected != null) {
                places.add(MapMarkers.toMapPoint(state.selected.branch.getLocation()));
            }
            BoundingBox area = BoundingBox.fromGeoPoints(places);
            // Σε πολύ χαμηλή οθόνη το περιθώριο μικραίνει. Αν έπιανε όλο τον χάρτη, το osmdroid θα
            // υπολόγιζε τη μεγέθυνση από αρνητικό ύψος και η εφαρμογή θα κολλούσε.
            int border = Math.min(getResources().getDimensionPixelSize(R.dimen.map_border),
                    Math.min(map.getWidth(), map.getHeight()) / 4);
            area.set(area.getLatNorth() + area.getLatitudeSpan() * findExtraSpaceNorth(border),
                    area.getLonEast(), area.getLatSouth(), area.getLonWest());
            map.zoomToBoundingBox(area, false, border, CLOSEST_ZOOM, null);
            redrawAfterZoom();
        });
    }

    /**
     * Πόσο πρέπει να μεγαλώσει η περιοχή προς τα πάνω, ώστε καμία ετικέτα να μην κρύβεται πίσω από
     * τα κουμπιά του χάρτη. Το 0,5 σημαίνει μισή φορά ακόμη.
     */
    private double findExtraSpaceNorth(int border) {
        int labelHeight = getResources().getDimensionPixelSize(R.dimen.touch_target);
        double covered = binding.mapArea.controls.getBottom() + labelHeight - border;
        double share = covered / (map.getHeight() - 2.0 * border);
        share = Math.max(0, Math.min(share, MAX_SHARE_OF_CONTROLS));
        return share / (1 - share);
    }

    /** Το MapView δεν θυμάται μόνο του πού κοιτούσε ο χρήστης πριν από μια περιστροφή. */
    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putDouble(STATE_LATITUDE, map.getMapCenter().getLatitude());
        outState.putDouble(STATE_LONGITUDE, map.getMapCenter().getLongitude());
        outState.putDouble(STATE_ZOOM, map.getZoomLevelDouble());
    }

    private void restoreCamera(Bundle savedState) {
        map.getController().setZoom(savedState.getDouble(STATE_ZOOM));
        map.getController().setCenter(new GeoPoint(
                savedState.getDouble(STATE_LATITUDE), savedState.getDouble(STATE_LONGITUDE)));
        framedOrigin = viewModel.getCriteria().getValue().getOrigin();
        framedCategory = viewModel.getCategory();
    }

    @Override
    protected void onResume() {
        super.onResume();
        map.onResume();
        ConnectivityManager connectivity = getSystemService(ConnectivityManager.class);
        binding.mapArea.offlineText.setVisibility(
                connectivity.getActiveNetwork() == null ? View.VISIBLE : View.GONE);
    }

    @Override
    protected void onPause() {
        map.onPause();
        super.onPause();
    }

    // ----- Μετάβαση σε άλλες οθόνες -----

    private void chooseOrigin() {
        areaLauncher.launch(AreaActivity.createIntent(
                this, viewModel.getCriteria().getValue().getOrigin()));
    }

    /** Η λίστα είναι συνήθως ακριβώς από κάτω, είτε πρόκειται για τη C06 είτε για τον κατάλογο. */
    private void showList() {
        if (!viewModel.showsAllBranches() || DirectoryExtras.isSwitched(getIntent())) {
            finish();
            return;
        }
        // Από την αρχική ανοίγει πρώτα ο χάρτης, άρα ο κατάλογος δεν υπάρχει ακόμη.
        listLauncher.launch(DirectoryExtras.markSwitched(BranchListActivity.createIntent(
                this, viewModel.getCriteria().getValue().getOrigin(), viewModel.getCategory())));
        binding.viewToggle.getRoot().check(R.id.mapButton);
    }

    /** Χωρίς αποτελέσματα: άλλα φίλτρα στην αναζήτηση ή όλες οι κατηγορίες στον κατάλογο. */
    private void changeFilters() {
        if (viewModel.showsAllBranches()) {
            viewModel.setCategory(null);
        } else {
            openFilters();
        }
    }

    private void openFilters() {
        startActivity(SearchFiltersActivity.createReturnIntent(
                this, viewModel.getCriteria().getValue()));
    }

    /**
     * Όσα επιστρέφουν στην προηγούμενη οθόνη. Όταν ο χάρτης δείχνει όλα τα καταστήματα στέλνουμε
     * σημείο και κατηγορία, αλλά όχι κριτήρια, για να μη σβηστούν οι υπηρεσίες που κρατά η αρχική.
     */
    private Intent addChoicesTo(Intent intent) {
        SearchCriteria criteria = viewModel.getCriteria().getValue();
        return viewModel.showsAllBranches()
                ? DirectoryExtras.put(intent, criteria.getOrigin(), viewModel.getCategory())
                : intent.putExtra(SearchExtras.CRITERIA, criteria);
    }
}
