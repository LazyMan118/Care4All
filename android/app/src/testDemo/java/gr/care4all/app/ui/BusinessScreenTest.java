package gr.care4all.app.ui;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static gr.care4all.app.testing.Screens.click;
import static gr.care4all.app.testing.Screens.clickDialogButton;
import static gr.care4all.app.testing.Screens.count;
import static gr.care4all.app.testing.Screens.dialog;
import static gr.care4all.app.testing.Screens.isVisible;
import static gr.care4all.app.testing.Screens.open;
import static gr.care4all.app.testing.Screens.openNext;
import static gr.care4all.app.testing.Screens.row;
import static gr.care4all.app.testing.Screens.rowText;
import static gr.care4all.app.testing.Screens.text;
import static gr.care4all.app.testing.Screens.waitForText;
import static gr.care4all.app.testing.Screens.waitUntil;
import static gr.care4all.app.testing.TestBranches.TUESDAY;

import android.widget.Spinner;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.android.controller.ActivityController;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import gr.care4all.app.R;
import gr.care4all.app.data.model.User;
import gr.care4all.app.data.repository.DemoUsers;
import gr.care4all.app.testing.TestApplication;
import gr.care4all.app.testing.TestBookings;
import gr.care4all.app.testing.TestUsers;
import gr.care4all.app.ui.bookings.BookingDetailsActivity;
import gr.care4all.app.ui.business.BusinessBookingActivity;
import gr.care4all.app.ui.business.BusinessCalendarActivity;

/**
 * Η πλευρά του καταστήματος. Κλείνει ο Άρης, συνδέεται η Ελένη που έχει τη Σκάλα και μετά ξανά ο
 * Άρης, για να φανεί ότι και οι δύο βλέπουν την ίδια κράτηση. Robolectric, όχι κινητό.
 */
@RunWith(RobolectricTestRunner.class)
public class BusinessScreenTest {

    private static final User ARIS = DemoUsers.ARIS;
    private static final User ELENI = DemoUsers.ELENI;

    @Test
    public void arrivalAndCompletion_reachTheCustomer() {
        int bookingId = TestBookings.book(ARIS, "17:30");
        TestApplication.getClock().set(TUESDAY.atTime(17, 25));

        TestUsers.signIn(ELENI);
        BusinessCalendarActivity calendar = open(BusinessCalendarActivity.class).get();
        waitUntil(() -> count(calendar, R.id.bookingsList) == 1);
        assertEquals("Τρίτη 29 Δεκεμβρίου", text(calendar, R.id.dateText));
        assertEquals("17:30", rowText(calendar, R.id.bookingsList, 0, R.id.timeText));
        assertEquals("Άρης Μάρκου", rowText(calendar, R.id.bookingsList, 0, R.id.customerName));
        assertEquals("Κούρεμα και γένια · Νίκος Κ.",
                rowText(calendar, R.id.bookingsList, 0, R.id.servicesText));
        row(calendar, R.id.bookingsList, 0).performClick();

        BusinessBookingActivity arrival = openNext(calendar, BusinessBookingActivity.class).get();
        waitForText(arrival, R.id.codeText, "CA-2907 · Σκάλα Barber");
        click(arrival, R.id.arrivedButton);
        waitForText(arrival, R.id.statusText, "Σε εξέλιξη");
        waitUntil(() -> "Σε εξέλιξη".equals(
                rowText(calendar, R.id.bookingsList, 0, R.id.statusText)));

        BookingDetailsActivity during = openCustomer(bookingId, "Σε εξέλιξη");
        assertEquals("Το κατάστημα δήλωσε ότι έφτασες.", text(during, R.id.statusNoteText));
        assertFalse(isVisible(during, R.id.cancelButton));

        BusinessBookingActivity completion = openBusiness(bookingId);
        click(completion, R.id.completedButton);
        assertEquals("Ο πελάτης πληρώνει στο κατάστημα 20,70 € και μπορεί πλέον να αξιολογήσει"
                + " την επίσκεψη.", dialogMessage());
        clickDialogButton(AlertDialog.BUTTON_POSITIVE);
        waitForText(completion, R.id.statusText, "Ολοκληρώθηκε");
        assertFalse(isVisible(completion, R.id.completedButton));

        BookingDetailsActivity after = openCustomer(bookingId, "Ολοκληρώθηκε");
        assertTrue(isVisible(after, R.id.reviewButton));
    }

