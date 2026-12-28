package gr.care4all.app.ui;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.robolectric.Shadows.shadowOf;
import static gr.care4all.app.testing.Screens.click;
import static gr.care4all.app.testing.Screens.dialog;
import static gr.care4all.app.testing.Screens.isVisible;
import static gr.care4all.app.testing.Screens.nextIntent;
import static gr.care4all.app.testing.Screens.open;
import static gr.care4all.app.testing.Screens.openNext;
import static gr.care4all.app.testing.Screens.row;
import static gr.care4all.app.testing.Screens.text;
import static gr.care4all.app.testing.Screens.waitForText;
import static gr.care4all.app.testing.Screens.waitUntil;
import static gr.care4all.app.testing.TestBranches.patrasSearch;

import android.content.Intent;
import android.os.Looper;
import android.view.MenuItem;
import android.widget.TextView;

import androidx.core.content.IntentCompat;
import androidx.core.view.GravityCompat;
import androidx.drawerlayout.widget.DrawerLayout;

import com.google.android.material.navigation.NavigationView;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.android.controller.ActivityController;

import java.time.Duration;

import gr.care4all.app.R;
import gr.care4all.app.data.model.User;
import gr.care4all.app.data.repository.DemoUsers;
import gr.care4all.app.data.repository.RepositoryProvider;
import gr.care4all.app.testing.TestBookings;
import gr.care4all.app.testing.TestUsers;
import gr.care4all.app.ui.bookings.BookingsActivity;
import gr.care4all.app.ui.branch.BranchActivity;
import gr.care4all.app.ui.business.BusinessCalendarActivity;
import gr.care4all.app.ui.common.SearchExtras;
import gr.care4all.app.ui.filters.SearchFiltersActivity;
import gr.care4all.app.ui.home.HomeActivity;
import gr.care4all.app.ui.profile.ProfileActivity;
import gr.care4all.app.ui.services.ServiceSelectionActivity;

/** Πλαϊνό μενού, κουμπί νέας αναζήτησης, κοινοποίηση και οδηγίες (Robolectric, όχι κινητό). */
@RunWith(RobolectricTestRunner.class)
public class NavigationAndSharingTest {

    private static final User ARIS = DemoUsers.ARIS;
    private static final User ELENI = DemoUsers.ELENI;

    @Test
    public void back_closesDrawerFirst() {
        ActivityController<HomeActivity> controller = open(HomeActivity.class);
        drawerOf(controller.get()).openDrawer(GravityCompat.START, false);
        controller.recreate();
        HomeActivity home = controller.get();
        assertTrue("Μένει ανοιχτό μετά την περιστροφή", drawerOf(home).isOpen());

        home.getOnBackPressedDispatcher().onBackPressed();
        finishSliding(drawerOf(home));
        assertFalse(drawerOf(home).isOpen());
        assertFalse(home.isFinishing());

        home.getOnBackPressedDispatcher().onBackPressed();
        assertTrue(home.isFinishing());
    }

    @Test
    public void drawer_showsUserAndOpensScreens() {
        HomeActivity home = open(HomeActivity.class).get();
        NavigationView drawer = home.findViewById(R.id.drawer);
        TextView userName = drawer.getHeaderView(0).findViewById(R.id.userName);
        assertEquals("Επισκέπτης", userName.getText().toString());
        TestUsers.signIn(ARIS);
        waitUntil(() -> "Άρης Μάρκου".contentEquals(userName.getText()));
        MenuItem businessGroup = drawer.getMenu().findItem(R.id.drawer_business);
        assertFalse("Ο πελάτης δεν έχει ημερολόγιο", businessGroup.isVisible());

        chooseFromDrawer(home, R.id.drawer_profile);
        nextIntent(home, ProfileActivity.class);
        TestUsers.signIn(ELENI);
        waitUntil(businessGroup::isVisible);
        chooseFromDrawer(home, R.id.drawer_calendar);
        nextIntent(home, BusinessCalendarActivity.class);
        chooseFromDrawer(home, R.id.drawer_about);
        TextView message = dialog().findViewById(android.R.id.message);
        assertTrue(message.getText().toString().contains("είναι υποθετικά"));
    }

