package gr.care4all.app.ui;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.robolectric.Shadows.shadowOf;
import static gr.care4all.app.testing.Screens.waitUntil;

import android.graphics.Bitmap;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;
import android.widget.ImageView;

import androidx.test.core.app.ApplicationProvider;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.GraphicsMode;

import gr.care4all.app.R;
import gr.care4all.app.testing.Screens;
import gr.care4all.app.ui.common.Photos;

/** Οι φωτογραφίες διαβάζονται στο παρασκήνιο και μπαίνουν στη σωστή κάρτα. */
@RunWith(RobolectricTestRunner.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class PhotosTest {

    private final ImageView view = new ImageView(ApplicationProvider.getApplicationContext());

    @Test
    public void smallPhoto_needsTheQuarterOfTheMemory() {
        Photos.showLarge(view, "nail_polish_row");
        Bitmap large = waitForPhoto(view);
        Photos.showSmall(view, "nail_polish_row");
        waitUntil(() -> photoOf(view) != null && photoOf(view) != large);
        Bitmap small = photoOf(view);
        assertEquals(large.getWidth() / 2, small.getWidth());
        assertEquals(large.getHeight() / 2, small.getHeight());

        // Τη δεύτερη φορά η φωτογραφία μπαίνει αμέσως, χωρίς να ξαναδιαβαστεί το αρχείο.
        Photos.showLarge(view, "nail_polish_row");
        assertEquals(large, photoOf(view));
    }

    /** Μια νεότερη βάση μπορεί να αναφέρει φωτογραφία που δεν υπάρχει στο κινητό. */
    @Test
    public void unknownPhoto_keepsThePlainBackground() {
        Photos.showLarge(view, "photo_of_a_newer_version");
        ImageView next = new ImageView(ApplicationProvider.getApplicationContext());
        Photos.showLarge(next, "white_brushes");
        waitForPhoto(next);
        Screens.idle();
        assertEquals(R.drawable.bg_photo_placeholder,
                shadowOf(view.getDrawable()).getCreatedFromResId());
    }

    /** Στη γρήγορη κύλιση η ίδια κάρτα ζητά πολλές φωτογραφίες. Μένει μόνο η τελευταία. */
    @Test
    public void reusedCard_showsOnlyTheLastPhoto() {
        ImageView expected = new ImageView(ApplicationProvider.getApplicationContext());
        Photos.showLarge(view, "nail_polish_row");
        Photos.showLarge(view, "checkered_floor_chair");
        Photos.showLarge(expected, "checkered_floor_chair");
        waitForPhoto(expected);
        waitForPhoto(view);
        Screens.idle();
        assertTrue(photoOf(view).sameAs(photoOf(expected)));
    }

    private static Bitmap waitForPhoto(ImageView view) {
        waitUntil(() -> photoOf(view) != null);
        return photoOf(view);
    }

    private static Bitmap photoOf(ImageView view) {
        Drawable drawable = view.getDrawable();
        return drawable instanceof BitmapDrawable
                ? ((BitmapDrawable) drawable).getBitmap() : null;
    }
}
