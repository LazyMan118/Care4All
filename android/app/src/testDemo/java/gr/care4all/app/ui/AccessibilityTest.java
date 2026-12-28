package gr.care4all.app.ui;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static gr.care4all.app.testing.Screens.count;
import static gr.care4all.app.testing.Screens.open;
import static gr.care4all.app.testing.Screens.row;
import static gr.care4all.app.testing.Screens.waitUntil;
import static gr.care4all.app.testing.TestBranches.patrasSearch;

import android.app.Activity;
import android.app.Application;
import android.content.Intent;
import android.text.Layout;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.core.view.ViewCompat;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.GraphicsMode;

import java.util.ArrayList;
import java.util.List;

import gr.care4all.app.R;
import gr.care4all.app.data.repository.DemoUsers;
import gr.care4all.app.search.SearchCriteria;
import gr.care4all.app.testing.Screens;
import gr.care4all.app.testing.TestBookings;
import gr.care4all.app.testing.TestUsers;
import gr.care4all.app.ui.account.SignInActivity;
import gr.care4all.app.ui.area.AreaActivity;
import gr.care4all.app.ui.bookings.BookingDetailsActivity;
import gr.care4all.app.ui.bookings.BookingsActivity;
import gr.care4all.app.ui.branch.BranchActivity;
import gr.care4all.app.ui.business.BusinessCalendarActivity;
import gr.care4all.app.ui.checkout.CheckoutActivity;
import gr.care4all.app.ui.common.SearchExtras;
import gr.care4all.app.ui.filters.SearchFiltersActivity;
import gr.care4all.app.ui.home.HomeActivity;
import gr.care4all.app.ui.map.MapActivity;
import gr.care4all.app.ui.profile.ProfileActivity;
import gr.care4all.app.ui.results.SearchResultsActivity;
import gr.care4all.app.ui.services.ServiceSelectionActivity;
import gr.care4all.app.ui.time.TimeSelectionActivity;

/**
 * Κουμπιά που πατιούνται εύκολα, ονόματα για τον TalkBack και γράμματα στο 200%, σε όλες τις οθόνες
 * μιας κράτησης. Με το NATIVE το Robolectric μετρά τα πραγματικά γράμματα, όχι κατά προσέγγιση.
 */