    @Test
    public void newSearchFromBookings_usesDefaultRadius() {
        TestUsers.signIn(ARIS);
        RepositoryProvider.getSettingsRepository().setDefaultRadiusKm(8);
        BookingsActivity bookings = open(BookingsActivity.class).get();
        waitUntil(() -> isVisible(bookings, R.id.newSearchButton));
        click(bookings, R.id.newSearchButton);

        ServiceSelectionActivity services =
                openNext(bookings, ServiceSelectionActivity.class).get();
        waitUntil(() -> services.findViewById(R.id.continueButton) != null);
        row(services, R.id.servicesList, 0).performClick();
        click(services, R.id.continueButton);
        Intent filters = shadowOf(services).getNextStartedActivityForResult().intent;
        assertEquals(SearchFiltersActivity.class.getName(),
                filters.getComponent().getClassName());
        assertEquals(8000, SearchExtras.readCriteria(filters).getRadiusMeters());
    }

    @Test
    public void share_sendsBranchServicesAndPrice() {
        BranchActivity branch = open(BranchActivity.class, BranchActivity.createIntent(
                RuntimeEnvironment.getApplication(), TestBookings.SKALA, patrasSearch())).get();
        waitForText(branch, R.id.totalText, "23 €");
        click(branch, R.id.shareButton);

        Intent chooser = shadowOf(branch).getNextStartedActivity();
        assertEquals(Intent.ACTION_CHOOSER, chooser.getAction());
        Intent send = IntentCompat.getParcelableExtra(
                chooser, Intent.EXTRA_INTENT, Intent.class);
        assertEquals(Intent.ACTION_SEND, send.getAction());
        assertEquals("Σκάλα Barber\nΓ. Ρούφου, Άνω Πόλη, Πάτρα\n"
                + "Ανδρικό κούρεμα, Περιποίηση γενειάδας · 23\u00A0€\n"
                + "https://www.openstreetmap.org/?mlat=38.24110&mlon=21.74140"
                + "#map=17/38.24110/21.74140\n"
                + "Υποθετικό κατάστημα από την εφαρμογή Care4All.",
                send.getStringExtra(Intent.EXTRA_TEXT));
    }

    @Test
    public void directions_openMapAppOrExplain() {
        TestBookings.book(ARIS, "17:30");
        BookingsActivity bookings = open(BookingsActivity.class).get();
        row(bookings, R.id.bookingsList, 0).findViewById(R.id.directionsButton).performClick();
        Intent directions = shadowOf(bookings).getNextStartedActivity();
        assertEquals(Intent.ACTION_VIEW, directions.getAction());
        assertEquals("geo", directions.getData().getScheme());

        // Το Robolectric δεν έχει εφαρμογή χαρτών. Τώρα του ζητάμε να το λάβει υπόψη.
        shadowOf(RuntimeEnvironment.getApplication()).checkActivities(true);
        row(bookings, R.id.bookingsList, 0).findViewById(R.id.directionsButton).performClick();
        waitUntil(() -> bookings.findViewById(
                com.google.android.material.R.id.snackbar_text) != null);
        assertEquals("Δεν υπάρχει εφαρμογή χαρτών στο κινητό.",
                text(bookings, com.google.android.material.R.id.snackbar_text));

        // Ο ίδιος χάρτης ανοίγει και σαν σελίδα.
        shadowOf(RuntimeEnvironment.getApplication()).checkActivities(false);
        click(bookings, com.google.android.material.R.id.snackbar_action);
        assertEquals("https://www.openstreetmap.org/?mlat=38.24110&mlon=21.74140"
                + "#map=17/38.24110/21.74140",
                shadowOf(bookings).getNextStartedActivity().getDataString());
    }

    private static DrawerLayout drawerOf(HomeActivity home) {
        return home.findViewById(R.id.drawerLayout);
    }

    /** Στο Robolectric δεν ζωγραφίζονται καρέ, οπότε προχωράμε εμείς την κίνηση του μενού. */
    private static void finishSliding(DrawerLayout drawer) {
        for (int frame = 0; frame < 40; frame++) {
            shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(20));
            drawer.computeScroll();
        }
    }

    private static void chooseFromDrawer(HomeActivity home, int item) {
        NavigationView drawer = home.findViewById(R.id.drawer);
        drawer.getMenu().performIdentifierAction(item, 0);
    }
}
