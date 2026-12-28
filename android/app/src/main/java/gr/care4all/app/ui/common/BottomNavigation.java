package gr.care4all.app.ui.common;

import android.content.Intent;

import androidx.annotation.IdRes;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.bottomnavigation.BottomNavigationView;

import gr.care4all.app.R;
import gr.care4all.app.ui.bookings.BookingsActivity;
import gr.care4all.app.ui.favorites.FavoritesActivity;
import gr.care4all.app.ui.home.HomeActivity;
import gr.care4all.app.ui.profile.ProfileActivity;

/** Κοινή συμπεριφορά της κάτω πλοήγησης για όσες οθόνες την εμφανίζουν. */
public final class BottomNavigation {

    private BottomNavigation() {
    }

    /**
     * @param currentTab   η καρτέλα στην οποία ανήκει η οθόνη
     * @param onCurrentTab τι γίνεται αν ο χρήστης πατήσει την καρτέλα όπου ήδη βρίσκεται
     */
    public static void setUp(AppCompatActivity activity, BottomNavigationView view,
                             @IdRes int currentTab, Runnable onCurrentTab) {
        view.setSelectedItemId(currentTab);
        view.setOnItemReselectedListener(item -> onCurrentTab.run());
        view.setOnItemSelectedListener(item -> {
            open(activity, item.getItemId());
            // Από καρτέλα σε καρτέλα δεν μαζεύονται οθόνες: το Back οδηγεί πάντα στην αρχική.
            if (currentTab != R.id.nav_home) {
                activity.finish();
            }
            // false: αν ο χρήστης γυρίσει εδώ, χρωματισμένη πρέπει να είναι η δική μας καρτέλα.
            return false;
        });
    }

    private static void open(AppCompatActivity activity, @IdRes int tab) {
        if (tab == R.id.nav_home) {
            activity.startActivity(HomeActivity.createIntent(activity));
        } else if (tab == R.id.nav_bookings) {
            activity.startActivity(new Intent(activity, BookingsActivity.class));
        } else if (tab == R.id.nav_favorites) {
            activity.startActivity(new Intent(activity, FavoritesActivity.class));
        } else if (tab == R.id.nav_profile) {
            activity.startActivity(new Intent(activity, ProfileActivity.class));
        }
    }
}
