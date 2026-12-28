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

import android.content.Intent;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;

import gr.care4all.app.R;
import gr.care4all.app.data.model.User;
import gr.care4all.app.data.repository.DemoUsers;
import gr.care4all.app.search.SearchCriteria;
import gr.care4all.app.testing.TestUsers;
import gr.care4all.app.ui.bookings.BookingsActivity;
import gr.care4all.app.ui.branch.BranchActivity;
import gr.care4all.app.ui.common.SearchExtras;
import gr.care4all.app.ui.home.HomeActivity;
import gr.care4all.app.ui.profile.ProfileActivity;

/** Αρχική, κάτω μενού και δοκιμαστικοί χρήστες (Robolectric, όχι κινητό). */
@RunWith(RobolectricTestRunner.class)
public class HomeScreenTest {

    private static final User ARIS = DemoUsers.ARIS;
    private static final User MARIA = DemoUsers.MARIA;

    @Test
    public void repeatCard_appearsOnlyForUserWithCompletedVisit() {
        HomeActivity home = open(HomeActivity.class).get();
        assertFalse("Ο επισκέπτης δεν έχει ιστορικό", isVisible(home, R.id.repeatSection));

        TestUsers.signIn(ARIS);
        waitUntil(() -> isVisible(home, R.id.repeatSection));

        TestUsers.signIn(MARIA);
        waitUntil(() -> !isVisible(home, R.id.repeatSection));
    }

    @Test
    public void repeat_opensSameBranchWithSameServices() {
        TestUsers.signIn(ARIS);
        HomeActivity home = open(HomeActivity.class).get();
        waitUntil(() -> isVisible(home, R.id.repeatSection));
        click(home, R.id.repeatCard);

        BranchActivity branch = openNext(home, BranchActivity.class).get();
        waitForText(branch, R.id.nameText, "Σκάλα Barber");
        assertEquals("23 €", text(branch, R.id.totalText));
        assertEquals("35 λεπτά", text(branch, R.id.totalDetailText));
    }

    @Test
    public void nearbyBranch_keepsOnlyServicesItOffers() {
        HomeActivity home = open(HomeActivity.class).get();
        // Η γρήγορη αναζήτηση έχει ήδη επιλέξει κούρεμα και γένια.
        click(home, R.id.quickSearchCard);
        shadowOf(home).getNextStartedActivityForResult();
        // Πιο κοντά στην πλατεία είναι το Άνθος Nails, που δεν προσφέρει καμία από τις δύο.
        assertEquals("Άνθος Nails", rowText(home, R.id.nearbyList, 0, R.id.nameText));
        row(home, R.id.nearbyList, 0).performClick();

        BranchActivity branch = openNext(home, BranchActivity.class).get();
        waitForText(branch, R.id.nameText, "Άνθος Nails");
        assertFalse(branch.findViewById(R.id.nextButton).isEnabled());

        row(branch, R.id.servicesList, 0).performClick();
        waitForText(branch, R.id.totalText, "15 €");
        assertTrue(branch.findViewById(R.id.nextButton).isEnabled());
    }

    /** Η ημέρα και η ώρα μιας αναζήτησης ακολουθούν μόνο όσα καταστήματα αφορά. */
    @Test
    public void nearbyBranch_ignoresSearchForOtherServices() {
        HomeActivity home = open(HomeActivity.class,
                new Intent().putExtra(SearchExtras.CRITERIA, patrasSearch())).get();
        assertEquals("Άνθος Nails", rowText(home, R.id.nearbyList, 0, R.id.nameText));
        row(home, R.id.nearbyList, 0).performClick();
        SearchCriteria forNails = SearchExtras.readCriteria(nextIntent(home, BranchActivity.class));
        assertTrue(forNails.getServiceIds().isEmpty());
        assertTrue(forNails.isWholeDay());

        assertEquals("Στοά Barber", rowText(home, R.id.nearbyList, 1, R.id.nameText));
        row(home, R.id.nearbyList, 1).performClick();
        SearchCriteria forBarber = SearchExtras.readCriteria(
                nextIntent(home, BranchActivity.class));
        assertEquals(patrasSearch().getServiceIds(), forBarber.getServiceIds());
        assertEquals(patrasSearch().getStartTime(), forBarber.getStartTime());
    }

    @Test
    public void bottomMenu_opensBookingsAndProfile() {
        HomeActivity home = open(HomeActivity.class).get();
        click(home, R.id.nav_bookings);
        BookingsActivity bookings = openNext(home, BookingsActivity.class).get();
        waitUntil(() -> isVisible(bookings, R.id.emptyState));
        assertEquals("Συνδέσου για να δεις τις κρατήσεις σου", text(bookings, R.id.emptyTitle));

        click(bookings, R.id.nav_profile);
        ProfileActivity profile = openNext(bookings, ProfileActivity.class).get();
        assertTrue("Οι καρτέλες δεν στοιβάζονται", bookings.isFinishing());
        assertEquals("Επισκέπτης", text(profile, R.id.userName));
    }

    @Test
    public void eachUser_seesOnlyOwnBookings() {
        TestUsers.signIn(ARIS);
        BookingsActivity bookings = open(BookingsActivity.class).get();
        ((com.google.android.material.tabs.TabLayout) bookings.findViewById(R.id.tabs))
                .getTabAt(1).select();
        waitUntil(() -> count(bookings, R.id.bookingsList) == 1);

        TestUsers.signIn(MARIA);
        idle();
        waitUntil(() -> count(bookings, R.id.bookingsList) == 0);
    }
}
