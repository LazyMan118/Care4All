package gr.care4all.app.ui.common;

import android.content.Context;
import android.content.res.Configuration;

import androidx.appcompat.app.AppCompatDelegate;

import gr.care4all.app.data.model.AppTheme;

/** Εφαρμόζει την επιλογή εμφάνισης σε όλη την εφαρμογή. */
public final class ThemeMode {

    private ThemeMode() {
    }

    /** Αν το θέμα είναι διαφορετικό, το AppCompat ξαναδημιουργεί μόνο του τις ανοιχτές οθόνες. */
    public static void apply(AppTheme theme) {
        switch (theme) {
            case LIGHT:
                AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO);
                break;
            case DARK:
                AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES);
                break;
            case SYSTEM:
            default:
                AppCompatDelegate.setDefaultNightMode(
                        AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM);
                break;
        }
    }

    /** Αν η οθόνη εμφανίζεται τώρα σκούρα, είτε από τη ρύθμιση είτε από το ίδιο το κινητό. */
    public static boolean isDark(Context context) {
        int nightMode = context.getResources().getConfiguration().uiMode
                & Configuration.UI_MODE_NIGHT_MASK;
        return nightMode == Configuration.UI_MODE_NIGHT_YES;
    }
}