@RunWith(RobolectricTestRunner.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class AccessibilityTest {

    /** Το μικρότερο μέγεθος κουμπιού που συνιστά το Material Design. */
    private static final int TOUCH_TARGET_DP = 48;
    private static final float LARGEST_TEXT = 2f;

    @Test
    public void buttons_areLargeEnoughAndHaveAName() {
        for (Activity screen : openAllScreens()) {
            float density = screen.getResources().getDisplayMetrics().density;
            for (View view : visibleViews(screen)) {
                if (view.isClickable()
                        && (view instanceof Button || view instanceof ImageButton)) {
                    String name = nameOf(view);
                    String where = screen.getClass().getSimpleName() + ", «" + name + "», "
                            + view.getWidth() / density + " x " + view.getHeight() / density;
                    assertFalse(where, name.isEmpty());
                    assertTrue(where, view.getWidth() >= TOUCH_TARGET_DP * density);
                    assertTrue(where, view.getHeight() >= TOUCH_TARGET_DP * density);
                }
            }
        }
    }

    @Test
    public void largestText_neverCutsAWordInTwo() {
        RuntimeEnvironment.setFontScale(LARGEST_TEXT);
        for (Activity screen : openAllScreens()) {
            for (View view : visibleViews(screen)) {
                if (view instanceof TextView && !(view instanceof EditText)) {
                    TextView textView = (TextView) view;
                    String where = screen.getClass().getSimpleName() + ", «" + textView.getText()
                            + "»";
                    assertFalse(where, isAnyWordCut(textView.getLayout()));
                }
            }
        }
    }

    /** Το κουτάκι δίπλα στην υπηρεσία δεν έχει όνομα, άρα την επιλογή τη λέει ολόκληρη η γραμμή. */
    @Test
    public void serviceRow_saysIfItIsSelected() {
        Activity services = open(ServiceSelectionActivity.class,
                new Intent().putExtra(SearchExtras.CRITERIA, patrasSearch())).get();
        waitUntil(() -> count(services, R.id.servicesList) > 0);

        assertEquals("Επιλεγμένο", ViewCompat.getStateDescription(
                row(services, R.id.servicesList, 0)));

        row(services, R.id.servicesList, 0).performClick();
        waitUntil(() -> "Μη επιλεγμένο".contentEquals(ViewCompat.getStateDescription(
                row(services, R.id.servicesList, 0))));
    }

    /**
     * Αν κάποια γραμμή τελειώνει με γράμμα και η επόμενη αρχίζει επίσης με γράμμα. Εξαιρείται το
     * email: είναι μία «λέξη» χωρίς κενά και, όταν δεν χωρά, συνεχίζει στην επόμενη γραμμή.
     */
    private static boolean isAnyWordCut(Layout layout) {
        if (layout == null || layout.getText().toString().contains("@")) {
            return false;
        }
        CharSequence text = layout.getText();
        for (int line = 0; line < layout.getLineCount() - 1; line++) {
            int end = layout.getLineEnd(line);
            if (Character.isLetter(text.charAt(end - 1)) && Character.isLetter(text.charAt(end))) {
                return true;
            }
        }
        return false;
    }

    /** Ό,τι θα διάβαζε ο TalkBack: η περιγραφή ή, αν δεν υπάρχει, το κείμενο. */
    private static String nameOf(View view) {
        CharSequence name = view.getContentDescription();
        if (name == null && view instanceof TextView) {
            name = ((TextView) view).getText();
        }
        return name == null ? "" : name.toString();
    }

    private static List<View> visibleViews(Activity screen) {
        List<View> views = new ArrayList<>();
        views.add(screen.getWindow().getDecorView());
        // Κάθε view που βρίσκουμε προσθέτει στο τέλος της λίστας τα παιδιά του.
        for (int i = 0; i < views.size(); i++) {
            if (views.get(i) instanceof ViewGroup) {
                ViewGroup group = (ViewGroup) views.get(i);
                for (int child = 0; child < group.getChildCount(); child++) {
                    if (group.getChildAt(child).isShown()) {
                        views.add(group.getChildAt(child));
                    }
                }
            }
        }
        return views;
    }

    private static List<Activity> openAllScreens() {
        Application app = RuntimeEnvironment.getApplication();
        SearchCriteria criteria = patrasSearch();
        Intent search = new Intent().putExtra(SearchExtras.CRITERIA, criteria);
        int booking = TestBookings.book(DemoUsers.ARIS, "17:30");

        List<Activity> screens = new ArrayList<>();
        screens.add(open(SignInActivity.class).get());
        screens.add(open(HomeActivity.class).get());
        screens.add(open(ServiceSelectionActivity.class, search).get());
        screens.add(open(SearchFiltersActivity.class, search).get());
        screens.add(open(AreaActivity.class).get());
        Activity results = open(SearchResultsActivity.class, search).get();
        waitUntil(() -> count(results, R.id.resultsList) == 2);
        screens.add(results);
        screens.add(open(MapActivity.class, MapActivity.createIntent(app, criteria)).get());
        screens.add(open(BranchActivity.class,
                BranchActivity.createIntent(app, TestBookings.SKALA, criteria)).get());
        Activity times = open(TimeSelectionActivity.class, TimeSelectionActivity.createIntent(
                app, TestBookings.SKALA, criteria)).get();
        waitUntil(() -> count(times, R.id.timesList) > 0);
        screens.add(times);
        screens.add(open(CheckoutActivity.class, CheckoutActivity.createIntent(
                app, TestBookings.planAt("18:10"))).get());
        Activity bookings = open(BookingsActivity.class).get();
        waitUntil(() -> count(bookings, R.id.bookingsList) == 1);
        screens.add(bookings);
        screens.add(open(BookingDetailsActivity.class,
                BookingDetailsActivity.createIntent(app, booking)).get());
        screens.add(open(ProfileActivity.class).get());
        TestUsers.signIn(DemoUsers.ELENI);
        screens.add(open(BusinessCalendarActivity.class).get());
        Screens.idle();
        return screens;
    }
}
