package gr.care4all.app.ui.map;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Point;
import android.graphics.Rect;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.TextView;

import androidx.core.content.ContextCompat;

import org.osmdroid.util.GeoPoint;
import org.osmdroid.views.MapView;
import org.osmdroid.views.overlay.Marker;

import java.util.function.Consumer;

import gr.care4all.app.R;
import gr.care4all.app.databinding.ViewMapLabelBinding;
import gr.care4all.app.search.SearchOrigin;
import gr.care4all.app.ui.common.CategoryInfo;
import gr.care4all.app.ui.common.Formatters;

/** Φτιάχνει όσα μπαίνουν πάνω στον χάρτη: μία ετικέτα ανά κατάστημα και το σημείο αναφοράς. */
final class MapMarkers {

    private MapMarkers() {
    }

    /** Η ετικέτα γράφει το σύνολο της επίσκεψης ή, χωρίς αναζήτηση, δείχνει το είδος. */
    static Marker forBranch(MapView map, MapPoint point, boolean selected,
                            Consumer<MapPoint> onClick) {
        TextView label = ViewMapLabelBinding.inflate(
                LayoutInflater.from(map.getContext())).getRoot();
        if (point.result != null) {
            label.setText(Formatters.money(point.result.getTotalPriceCents()));
        } else {
            label.setCompoundDrawablesWithIntrinsicBounds(
                    CategoryInfo.of(point.branch.getCategory()).icon, 0, 0, 0);
        }
        label.setSelected(selected);

        Marker marker = new Marker(map);
        marker.setPosition(toMapPoint(point.branch.getLocation()));
        marker.setIcon(toImage(label));
        // Η κάτω μύτη της ετικέτας δείχνει το κατάστημα.
        marker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM);
        marker.setTitle(point.branch.getName());
        marker.setOnMarkerClickListener((clicked, view) -> {
            onClick.accept(point);
            return true; // Το χειριστήκαμε εμείς: δεν ανοίγει το παράθυρο της βιβλιοθήκης.
        });
        return marker;
    }

    /** Μέχρι να μεγεθυνθεί ο χάρτης και να χωρέσει η ετικέτα. Το πάτημα λειτουργεί το ίδιο. */
    static void shrinkToDot(Marker marker, Context context) {
        marker.setIcon(ContextCompat.getDrawable(context, R.drawable.ic_map_dot));
        marker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER);
    }

    /** Ποιο μέρος της οθόνης πιάνει η ετικέτα με την τωρινή μεγέθυνση. */
    static Rect findBounds(MapView map, Marker label) {
        Point tip = map.getProjection().toPixels(label.getPosition(), null);
        int halfWidth = label.getIcon().getIntrinsicWidth() / 2;
        int height = label.getIcon().getIntrinsicHeight();
        return new Rect(tip.x - halfWidth, tip.y - height, tip.x + halfWidth, tip.y);
    }

    /** Μπλε κουκκίδα μόνο για την πραγματική θέση του κινητού. Για κάθε άλλο σημείο μια πινέζα. */
    static Marker forOrigin(MapView map, SearchOrigin origin) {
        boolean currentLocation = origin.getSource() == SearchOrigin.Source.CURRENT_LOCATION;
        Marker marker = new Marker(map);
        marker.setPosition(toMapPoint(origin.getPoint()));
        marker.setIcon(ContextCompat.getDrawable(map.getContext(),
                currentLocation ? R.drawable.ic_map_current_location : R.drawable.ic_map_origin));
        marker.setAnchor(Marker.ANCHOR_CENTER,
                currentLocation ? Marker.ANCHOR_CENTER : Marker.ANCHOR_BOTTOM);
        marker.setOnMarkerClickListener((clicked, view) -> true);
        return marker;
    }

    /** Η osmdroid έχει δική της κλάση GeoPoint. */
    static GeoPoint toMapPoint(gr.care4all.app.data.model.GeoPoint point) {
        return new GeoPoint(point.getLatitude(), point.getLongitude());
    }

    /** Ο Marker δέχεται εικόνα και όχι View, οπότε ζωγραφίζουμε την ετικέτα του XML σε εικόνα. */
    private static Drawable toImage(TextView label) {
        int anySize = View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED);
        label.measure(anySize, anySize);
        label.layout(0, 0, label.getMeasuredWidth(), label.getMeasuredHeight());
        Bitmap image = Bitmap.createBitmap(
                label.getWidth(), label.getHeight(), Bitmap.Config.ARGB_8888);
        label.draw(new Canvas(image));
        return new BitmapDrawable(label.getResources(), image);
    }
}
