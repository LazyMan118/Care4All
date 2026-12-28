package gr.care4all.app.ui;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.robolectric.Shadows.shadowOf;
import static gr.care4all.app.testing.Screens.click;
import static gr.care4all.app.testing.Screens.count;
import static gr.care4all.app.testing.Screens.isVisible;
import static gr.care4all.app.testing.Screens.open;
import static gr.care4all.app.testing.Screens.openNext;
import static gr.care4all.app.testing.Screens.reopen;
import static gr.care4all.app.testing.Screens.row;
import static gr.care4all.app.testing.Screens.text;
import static gr.care4all.app.testing.Screens.waitForText;
import static gr.care4all.app.testing.Screens.waitUntil;
import static gr.care4all.app.testing.TestPhotos.createFromCamera;
import static gr.care4all.app.testing.TestPhotos.createJpeg;
import static gr.care4all.app.testing.TestPhotos.inGallery;

import android.app.Activity;
import android.app.Application;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.provider.MediaStore;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.RatingBar;

import com.google.android.material.tabs.TabLayout;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.GraphicsMode;
import org.robolectric.shadows.ShadowActivity;
import org.robolectric.shadows.ShadowToast;

import java.io.FileNotFoundException;
import java.io.OutputStream;

import gr.care4all.app.R;
import gr.care4all.app.data.model.User;
import gr.care4all.app.data.repository.DemoUsers;
import gr.care4all.app.testing.TestUsers;
import gr.care4all.app.ui.bookings.BookingDetailsActivity;
import gr.care4all.app.ui.bookings.BookingsActivity;
import gr.care4all.app.ui.bookings.ReviewActivity;

/**
 * C15: αξιολόγηση της επίσκεψης επίδειξης. Την κάμερα την παριστάνει το test, που γράφει μια
 * φωτογραφία στο αρχείο της εφαρμογής (Robolectric, όχι κινητό).
 */
