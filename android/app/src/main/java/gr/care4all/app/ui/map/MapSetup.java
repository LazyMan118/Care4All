package gr.care4all.app.ui.map;

import android.content.Context;
import android.graphics.ColorMatrix;
import android.graphics.ColorMatrixColorFilter;

import org.osmdroid.config.Configuration;
import org.osmdroid.config.IConfigurationProvider;
import org.osmdroid.tileprovider.tilesource.TileSourceFactory;
import org.osmdroid.util.BoundingBox;
import org.osmdroid.views.CustomZoomButtonsController;
import org.osmdroid.views.MapView;

import java.io.File;

import gr.care4all.app.data.remote.OpenStreetMap;
import gr.care4all.app.search.ServiceArea;

/** Οι ρυθμίσεις της βιβλιοθήκης osmdroid, που σχεδιάζει τον χάρτη από μικρές τετράγωνες εικόνες. */
final class MapSetup {

    private static final long CACHE_BYTES = 40L * 1024 * 1024;

    private MapSetup() {
    }

    /** Καλείται πριν από το inflate, γιατί το MapView διαβάζει τις ρυθμίσεις όταν δημιουργείται. */
    static void configure(Context context) {
        IConfigurationProvider configuration = Configuration.getInstance();
        configuration.setUserAgentValue(OpenStreetMap.USER_AGENT);
        // Οι εικόνες που έχουν κατέβει φυλάσσονται στην cache της εφαρμογής, για να μη ζητούνται
        // ξανά από τον server. Εκεί δεν χρειάζεται άδεια αποθήκευσης.
        File folder = new File(context.getCacheDir(), "map");
        configuration.setOsmdroidBasePath(folder);
        configuration.setOsmdroidTileCache(new File(folder, "tiles"));
        configuration.setTileFileSystemCacheMaxBytes(CACHE_BYTES);
        configuration.setTileFileSystemCacheTrimBytes(CACHE_BYTES * 3 / 4);
    }

    static void prepare(MapView map, boolean darkTheme) {
        map.setTileSource(TileSourceFactory.MAPNIK);
        // Χωρίς αυτό τα ονόματα των δρόμων είναι πολύ μικρά σε οθόνες υψηλής ανάλυσης.
        map.setTilesScaledToDpi(true);
        map.setMultiTouchControls(true);
        map.getZoomController().setVisibility(CustomZoomButtonsController.Visibility.NEVER);

        // Ο χάρτης μένει γύρω από την Πάτρα και δεν κατεβάζει άσχετες περιοχές.
        map.setMinZoomLevel(11.0);
        map.setMaxZoomLevel(19.0);
        map.setScrollableAreaLimitDouble(new BoundingBox(
                ServiceArea.NORTH, ServiceArea.EAST, ServiceArea.SOUTH, ServiceArea.WEST));

        if (darkTheme) {
            map.getOverlayManager().getTilesOverlay().setColorFilter(darkColors());
        }
    }

    /**
     * Το OpenStreetMap δίνει μόνο φωτεινές εικόνες. Για το σκούρο θέμα αφαιρούμε το χρώμα και
     * αντιστρέφουμε τη φωτεινότητα: νέα τιμή = 235 - 0,85 × παλιά.
     */
    private static ColorMatrixColorFilter darkColors() {
        ColorMatrix colors = new ColorMatrix();
        colors.setSaturation(0.2f);
        colors.postConcat(new ColorMatrix(new float[]{
                -0.85f, 0, 0, 0, 235,
                0, -0.85f, 0, 0, 235,
                0, 0, -0.85f, 0, 235,
                0, 0, 0, 1, 0}));
        return new ColorMatrixColorFilter(colors);
    }
}
