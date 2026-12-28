package gr.care4all.app.ui.common;

import android.content.Context;

import androidx.annotation.StringRes;

import gr.care4all.app.R;
import gr.care4all.app.data.location.LocationProblem;
import gr.care4all.app.search.SearchOrigin;

/** Τα κείμενα για το σημείο της αναζήτησης και για τα προβλήματα στην εύρεση της θέσης. */
public final class OriginTexts {

    private OriginTexts() {
    }

    /** Από πού μετρά η απόσταση, π.χ. «Πλατεία Γεωργίου, Πάτρα». */
    public static String nameOf(Context context, SearchOrigin origin) {
        switch (origin.getSource()) {
            case CURRENT_LOCATION:
                return context.getString(R.string.origin_current_location);
            case ADDRESS:
                return origin.getAddress();
            case DEFAULT:
            default:
                return context.getString(R.string.origin_default);
        }
    }

    /** Ο τίτλος για μια λίστα καταστημάτων γύρω από το σημείο. */
    public static String titleNear(Context context, SearchOrigin origin) {
        switch (origin.getSource()) {
            case CURRENT_LOCATION:
                return context.getString(R.string.near_current_location);
            case ADDRESS:
                return context.getString(R.string.near_address, origin.getAddress());
            case DEFAULT:
            default:
                return context.getString(R.string.near_default);
        }
    }

    @StringRes
    public static int messageFor(LocationProblem problem) {
        switch (problem) {
            case NOT_ALLOWED:
                return R.string.location_not_allowed;
            case BLOCKED:
                return R.string.location_blocked;
            case TURNED_OFF:
                return R.string.location_turned_off;
            case OUTSIDE_AREA:
                return R.string.location_outside_area;
            case NOT_FOUND:
            default:
                return R.string.location_not_found;
        }
    }
}
