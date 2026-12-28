package gr.care4all.app.data.repository;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.app.Application;
import android.graphics.BitmapFactory;

import androidx.test.core.app.ApplicationProvider;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import java.io.File;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

import gr.care4all.app.catalog.CatalogChoice;
import gr.care4all.app.catalog.CatalogData;
import gr.care4all.app.data.model.Branch;
import gr.care4all.app.data.model.PhotoCredit;
import gr.care4all.app.testing.Observed;

/**
 * Κάθε φωτογραφία που μοιράζεται με την εφαρμογή έχει δημιουργό και άδεια, και κάθε κατάστημα
 * αναφέρει φωτογραφίες που υπάρχουν.
 */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class PhotoCreditRepositoryTest {

    private static final File FOLDER = new File("src/main/assets/photos");
    private static final String SUFFIX = ".webp";
    /** Οι δύο φωτογραφίες που δεν ανήκουν σε κατάστημα: της αρχικής και της σύνδεσης. */
    private static final List<String> SCREEN_PHOTOS =
            Arrays.asList("shaving_brush_bowl", "hair_curlers");

    private List<PhotoCredit> credits;

    @Before
    public void readCredits() {
        PhotoCreditRepository repository = new PhotoCreditRepository(
                ApplicationProvider.getApplicationContext().getAssets(), Runnable::run);
        credits = new Observed<>(repository.getCredits()).await(list -> true);
    }

    @Test
    public void everyPhoto_hasOneCredit() {
        Set<String> credited = new TreeSet<>();
        for (PhotoCredit credit : credits) {
            assertTrue("Δύο αναφορές για το " + credit.photo, credited.add(credit.photo));
        }
        assertEquals(photosInFolder(), credited);
        assertEquals(78, credited.size());
    }

    /** Η άδεια επιτρέπει χρήση, αλλαγή μεγέθους και αναδημοσίευση, αρκεί να φαίνεται ο δημιουργός. */
    @Test
    public void everyLicence_allowsUseInTheApp() {
        for (PhotoCredit credit : credits) {
            assertEquals(credit.photo, "CC BY 2.0", credit.license);
            assertEquals(credit.photo, "https://creativecommons.org/licenses/by/2.0/deed.en",
                    credit.licenseUrl);
            assertFalse(credit.photo, credit.author.trim().isEmpty());
            assertFalse(credit.photo, credit.title.trim().isEmpty());
            assertTrue(credit.photo, credit.sourceUrl.startsWith("https://www.flickr.com/photos/"));
        }
    }

    @Test
    public void bothCatalogues_useExistingPhotosAndNoneIsLeftOver() {
        Set<String> used = new TreeSet<>(SCREEN_PHOTOS);
        for (CatalogChoice choice : CatalogChoice.values()) {
            Set<String> usedByBranches = new TreeSet<>();
            for (Branch branch : CatalogData.load(choice).getBranches()) {
                for (String photo : branch.getPhotos()) {
                    assertTrue("Δεύτερη φορά το " + photo, usedByBranches.add(photo));
                }
            }
            used.addAll(usedByBranches);
        }
        assertEquals(photosInFolder(), used);
    }

    /**
     * Όλες έχουν αναλογία 3:2, άρα δεν παραμορφώνονται στις κάρτες. Καμία δεν είναι κάτω από 600
     * pixel, για να μη φαίνεται θολή, ούτε πάνω από 100 KB, για να ανοίγει γρήγορα.
     */
    @Test
    public void files_haveTheRightSizeForAPhone() {
        long total = 0;
        for (PhotoCredit credit : credits) {
            File file = new File(FOLDER, credit.photo + SUFFIX);
            BitmapFactory.Options size = new BitmapFactory.Options();
            size.inJustDecodeBounds = true;
            BitmapFactory.decodeFile(file.getPath(), size);
            assertTrue(credit.photo + " πλάτος " + size.outWidth,
                    size.outWidth >= 600 && size.outWidth <= 900);
            assertEquals(credit.photo, 1.5, size.outWidth / (double) size.outHeight, 0.01);
            assertTrue(credit.photo + " μέγεθος " + file.length(), file.length() < 100_000);
            total += file.length();
        }
        assertTrue("Σύνολο " + total, total < 3_000_000);
    }

    private static Set<String> photosInFolder() {
        Set<String> names = new TreeSet<>();
        for (String file : FOLDER.list((folder, name) -> name.endsWith(SUFFIX))) {
            names.add(file.substring(0, file.length() - SUFFIX.length()));
        }
        return names;
    }
}
