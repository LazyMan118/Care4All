package gr.care4all.app.ui;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.robolectric.Shadows.shadowOf;
import static gr.care4all.app.testing.Screens.click;
import static gr.care4all.app.testing.Screens.count;
import static gr.care4all.app.testing.Screens.idle;
import static gr.care4all.app.testing.Screens.isVisible;
import static gr.care4all.app.testing.Screens.nextIntent;
import static gr.care4all.app.testing.Screens.open;
import static gr.care4all.app.testing.Screens.openNext;
import static gr.care4all.app.testing.Screens.row;
import static gr.care4all.app.testing.Screens.rowText;
import static gr.care4all.app.testing.Screens.text;
import static gr.care4all.app.testing.Screens.waitForText;
import static gr.care4all.app.testing.Screens.waitUntil;
import static gr.care4all.app.testing.TestBranches.patrasSearch;

import android.app.Activity;
import android.content.Intent;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.Spinner;

import androidx.appcompat.app.AppCompatDelegate;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.chip.ChipGroup;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;

import gr.care4all.app.R;
import gr.care4all.app.data.model.User;
import gr.care4all.app.data.repository.DemoUsers;
import gr.care4all.app.search.SearchCriteria;
import gr.care4all.app.testing.TestUsers;
import gr.care4all.app.ui.account.SignInActivity;
import gr.care4all.app.ui.branch.BranchActivity;
import gr.care4all.app.ui.common.SearchExtras;
import gr.care4all.app.ui.favorites.FavoritesActivity;
import gr.care4all.app.ui.filters.SearchFiltersActivity;
import gr.care4all.app.ui.home.HomeActivity;
import gr.care4all.app.ui.profile.ProfileActivity;
import gr.care4all.app.ui.results.SearchResultsActivity;
import gr.care4all.app.ui.services.ServiceSelectionActivity;

/** Αγαπημένα, πρόσφατες αναζητήσεις και ρυθμίσεις (Robolectric, όχι κινητό). */
@RunWith(RobolectricTestRunner.class)
public class FavoritesAndSettingsTest {

    private static final User ARIS = DemoUsers.ARIS;

    @Test
    public void heart_isSharedByResultsBranchAndFavorites() {
        TestUsers.signIn(ARIS);
        SearchResultsActivity results = openResults();
        waitUntil(() -> count(results, R.id.resultsList) == 2);
        assertFalse(heartOf(results, R.id.resultsList).isSelected());
        heartOf(results, R.id.resultsList).performClick();
        waitUntil(() -> heartOf(results, R.id.resultsList).isSelected());

        BranchActivity branch = open(BranchActivity.class, BranchActivity.createIntent(
                RuntimeEnvironment.getApplication(), 1, patrasSearch())).get();
        waitUntil(() -> "Αφαίρεση από τα αγαπημένα: Στοά Barber".contentEquals(favoriteTitle(branch)));

        FavoritesActivity favorites = open(FavoritesActivity.class).get();
        waitUntil(() -> count(favorites, R.id.favoritesList) == 1);
        assertEquals("Στοά Barber", rowText(favorites, R.id.favoritesList, 0, R.id.nameText));
        assertEquals("Το κατάστημα που ξεχώρισες στην Πάτρα.", text(favorites, R.id.countText));

        // Αφαίρεση και αναίρεση. Η αλλαγή φαίνεται αμέσως και στην ανοιχτή C08.
        heartOf(favorites, R.id.favoritesList).performClick();
        waitUntil(() -> isVisible(favorites, R.id.emptyState));
        waitUntil(() -> "Προσθήκη στα αγαπημένα: Στοά Barber".contentEquals(favoriteTitle(branch)));
        favorites.findViewById(com.google.android.material.R.id.snackbar_action).performClick();
        waitUntil(() -> count(favorites, R.id.favoritesList) == 1);

        // Από εδώ το κατάστημα ανοίγει χωρίς υπηρεσίες και ώρες προηγούμενης αναζήτησης.
        row(favorites, R.id.favoritesList, 0).performClick();
        SearchCriteria criteria = SearchExtras.readCriteria(
                nextIntent(favorites, BranchActivity.class));
        assertTrue(criteria.getServiceIds().isEmpty());
        assertTrue(criteria.isWholeDay());
    }