@RunWith(RobolectricTestRunner.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class ReviewScreenTest {

    private static final int DEMO_VISIT = 2906;
    private static final User ARIS = DemoUsers.ARIS;
    private static final User MARIA = DemoUsers.MARIA;

    private final Application application = RuntimeEnvironment.getApplication();

    @Before
    public void signIn() {
        TestUsers.signIn(ARIS);
    }

    @Test
    public void reviewWithCameraPhoto_goesFromHistoryToBookingDetails() throws Exception {
        BookingsActivity bookings = openHistory();
        View card = row(bookings, R.id.bookingsList, 0);
        assertEquals(View.VISIBLE, card.findViewById(R.id.reviewButton).getVisibility());
        assertEquals(View.GONE, card.findViewById(R.id.detailsButton).getVisibility());
        card.findViewById(R.id.reviewButton).performClick();

        ReviewActivity review = openNext(bookings, ReviewActivity.class).get();
        waitForText(review, R.id.branchNameText, "Σκάλα Barber");
        assertEquals("Κούρεμα και γένια · 1 Δεκ 2026", text(review, R.id.visitText));
        assertEquals("CA-2906 · επίδειξη", text(review, R.id.codeText));
        assertFalse(review.findViewById(R.id.submitButton).isEnabled());

        rate(review, 4);
        assertEquals("Πολύ καλή", text(review, R.id.ratingText));
        writeComment(review, "  Στην ώρα τους.  ");
        assertEquals("18 / 500", text(review, R.id.counterText));

        takePicture(review, createFromCamera(1600, 1200));
        waitUntil(() -> photosOf(review, R.id.photoRow) == 1);

        // Διπλό πάτημα: δημιουργείται μία αξιολόγηση και η οθόνη κλείνει μία φορά.
        review.findViewById(R.id.submitButton).performClick();
        review.findViewById(R.id.submitButton).performClick();
        waitUntil(review::isFinishing);
        assertEquals("Ευχαριστούμε! Η αξιολόγηση αποθηκεύτηκε.",
                ShadowToast.getTextOfLatestToast());

        // Η κάρτα δεν προτείνει δεύτερη αξιολόγηση. Τα στοιχεία δείχνουν την πρώτη.
        waitUntil(() -> row(bookings, R.id.bookingsList, 0)
                .findViewById(R.id.reviewButton).getVisibility() == View.GONE);
        row(bookings, R.id.bookingsList, 0).findViewById(R.id.detailsButton).performClick();
        BookingDetailsActivity details = openNext(bookings, BookingDetailsActivity.class).get();
        waitUntil(() -> isVisible(details, R.id.reviewSection));
        assertEquals(4, ((RatingBar) details.findViewById(R.id.ratingBar)).getRating(), 0);
        assertEquals("Στην ώρα τους.", text(details, R.id.commentText));
        assertEquals(1, photosOf(details, R.id.reviewPhotoRow));
        assertFalse(isVisible(details, R.id.reviewButton));
        assertTrue(isVisible(details, R.id.repeatButton));
    }

    @Test
    public void cancelledCapture_leavesFormAsItWas() throws Exception {
        ReviewActivity review = openReview().get();
        rate(review, 5);
        writeComment(review, "Ωραία δουλειά");
        click(review, R.id.cameraButton);
        ShadowActivity.IntentForResult request = shadowOf(review).getNextStartedActivityForResult();
        Uri target = cameraFile(request);
        // Η κάμερα πρόλαβε να δημιουργήσει το αρχείο πριν πατηθεί το «Άκυρο».
        write(target, new byte[0]);
        shadowOf(review).receiveResult(request.intent, Activity.RESULT_CANCELED, null);

        waitUntil(() -> !exists(target));
        assertEquals(0, photosOf(review, R.id.photoRow));
        assertEquals("Εξαιρετική", text(review, R.id.ratingText));
        assertEquals("Ωραία δουλειά", text(review, R.id.commentInput));
        assertTrue(review.findViewById(R.id.submitButton).isEnabled());
    }

    @Test
    public void phoneWithoutCamera_suggestsGallery() {
        ReviewActivity review = openReview().get();
        // Από εδώ και πέρα ανοίγουν μόνο εφαρμογές που υπάρχουν, και κάμερα δεν υπάρχει.
        shadowOf(application).checkActivities(true);
        click(review, R.id.cameraButton);
        assertEquals("Δεν βρέθηκε κάμερα. Μπορείς να διαλέξεις φωτογραφία από τη συλλογή.",
                text(review, com.google.android.material.R.id.snackbar_text));
        assertTrue(review.findViewById(R.id.galleryButton).isEnabled());
    }

    @Test
    public void galleryPhotos_areUpToThreeAndCanBeRemoved() {
        ReviewActivity review = openReview().get();
        for (int i = 1; i <= 3; i++) {
            pickFromGallery(review, createJpeg(30 * i, 20));
            int expected = i;
            waitUntil(() -> photosOf(review, R.id.photoRow) == expected);
        }
        assertFalse(review.findViewById(R.id.cameraButton).isEnabled());
        assertFalse(review.findViewById(R.id.galleryButton).isEnabled());

        ViewGroup photos = review.findViewById(R.id.photoRow);
        photos.getChildAt(0).findViewById(R.id.removeButton).performClick();
        assertEquals(2, photosOf(review, R.id.photoRow));
        assertTrue(review.findViewById(R.id.cameraButton).isEnabled());

        pickFromGallery(review, "όχι εικόνα".getBytes());
        waitUntil(() -> review.findViewById(
                com.google.android.material.R.id.snackbar_text) != null);
        assertEquals("Η φωτογραφία δεν διαβάζεται. Δοκίμασε κάποια άλλη.",
                text(review, com.google.android.material.R.id.snackbar_text));
        assertEquals(2, photosOf(review, R.id.photoRow));
    }

    @Test
    public void form_survivesRotation() {
        ActivityController<ReviewActivity> controller = openReview();
        rate(controller.get(), 3);
        writeComment(controller.get(), "Καλά");
        pickFromGallery(controller.get(), createJpeg(40, 30));
        ReviewActivity first = controller.get();
        waitUntil(() -> photosOf(first, R.id.photoRow) == 1);

        ReviewActivity rotated = controller.recreate().get();
        waitForText(rotated, R.id.branchNameText, "Σκάλα Barber");
        assertEquals("Καλή", text(rotated, R.id.ratingText));
        assertEquals(3, ((RatingBar) rotated.findViewById(R.id.ratingBar)).getRating(), 0);
        assertEquals("Καλά", text(rotated, R.id.commentInput));
        assertEquals("4 / 500", text(rotated, R.id.counterText));
        assertEquals(1, photosOf(rotated, R.id.photoRow));
        assertTrue(rotated.findViewById(R.id.submitButton).isEnabled());
    }

    /** Σε κινητό με λίγη μνήμη το Android κλείνει συχνά την εφαρμογή όσο είναι ανοιχτή η κάμερα. */
    @Test
    public void pictureTakenWhileAppWasClosed_isNotLost() throws Exception {
        ActivityController<ReviewActivity> controller = openReview();
        rate(controller.get(), 5);
        click(controller.get(), R.id.cameraButton);
        ShadowActivity.IntentForResult request =
                shadowOf(controller.get()).getNextStartedActivityForResult();
        write(cameraFile(request), createJpeg(40, 30));
        Bundle savedState = new Bundle();
        controller.pause().stop().saveInstanceState(savedState);

        ReviewActivity reopened = reopen(ReviewActivity.class,
                ReviewActivity.createIntent(application, DEMO_VISIT), savedState).get();
        reopened.getActivityResultRegistry()
                .dispatchResult(request.requestCode, Activity.RESULT_OK, null);
        waitUntil(() -> photosOf(reopened, R.id.photoRow) == 1);
        assertEquals("Εξαιρετική", text(reopened, R.id.ratingText));
    }

    @Test
    public void visitOfAnotherUser_cannotBeOpened() {
        ReviewActivity review = openReview().get();
        assertFalse(review.isFinishing());
        TestUsers.signIn(MARIA);
        waitUntil(review::isFinishing);
        assertNull(ShadowToast.getLatestToast());
    }

    // ----- Βοηθητικές μέθοδοι -----

    private static BookingsActivity openHistory() {
        BookingsActivity bookings = open(BookingsActivity.class).get();
        TabLayout tabs = bookings.findViewById(R.id.tabs);
        tabs.selectTab(tabs.getTabAt(1));
        waitUntil(() -> count(bookings, R.id.bookingsList) == 1);
        return bookings;
    }

    private ActivityController<ReviewActivity> openReview() {
        ActivityController<ReviewActivity> controller = open(ReviewActivity.class,
                ReviewActivity.createIntent(application, DEMO_VISIT));
        waitForText(controller.get(), R.id.branchNameText, "Σκάλα Barber");
        return controller;
    }

    private static void rate(Activity review, int stars) {
        ((RatingBar) review.findViewById(R.id.ratingBar)).setRating(stars);
    }

    private static void writeComment(Activity review, String comment) {
        ((EditText) review.findViewById(R.id.commentInput)).setText(comment);
    }

    private static int photosOf(Activity activity, int rowId) {
        return ((ViewGroup) activity.findViewById(rowId)).getChildCount();
    }

    private void takePicture(Activity review, byte[] photo) throws Exception {
        click(review, R.id.cameraButton);
        ShadowActivity.IntentForResult request = shadowOf(review).getNextStartedActivityForResult();
        assertEquals(MediaStore.ACTION_IMAGE_CAPTURE, request.intent.getAction());
        write(cameraFile(request), photo);
        shadowOf(review).receiveResult(request.intent, Activity.RESULT_OK, null);
    }

    /** Πού ζήτησε η εφαρμογή να γραφτεί η φωτογραφία. */
    private static Uri cameraFile(ShadowActivity.IntentForResult request) {
        return request.intent.getParcelableExtra(MediaStore.EXTRA_OUTPUT, Uri.class);
    }

    private static void pickFromGallery(Activity review, byte[] photo) {
        click(review, R.id.galleryButton);
        ShadowActivity.IntentForResult request = shadowOf(review).getNextStartedActivityForResult();
        assertNotNull("Δεν άνοιξε η συλλογή", request);
        shadowOf(review).receiveResult(request.intent, Activity.RESULT_OK,
                new Intent().setData(inGallery(photo)));
    }

    private void write(Uri target, byte[] content) throws Exception {
        try (OutputStream output = application.getContentResolver().openOutputStream(target)) {
            output.write(content);
        }
    }

    private boolean exists(Uri file) {
        try {
            application.getContentResolver().openInputStream(file).close();
            return true;
        } catch (FileNotFoundException e) {
            return false;
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }
}
