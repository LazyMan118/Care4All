package gr.care4all.app.ui.common;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.util.LruCache;
import android.widget.ImageView;

import androidx.core.content.ContextCompat;

import java.io.IOException;
import java.io.InputStream;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;

import gr.care4all.app.R;

/**
 * Δείχνει τις φωτογραφίες της εφαρμογής. Είναι αρχεία στον φάκελο assets/photos και ο κατάλογος
 * αναφέρει μόνο το όνομά τους, π.χ. «nail_polish_row». Οι δημιουργοί τους είναι στο credits.json.
 *
 * Κάθε αρχείο διαβάζεται σε νήμα παρασκηνίου, ώστε να μην κολλά η κύλιση μιας λίστας. Όσες
 * φωτογραφίες διαβάστηκαν πρόσφατα μένουν στη μνήμη.
 */
public final class Photos {

    private static final Executor LOADER = Executors.newFixedThreadPool(2);

    /** Χωρά έως το ένα όγδοο της μνήμης της εφαρμογής, μετρημένο σε kilobytes. */
    private static final LruCache<String, Bitmap> RECENT = new LruCache<String, Bitmap>(
            (int) (Runtime.getRuntime().maxMemory() / 1024 / 8)) {
        @Override
        protected int sizeOf(String key, Bitmap photo) {
            return photo.getByteCount() / 1024;
        }
    };

    private Photos() {
    }

    /** Για μικρές κάρτες. Με τη μισή ανάλυση χρειάζεται το ένα τέταρτο της μνήμης. */
    public static void showSmall(ImageView view, String name) {
        show(view, name, 2);
    }

    public static void showLarge(ImageView view, String name) {
        show(view, name, 1);
    }

    /** @param divisor με πόσο διαιρούνται το πλάτος και το ύψος του αρχείου */
    private static void show(ImageView view, String name, int divisor) {
        String key = name + "/" + divisor;
        view.setTag(R.id.photoKey, key);
        Bitmap recent = RECENT.get(key);
        if (recent != null) {
            view.setImageBitmap(recent);
            return;
        }

        view.setImageResource(R.drawable.bg_photo_placeholder);
        Context context = view.getContext().getApplicationContext();
        LOADER.execute(() -> {
            Bitmap photo = read(context, name, divisor);
            // Μένει το απλό φόντο αν ο server αναφέρει φωτογραφία που δεν έχει αυτή η έκδοση.
            if (photo != null) {
                RECENT.put(key, photo);
                ContextCompat.getMainExecutor(context).execute(() -> {
                    // Στην κύλιση η ίδια κάρτα μπορεί να δείχνει ήδη άλλο κατάστημα.
                    if (key.equals(view.getTag(R.id.photoKey))) {
                        view.setImageBitmap(photo);
                    }
                });
            }
        });
    }

    private static Bitmap read(Context context, String name, int divisor) {
        BitmapFactory.Options options = new BitmapFactory.Options();
        options.inSampleSize = divisor;
        try (InputStream file = context.getAssets().open("photos/" + name + ".webp")) {
            return BitmapFactory.decodeStream(file, null, options);
        } catch (IOException e) {
            return null;
        }
    }
}
