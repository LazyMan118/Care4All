package gr.care4all.app.testing;

import static org.robolectric.Shadows.shadowOf;

import android.graphics.Bitmap;
import android.net.Uri;

import androidx.exifinterface.media.ExifInterface;

import org.robolectric.RuntimeEnvironment;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.file.Files;

/** Φωτογραφίες JPEG όπως θα τις έδινε η κάμερα ή η συλλογή του κινητού. */
public final class TestPhotos {

    private TestPhotos() {
    }

    /**
     * Κάθετη λήψη όπως τη γράφουν οι περισσότερες κάμερες: η εικόνα είναι πλαγιασμένη και το
     * αρχείο σημειώνει ότι θέλει στροφή 90 μοιρών. Έχει και την τοποθεσία λήψης.
     */
    public static byte[] createFromCamera(int width, int height) throws IOException {
        File file = File.createTempFile("camera", ".jpg");
        try (OutputStream output = new FileOutputStream(file)) {
            output.write(createJpeg(width, height));
        }
        ExifInterface details = new ExifInterface(file);
        details.setAttribute(ExifInterface.TAG_ORIENTATION,
                String.valueOf(ExifInterface.ORIENTATION_ROTATE_90));
        details.setLatLong(38.2463, 21.7351);
        details.saveAttributes();
        return Files.readAllBytes(file.toPath());
    }

    public static byte[] createJpeg(int width, int height) {
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                .compress(Bitmap.CompressFormat.JPEG, 90, output);
        return output.toByteArray();
    }

    /** Ένα αρχείο άλλης εφαρμογής, π.χ. της συλλογής, που διαβάζεται μέσω ContentResolver. */
    public static Uri inGallery(byte[] content) {
        Uri uri = Uri.parse("content://gallery/" + content.length);
        shadowOf(RuntimeEnvironment.getApplication().getContentResolver())
                .registerInputStreamSupplier(uri, () -> new ByteArrayInputStream(content));
        return uri;
    }
}
