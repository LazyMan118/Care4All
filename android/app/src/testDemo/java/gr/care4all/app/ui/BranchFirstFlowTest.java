package gr.care4all.app.ui;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.robolectric.Shadows.shadowOf;
import static gr.care4all.app.testing.Screens.click;
import static gr.care4all.app.testing.Screens.clickCategory;
import static gr.care4all.app.testing.Screens.count;
import static gr.care4all.app.testing.Screens.isVisible;
import static gr.care4all.app.testing.Screens.open;
import static gr.care4all.app.testing.Screens.openNext;
import static gr.care4all.app.testing.Screens.row;
import static gr.care4all.app.testing.Screens.rowText;
import static gr.care4all.app.testing.Screens.text;
import static gr.care4all.app.testing.Screens.waitForText;
import static gr.care4all.app.testing.Screens.waitUntil;
import static gr.care4all.app.testing.TestBranches.TUESDAY;
import static gr.care4all.app.testing.TestBranches.patrasSearch;

import android.Manifest;
import android.content.Intent;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;

import java.time.LocalDate;
import java.util.Collections;

import gr.care4all.app.R;
import gr.care4all.app.data.repository.DemoUsers;
import gr.care4all.app.search.SearchCriteria;
import gr.care4all.app.testing.TestUsers;
import gr.care4all.app.ui.bookings.BookingConfirmationActivity;
import gr.care4all.app.ui.bookings.BookingsActivity;
import gr.care4all.app.ui.branch.BranchActivity;
import gr.care4all.app.ui.branches.BranchListActivity;
import gr.care4all.app.ui.checkout.CheckoutActivity;
import gr.care4all.app.ui.common.SearchExtras;
import gr.care4all.app.ui.home.HomeActivity;
import gr.care4all.app.ui.map.MapActivity;
import gr.care4all.app.ui.time.TimeSelectionActivity;

/**
 * Οι διαδρομές Β και Γ: ο πελάτης διαλέγει πρώτα κατάστημα, από τη λίστα ή τον χάρτη, και φτάνει
 * μέχρι την αποθηκευμένη κράτηση. Τρέχουν μέσα στο Robolectric, όχι σε κινητό. Το ρολόι δείχνει
 * Κυριακή 27/12/2026, 10:00 και η αρχική κρατά μια παλιά αναζήτηση για Τρίτη 17:00–19:00.
 */
@RunWith(RobolectricTestRunner.class)
public class BranchFirstFlowTest {

    private static final int ANTHOS = 10;
    private static final int MANICURE = 9;

    @Before
    public void signIn() {
        shadowOf(RuntimeEnvironment.getApplication())
                .grantPermissions(Manifest.permission.POST_NOTIFICATIONS);
        TestUsers.signIn(DemoUsers.ARIS);
    }

    @Test
    public void fromDirectoryToSavedBooking() {
        HomeActivity home = openHome();
        click(home, R.id.allBranchesButton);
        BranchListActivity list = openNext(home, BranchListActivity.class).get();
        waitUntil(() -> count(list, R.id.branchesList) == 11);
        row(list, R.id.branchesList, 0).performClick();

        BranchActivity branch = openNext(list, BranchActivity.class).get();
        waitForText(branch, R.id.nameText, "Άνθος Nails");
        // Η επόμενη ημέρα που είναι ανοιχτό και όχι η Τρίτη της παλιάς αναζήτησης.
        assertEquals("Δευτέρα 10:00 – 14:30 / 17:00 – 20:30", text(branch, R.id.hoursText));
        assertEquals("Χωρίς επιλογή δεν υπάρχει τιμή", "Καμία επιλογή",
                text(branch, R.id.totalText));
        assertFalse(branch.findViewById(R.id.nextButton).isEnabled());
        bookFirstService(branch, "15 €", "Δευτέρα 28 Δεκεμβρίου στις 10:00");
    }

    @Test
    public void fromMapToSavedBooking() {
        HomeActivity home = openHome();
        click(home, R.id.mapButton);
        MapActivity map = openNext(home, MapActivity.class).get();
        waitForText(map, R.id.nameText, "Άνθος Nails");
        clickCategory(map, "Μαλλιά");
        waitForText(map, R.id.nameText, "Μωβ Hair Studio");
        click(map, R.id.branchCard);

        BranchActivity branch = openNext(map, BranchActivity.class).get();
        waitForText(branch, R.id.nameText, "Μωβ Hair Studio");
        bookFirstService(branch, "4 €", "Δευτέρα 28 Δεκεμβρίου στις 10:00");
    }

    /** Από τη C08 ως την κράτηση, με την πρώτη υπηρεσία και την πρώτη ελεύθερη ώρα. */
    private static void bookFirstService(BranchActivity branch, String price, String when) {
        String name = text(branch, R.id.nameText);
        row(branch, R.id.servicesList, 0).performClick();
        waitForText(branch, R.id.totalText, price);
        click(branch, R.id.nextButton);

        TimeSelectionActivity times = openNext(branch, TimeSelectionActivity.class).get();
        waitUntil(() -> times.findViewById(R.id.nextButton).isEnabled());
        // Δεν ζητήθηκε ποτέ διάστημα, άρα δεν υπάρχει τίποτα να συγκριθεί με όλη την ημέρα.
        assertFalse(isVisible(times, R.id.rangeChips));
        click(times, R.id.nextButton);

        CheckoutActivity checkout = openNext(times, CheckoutActivity.class).get();
        waitUntil(() -> checkout.findViewById(R.id.confirmButton).isEnabled());
        click(checkout, R.id.confirmButton);
        waitUntil(() -> shadowOf(checkout).peekNextStartedActivity() != null);
        BookingConfirmationActivity confirmation =
                openNext(checkout, BookingConfirmationActivity.class).get();
        waitForText(confirmation, R.id.whenText, when);

        BookingsActivity bookings = open(BookingsActivity.class).get();
        waitUntil(() -> count(bookings, R.id.bookingsList) == 1);
        assertEquals(name, rowText(bookings, R.id.bookingsList, 0, R.id.summaryName));
    }

    /** Χωρίς διάστημα αναζήτησης τα μηνύματα μιλούν για ολόκληρη την ημέρα. */
    @Test
    public void dayWithoutFreeTime_isExplainedWithoutHours() {
        LocalDate sunday = TUESDAY.plusDays(5);
        SearchCriteria closedDay = patrasSearch().withWholeDay().withDate(sunday)
                .withServiceIds(Collections.singleton(MANICURE));
        BranchActivity branch = open(BranchActivity.class, BranchActivity.createIntent(
                RuntimeEnvironment.getApplication(), ANTHOS, closedDay)).get();
        waitForText(branch, R.id.firstTimeText,
                "Δεν υπάρχει κενό Κυριακή 3 Ιαν. Δες άλλες ημέρες στο επόμενο βήμα.");
        assertTrue(branch.findViewById(R.id.nextButton).isEnabled());
        click(branch, R.id.nextButton);

        TimeSelectionActivity times = openNext(branch, TimeSelectionActivity.class).get();
        waitForText(times, R.id.messageText, "Δεν υπάρχει ελεύθερη ώρα αυτή την ημέρα."
                + " Δοκίμασε άλλη ημερομηνία ή χωρίς προτίμηση επαγγελματία.");
        assertFalse(times.findViewById(R.id.nextButton).isEnabled());
    }

    private static HomeActivity openHome() {
        return open(HomeActivity.class,
                new Intent().putExtra(SearchExtras.CRITERIA, patrasSearch())).get();
    }
}
