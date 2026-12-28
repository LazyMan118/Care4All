package gr.care4all.app.data.local;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Matrix;
import android.net.Uri;

import androidx.core.content.FileProvider;
import androidx.exifinterface.media.ExifInterface;

import java.io.File;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Executor;
import java.util.function.Consumer;

/**
 * Τα αρχεία των φωτογραφιών που συνοδεύουν τις αξιολογήσεις, στον ιδιωτικό χώρο της εφαρμογής.
 *
 * Όσο ο χρήστης συμπληρώνει τη φόρμα, οι φωτογραφίες είναι πρόχειρες και βρίσκονται στην cache.
 * Μόνο με την υποβολή μεταφέρονται στον μόνιμο φάκελο. Κάθε φωτογραφία αντιγράφεται σε μικρότερο
 * μέγεθος. Το αντίγραφο δεν κρατά όσα γράφει η κάμερα μέσα στο αρχείο, π.χ. την τοποθεσία λήψης.
 */
public class ReviewPhotoStore {

    /** Η μεγάλη πλευρά του αντιγράφου σε pixels. Αρκεί για την οθόνη ενός κινητού. */
    static final int MAX_SIDE = 1280;

    private static final int JPEG_QUALITY = 85;

    private final Context context;
    private final Executor diskExecutor;
    private final Executor mainExecutor;
    private final File cameraFolder;
    private final File draftFolder;
    private final File reviewFolder;

    public ReviewPhotoStore(Context context, Executor diskExecutor, Executor mainExecutor) {
        this.context = context.getApplicationContext();
        this.diskExecutor = diskExecutor;
        this.mainExecutor = mainExecutor;
        // Το ίδιο όνομα φακέλου γράφει και το res/xml/shared_files.xml.
        cameraFolder = new File(context.getCacheDir(), "camera");
        draftFolder = new File(context.getCacheDir(), "review_drafts");
        reviewFolder = new File(context.getFilesDir(), "review_photos");
    }

    // ----- Κάμερα -----

    /**
     * Η διεύθυνση όπου θα γράψει τη φωτογραφία η εφαρμογή της κάμερας. Το FileProvider ανοίγει
     * στην άλλη εφαρμογή μόνο αυτό το αρχείο και όχι τον υπόλοιπο ιδιωτικό μας χώρο.
     */
    public Uri createCameraFile() {
        cameraFolder.mkdirs();
        return FileProvider.getUriForFile(context, context.getPackageName() + ".files",
                new File(cameraFolder, createName()));
    }

    /** Σβήνει την πλήρη φωτογραφία της κάμερας, αφού τελειώσει τυχόν αντιγραφή της. */
    public void deleteCameraFile(Uri file) {
        diskExecutor.execute(() -> context.getContentResolver().delete(file, null, null));
    }

    // ----- Πρόχειρες φωτογραφίες -----

    /**
     * Αντιγράφει μια φωτογραφία της κάμερας ή της συλλογής στα πρόχειρα.
     *
     * @param onResult παίρνει το όνομα του αρχείου ή null αν η φωτογραφία δεν διαβάζεται
     */
    public void addDraft(Uri source, Consumer<String> onResult) {
        diskExecutor.execute(() -> {
            String name = createName();
            boolean saved = saveSmallCopy(source, new File(draftFolder, name));
            mainExecutor.execute(() -> onResult.accept(saved ? name : null));
        });
    }

    public void deleteDraft(String name) {
        diskExecutor.execute(() -> new File(draftFolder, name).delete());
    }

    /** Κάνει μόνιμα τα πρόχειρα. Επιστρέφει όσα υπήρχαν ακόμη στην cache. */
    public List<String> keepDrafts(List<String> names) {
        reviewFolder.mkdirs();
        List<String> kept = new ArrayList<>();
        for (String name : names) {
            if (new File(draftFolder, name).renameTo(new File(reviewFolder, name))) {
                kept.add(name);
            }
        }
        return kept;
    }

    /** Το αρχείο μιας φωτογραφίας, είτε έχει υποβληθεί είτε είναι ακόμη πρόχειρη. */
    public File getFile(String name) {
        File submitted = new File(reviewFolder, name);
        return submitted.exists() ? submitted : new File(draftFolder, name);
    }

    /** Σβήνει κάθε φωτογραφία, υποβεβλημένη ή πρόχειρη. Καλείται από νήμα παρασκηνίου. */
    public void deleteAll() {
        for (File folder : new File[]{cameraFolder, draftFolder, reviewFolder}) {
            File[] files = folder.listFiles();
            for (int i = 0; files != null && i < files.length; i++) {
                files[i].delete();
            }
        }
    }

    private static String createName() {
        return UUID.randomUUID() + ".jpg";
    }

    // ----- Μικρό αντίγραφο -----

    private boolean saveSmallCopy(Uri source, File target) {
        draftFolder.mkdirs();
        try (OutputStream output = new FileOutputStream(target)) {
            Bitmap bitmap = readSmall(source);
            return bitmap != null
                    && bitmap.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, output);
        } catch (IOException | SecurityException e) {
            return false;
        }
    }

    /** Επιστρέφει null αν το αρχείο δεν είναι εικόνα που ξέρει να διαβάζει το Android. */
    private Bitmap readSmall(Uri source) throws IOException {
        // Πρώτα μόνο οι διαστάσεις: ολόκληρη μια φωτογραφία 12 MP θα έπιανε 48 MB στη μνήμη.
        BitmapFactory.Options options = new BitmapFactory.Options();
        options.inJustDecodeBounds = true;
        try (InputStream input = open(source)) {
            BitmapFactory.decodeStream(input, null, options);
        }

        // Με inSampleSize 2 διαβάζεται ένα στα δύο pixels κάθε πλευράς, με 4 ένα στα τέσσερα.
        options.inJustDecodeBounds = false;
        options.inSampleSize = 1;
        int longSide = Math.max(options.outWidth, options.outHeight);
        while (longSide / (options.inSampleSize * 2) >= MAX_SIDE) {
            options.inSampleSize *= 2;
        }
        Bitmap bitmap;
        try (InputStream input = open(source)) {
            bitmap = BitmapFactory.decodeStream(input, null, options);
        }
        return bitmap == null ? null : shrinkAndTurn(bitmap, readRotation(source));
    }

    /** Η κάμερα συχνά αποθηκεύει πλαγιασμένη εικόνα και σημειώνει στο αρχείο πόσο να στραφεί. */
    private int readRotation(Uri source) throws IOException {
        try (InputStream input = open(source)) {
            return new ExifInterface(input).getRotationDegrees();
        }
    }

    private static Bitmap shrinkAndTurn(Bitmap bitmap, int degrees) {
        float longSide = Math.max(bitmap.getWidth(), bitmap.getHeight());
        float scale = Math.min(1, MAX_SIDE / longSide);
        Matrix matrix = new Matrix();
        matrix.postScale(scale, scale);
        matrix.postRotate(degrees);
        return Bitmap.createBitmap(
                bitmap, 0, 0, bitmap.getWidth(), bitmap.getHeight(), matrix, true);
    }

    private InputStream open(Uri source) throws IOException {
        InputStream input = context.getContentResolver().openInputStream(source);
        if (input == null) {
            throw new FileNotFoundException(source.toString());
        }
        return input;
    }
}