    @Test
    public void lateCancellationByTheBranch_returnsEverything() {
        int bookingId = TestBookings.book(ARIS, "17:30");
        TestApplication.getClock().set(TUESDAY.atTime(17, 0));
        BusinessBookingActivity booking = openBusiness(bookingId);

        assertFalse("Δεν έφτασε ακόμη η ώρα έναρξης", isVisible(booking, R.id.noShowButton));
        click(booking, R.id.cancelButton);
        assertEquals("Επιστρέφεται στον πελάτη όλο το ποσό που πλήρωσε, 2,30 €, και η ώρα"
                + " ελευθερώνεται.", dialogMessage());
        clickDialogButton(AlertDialog.BUTTON_POSITIVE);
        waitForText(booking, R.id.statusText, "Ακυρώθηκε");

        BookingDetailsActivity customer = openCustomer(bookingId, "Ακυρώθηκε");
        assertEquals("Το κατάστημα ακύρωσε το ραντεβού. Επιστρέφεται όλο το ποσό που πλήρωσες.",
                text(customer, R.id.statusNoteText));
    }

    @Test
    public void noShow_isPossibleOnlyAfterTheStart() {
        int bookingId = TestBookings.book(ARIS, "17:30");
        TestApplication.getClock().set(TUESDAY.atTime(17, 40));
        BusinessBookingActivity booking = openBusiness(bookingId);

        assertTrue("Μπορεί απλώς να άργησε", isVisible(booking, R.id.arrivedButton));
        assertFalse(isVisible(booking, R.id.cancelButton));
        click(booking, R.id.noShowButton);
        assertEquals("Κρατούνται 2,30 € και επιστρέφονται 0 €. Η δήλωση δεν αναιρείται.",
                dialogMessage());
        clickDialogButton(AlertDialog.BUTTON_POSITIVE);
        waitForText(booking, R.id.statusText, "Μη προσέλευση");

        BookingDetailsActivity customer = openCustomer(bookingId, "Μη προσέλευση");
        assertFalse("Χωρίς επίσκεψη δεν υπάρχει αξιολόγηση",
                isVisible(customer, R.id.reviewButton));
    }

    @Test
    public void daysBeforeTheVisit_arrivalCannotBeDeclared() {
        BusinessBookingActivity booking = openBusiness(TestBookings.book(ARIS, "17:30"));
        assertFalse(isVisible(booking, R.id.arrivedButton));
        assertTrue(isVisible(booking, R.id.arrivalNoteText));
        assertTrue(isVisible(booking, R.id.cancelButton));
    }

    @Test
    public void calendar_keepsBranchAndDayAfterRotation() {
        TestUsers.signIn(ELENI);
        ActivityController<BusinessCalendarActivity> controller =
                open(BusinessCalendarActivity.class);
        // Χωρίς κρατήσεις ανοίγει στο πρώτο κατάστημα και στη σημερινή ημέρα.
        waitForText(controller.get(), R.id.dateText, "Κυριακή 27 Δεκεμβρίου");
        assertTrue(isVisible(controller.get(), R.id.emptyText));
        assertFalse(isVisible(controller.get(), R.id.todayButton));
        assertEquals("21", dayText(controller.get(), 0));

        chooseBranch(controller.get(), "Σκάλα Barber");
        click(controller.get(), R.id.nextWeekButton);
        row(controller.get(), R.id.daysList, 1).performClick();
        waitForText(controller.get(), R.id.dateText, "Τρίτη 29 Δεκεμβρίου");
        controller.recreate();

        waitForText(controller.get(), R.id.dateText, "Τρίτη 29 Δεκεμβρίου");
        assertEquals("Σκάλα Barber", branchOf(controller.get()));
        assertEquals("28", dayText(controller.get(), 0));
        click(controller.get(), R.id.todayButton);
        waitForText(controller.get(), R.id.dateText, "Κυριακή 27 Δεκεμβρίου");
    }

