package gr.care4all.app.data.local;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static gr.care4all.app.testing.TestPhotos.createFromCamera;
import static gr.care4all.app.testing.TestPhotos.createJpeg;
import static gr.care4all.app.testing.TestPhotos.inGallery;

import android.app.Application;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;

import androidx.exifinterface.media.ExifInterface;
import androidx.test.core.app.ApplicationProvider;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import java.io.File;
import java.util.Arrays;
import java.util.Collections;
import java.util.concurrent.atomic.AtomicReference;

/** Τα αρχεία των φωτογραφιών, με πραγματική επεξεργασία εικόνας από το Robolectric. */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class ReviewPhotoStoreTest {

    private final Context context = ApplicationProvider.getApplicationContext();
    private final ReviewPhotoStore store =
            new ReviewPhotoStore(context, Runnable::run, Runnable::run);

    @Test
    public void cameraPhoto_becomesSmallUprightAndWithoutLocation() throws Exception {
        File copy = store.getFile(addDraft(createFromCamera(3000, 2000)));

        Bitmap bitmap = BitmapFactory.decodeFile(copy.getPath());
        assertEquals(ReviewPhotoStore.MAX_SIDE, bitmap.getHeight());
        assertEquals(853, bitmap.getWidth(), 1);
        assertNull(new ExifInterface(copy).getLatLong());
    }

    @Test
    public void smallPhoto_keepsItsSize() {
        Bitmap bitmap = BitmapFactory.decodeFile(
                store.getFile(addDraft(createJpeg(400, 300))).getPath());
        assertEquals(400, bitmap.getWidth());
        assertEquals(300, bitmap.getHeight());
    }

    @Test
    public void fileThatIsNotImage_isRejected() {
        assertNull(addDraft("Αυτό δεν είναι φωτογραφία".getBytes()));
    }

    @Test
    public void submittedPhoto_survivesCleaningOfDrafts() {
        String submitted = addDraft(createJpeg(40, 30));
        String abandoned = addDraft(createJpeg(50, 30));

        assertEquals("Όποιο πρόχειρο έσβησε στο μεταξύ το Android παραλείπεται",
                Collections.singletonList(submitted),
                store.keepDrafts(Arrays.asList(submitted, "cleared.jpg")));
        store.deleteDraft(submitted);
        store.deleteDraft(abandoned);

        assertTrue(store.getFile(submitted).getPath().startsWith(context.getFilesDir().getPath()));
        assertTrue(store.getFile(submitted).exists());
        assertFalse(store.getFile(abandoned).exists());
    }

    private String addDraft(byte[] photo) {
        AtomicReference<String> name = new AtomicReference<>();
        store.addDraft(inGallery(photo), name::set);
        return name.get();
    }
}
