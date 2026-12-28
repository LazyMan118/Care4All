package gr.care4all.app.ui;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static gr.care4all.app.testing.Screens.count;
import static gr.care4all.app.testing.Screens.idle;
import static gr.care4all.app.testing.Screens.isVisible;
import static gr.care4all.app.testing.Screens.open;
import static gr.care4all.app.testing.Screens.rowText;
import static gr.care4all.app.testing.Screens.text;
import static gr.care4all.app.testing.Screens.waitUntil;

import android.app.Activity;

import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.tabs.TabLayout;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;

import gr.care4all.app.R;
import gr.care4all.app.data.model.User;
import gr.care4all.app.data.repository.DemoUsers;
import gr.care4all.app.testing.TestBookings;
import gr.care4all.app.testing.TestUsers;
import gr.care4all.app.ui.bookings.BookingsActivity;

/** C12: οι τρεις καρτέλες, το κουμπί «Νέα αναζήτηση» και η θέση της λίστας. */
@RunWith(RobolectricTestRunner.class)
public class BookingsScreenTest {

    private static final User ARIS = DemoUsers.ARIS;

    @Test
    public void everyTab_hasOneClearNextStep() {
        BookingsActivity bookings = open(BookingsActivity.class).get();
        waitUntil(() -> isVisible(bookings, R.id.emptyState));
        assertTrue("Ο επισκέπτης πρώτα συνδέεται", isVisible(bookings, R.id.emptyButton));
        assertFalse(isVisible(bookings, R.id.newSearchButton));

        TestUsers.signIn(ARIS);
        waitUntil(() -> isVisible(bookings, R.id.newSearchButton));
        assertFalse(isVisible(bookings, R.id.emptyButton));
        assertEquals("Δεν έχεις επόμενο ραντεβού", text(bookings, R.id.emptyTitle));

        selectTab(bookings, 1);
        waitUntil(() -> count(bookings, R.id.bookingsList) == 1);
        assertFalse("Θα σκέπαζε τα κουμπιά των καρτών", isVisible(bookings, R.id.newSearchButton));
        selectTab(bookings, 2);
        waitUntil(() -> isVisible(bookings, R.id.emptyState));
        assertEquals("Δεν υπάρχουν ακυρωμένες κρατήσεις", text(bookings, R.id.emptyTitle));
    }

    /** Ο χρήστης γυρίζει από τα στοιχεία μιας κράτησης στο σημείο όπου ήταν. */
    @Test
    public void changedBooking_doesNotMoveTheList() {
        RuntimeEnvironment.setQualifiers("+h440dp");
        TestBookings.book(ARIS, "17:30");
        int last = TestBookings.book(ARIS, "18:05");
        BookingsActivity bookings = open(BookingsActivity.class).get();
        waitUntil(() -> count(bookings, R.id.bookingsList) == 2);
        RecyclerView list = bookings.findViewById(R.id.bookingsList);
        list.scrollBy(0, list.getHeight());
        idle();
        int offset = list.computeVerticalScrollOffset();
        assertTrue("Η λίστα έχει μετακινηθεί", offset > 0);

        TestBookings.changeTime(last, "18:10");
        waitUntil(() -> rowText(bookings, R.id.bookingsList, 1, R.id.timeText).contains("18:10"));
        assertEquals(offset, list.computeVerticalScrollOffset());
    }

    private static void selectTab(Activity bookings, int position) {
        TabLayout tabs = bookings.findViewById(R.id.tabs);
        tabs.selectTab(tabs.getTabAt(position));
        idle();
    }
}