    @Test
    public void owner_seesOnlyOwnBranches() {
        TestUsers.signIn(ELENI);
        BusinessCalendarActivity calendar = open(BusinessCalendarActivity.class).get();
        Spinner branches = calendar.findViewById(R.id.branchSpinner);
        waitUntil(() -> branches.getCount() > 0);
        List<Object> names = new ArrayList<>();
        for (int position = 0; position < branches.getCount(); position++) {
            names.add(branches.getItemAtPosition(position));
        }
        assertEquals(Arrays.asList(
                "Στοά Barber", "Σκάλα Barber", "Φάρος Κέντρο", "Φάρος Αγυιά"), names);
    }

    /** Οι οθόνες του καταστήματος κλείνουν αμέσως, ακόμη κι αν κάποιος τις καλέσει απευθείας. */
    @Test
    public void customer_seesNothingFromTheBranchSide() {
        int bookingId = TestBookings.book(ARIS, "17:30");
        BusinessCalendarActivity calendar = open(BusinessCalendarActivity.class).get();
        waitUntil(calendar::isFinishing);

        BusinessBookingActivity booking = open(BusinessBookingActivity.class,
                BusinessBookingActivity.createIntent(
                        RuntimeEnvironment.getApplication(), bookingId)).get();
        waitUntil(booking::isFinishing);
        assertFalse(isVisible(booking, R.id.content));
    }

    // ----- Βοηθητικές μέθοδοι -----

    /** Συνδέεται ξανά ο πελάτης και ανοίγει την κράτησή του. */
    private static BookingDetailsActivity openCustomer(int bookingId, String expectedStatus) {
        TestUsers.signIn(ARIS);
        BookingDetailsActivity details = open(BookingDetailsActivity.class,
                BookingDetailsActivity.createIntent(
                        RuntimeEnvironment.getApplication(), bookingId)).get();
        waitForText(details, R.id.statusText, expectedStatus);
        return details;
    }

    /** Συνδέεται η ιδιοκτήτρια της Σκάλας και ανοίγει την ίδια κράτηση από τη δική της πλευρά. */
    private static BusinessBookingActivity openBusiness(int bookingId) {
        TestUsers.signIn(ELENI);
        BusinessBookingActivity booking = open(BusinessBookingActivity.class,
                BusinessBookingActivity.createIntent(
                        RuntimeEnvironment.getApplication(), bookingId)).get();
        waitForText(booking, R.id.customerName, "Άρης Μάρκου");
        return booking;
    }

    private static String dialogMessage() {
        TextView message = dialog().findViewById(android.R.id.message);
        return text(message);
    }

    private static String dayText(BusinessCalendarActivity calendar, int position) {
        return rowText(calendar, R.id.daysList, position, R.id.dayNumber);
    }

    private static void chooseBranch(BusinessCalendarActivity calendar, String name) {
        Spinner spinner = calendar.findViewById(R.id.branchSpinner);
        for (int position = 0; position < spinner.getCount(); position++) {
            if (name.equals(spinner.getItemAtPosition(position))) {
                spinner.setSelection(position);
            }
        }
        waitUntil(() -> name.equals(branchOf(calendar)));
    }

    private static Object branchOf(BusinessCalendarActivity calendar) {
        Spinner spinner = calendar.findViewById(R.id.branchSpinner);
        return spinner.getSelectedItem();
    }
}
