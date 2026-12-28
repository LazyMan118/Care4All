package gr.care4all.app.data.repository;

import androidx.datastore.preferences.core.Preferences;
import androidx.datastore.preferences.core.PreferencesKeys;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.Transformations;

import gr.care4all.app.catalog.CatalogChoice;
import gr.care4all.app.data.local.PreferencesStore;
import gr.care4all.app.data.model.AppTheme;

/** Οι ρυθμίσεις του κινητού. Δεν ανήκουν σε κάποιον χρήστη και μένουν μετά την αποσύνδεση. */
public class SettingsRepository {

    private static final Preferences.Key<String> THEME = PreferencesKeys.stringKey("theme");
    private static final Preferences.Key<Integer> DEFAULT_RADIUS_KM =
            PreferencesKeys.intKey("default_radius_km");
    private static final Preferences.Key<Boolean> REMINDERS =
            PreferencesKeys.booleanKey("reminders");
    private static final Preferences.Key<String> CATALOG = PreferencesKeys.stringKey("catalog");
    private static final int INITIAL_RADIUS_KM = 3;

    private final PreferencesStore preferences;
    private final CatalogChoice initialCatalog;

    /** @param initialCatalog ισχύει μέχρι να διαλέξει ο χρήστης */
    public SettingsRepository(PreferencesStore preferences, CatalogChoice initialCatalog) {
        this.preferences = preferences;
        this.initialCatalog = initialCatalog;
    }

    public AppTheme getTheme() {
        return AppTheme.valueOf(preferences.get(THEME, AppTheme.SYSTEM.name()));
    }

    public void setTheme(AppTheme theme) {
        preferences.save(THEME, theme.name());
    }

    /** Η ακτίνα με την οποία ξεκινά κάθε νέα αναζήτηση. Ενημερώνει τις ανοιχτές οθόνες. */
    public LiveData<Integer> getDefaultRadiusKm() {
        return preferences.observe(DEFAULT_RADIUS_KM, INITIAL_RADIUS_KM);
    }

    /** Η ίδια ρύθμιση, για όποιον τη χρειάζεται μόνο αυτή τη στιγμή. */
    public int getCurrentDefaultRadiusKm() {
        return preferences.get(DEFAULT_RADIUS_KM, INITIAL_RADIUS_KM);
    }

    public void setDefaultRadiusKm(int kilometers) {
        preferences.save(DEFAULT_RADIUS_KM, kilometers);
    }

    /** Αν ο χρήστης θέλει ειδοποίηση πριν από κάθε ραντεβού. */
    public LiveData<Boolean> getRemindersEnabled() {
        return preferences.observe(REMINDERS, true);
    }

    public boolean areRemindersEnabled() {
        return preferences.get(REMINDERS, true);
    }

    public void setRemindersEnabled(boolean enabled) {
        preferences.save(REMINDERS, enabled);
    }

    /** Ποιον κατάλογο δείχνει η έκδοση demo. Στην online τον αποφασίζει ο server. */
    public LiveData<CatalogChoice> getCatalogChoice() {
        return Transformations.map(preferences.observe(CATALOG, initialCatalog.name()),
                CatalogChoice::valueOf);
    }

    public void setCatalogChoice(CatalogChoice choice) {
        preferences.save(CATALOG, choice.name());
    }
}