    @Test
    public void guest_cannotSaveFavorite() {
        SearchResultsActivity results = openResults();
        waitUntil(() -> count(results, R.id.resultsList) == 2);
        heartOf(results, R.id.resultsList).performClick();
        idle();
        assertEquals("Τα αγαπημένα αποθηκεύονται μόνο για συνδεδεμένους χρήστες.",
                text(results, com.google.android.material.R.id.snackbar_text));
        assertFalse(heartOf(results, R.id.resultsList).isSelected());

        FavoritesActivity favorites = open(FavoritesActivity.class).get();
        waitForText(favorites, R.id.emptyTitle, "Συνδέσου για να δεις τα αγαπημένα σου");
        click(favorites, R.id.emptyButton);
        openNext(favorites, SignInActivity.class);
    }

    @Test
    public void recentSearch_returnsWithOneTap() {
        ServiceSelectionActivity services = open(ServiceSelectionActivity.class).get();
        waitUntil(() -> count(services, R.id.servicesList) == 5);
        assertFalse(isVisible(services, R.id.recentSection));

        EditText input = services.findViewById(R.id.searchInput);
        input.setText("δεν υπάρχει");
        input.onEditorAction(EditorInfo.IME_ACTION_DONE);
        input.setText("χτενισμα");
        input.onEditorAction(EditorInfo.IME_ACTION_DONE);
        input.setText("");
        waitUntil(() -> isVisible(services, R.id.recentSection));
        ChipGroup chips = services.findViewById(R.id.recentChips);
        assertEquals("Κρατάμε μόνο ό,τι βρήκε υπηρεσία", 1, chips.getChildCount());

        chips.getChildAt(0).performClick();
        assertEquals("χτενισμα", input.getText().toString());
        waitUntil(() -> count(services, R.id.servicesList) == 1);
        assertFalse(isVisible(services, R.id.recentSection));

        input.setText("");
        click(services, R.id.clearRecentButton);
        waitUntil(() -> !isVisible(services, R.id.recentSection));
    }

    @Test
    public void defaultRadius_isUsedByNextSearch() {
        HomeActivity home = open(HomeActivity.class).get();
        ProfileActivity profile = open(ProfileActivity.class).get();
        Spinner radius = profile.findViewById(R.id.radiusSpinner);
        assertEquals("3\u00A0km", radius.getSelectedItem());
        radius.setSelection(4);

        waitUntil(() -> {
            home.findViewById(R.id.findAppointmentButton).performClick();
            Intent intent = shadowOf(home)
                    .getNextStartedActivityForResult().intent;
            return SearchExtras.readCriteria(intent).getRadiusMeters() == 8000;
        });
    }

    @Test
    public void radiusOfOpenSearch_isKeptAfterRotation() {
        Intent intent = new Intent().putExtra(SearchExtras.CRITERIA,
                patrasSearch().withRadiusMeters(5000));
        SearchFiltersActivity filters = open(SearchFiltersActivity.class, intent)
                .recreate().get();
        assertEquals("5 km", text(filters, R.id.radiusText));
    }

    @Test
    public void theme_isAppliedAndRemembered() {
        ProfileActivity profile = open(ProfileActivity.class).get();
        assertEquals(AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM,
                AppCompatDelegate.getDefaultNightMode());
        click(profile, R.id.themeDark);
        assertEquals(AppCompatDelegate.MODE_NIGHT_YES, AppCompatDelegate.getDefaultNightMode());
        ProfileActivity reopened = open(ProfileActivity.class).get();
        MaterialButton darkButton = reopened.findViewById(R.id.themeDark);
        waitUntil(darkButton::isChecked);
    }

    private static SearchResultsActivity openResults() {
        return open(SearchResultsActivity.class,
                new Intent().putExtra(SearchExtras.CRITERIA, patrasSearch())).get();
    }

    private static View heartOf(Activity activity, int listId) {
        return row(activity, listId, 0).findViewById(R.id.favoriteButton);
    }

    /** Τι θα έκανε τώρα το πάτημα της καρδιάς στην C08. */
    private static CharSequence favoriteTitle(BranchActivity branch) {
        return branch.findViewById(R.id.favoriteButton).getContentDescription();
    }
}
