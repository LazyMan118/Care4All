package gr.care4all.app.data.repository;

import android.content.Context;

import androidx.core.content.ContextCompat;
import androidx.datastore.preferences.rxjava3.RxPreferenceDataStoreBuilder;
import androidx.room.Room;

import java.time.Clock;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;

import io.reactivex.rxjava3.schedulers.Schedulers;

import gr.care4all.app.data.local.AppDatabase;
import gr.care4all.app.data.local.PreferencesStore;
import gr.care4all.app.data.local.ReviewPhotoStore;

/**
 * Ό,τι υπάρχει μία φορά σε κάθε κινητό: η τοπική βάση, οι ρυθμίσεις, οι φωτογραφίες, ο χρήστης, το
 * ρολόι και τα νήματα. Από αυτά φτιάχνονται όλα τα repositories.
 *
 * Τα tests της έκδοσης online δημιουργούν δύο, σαν δύο κινητά που δεν γνωρίζονται μεταξύ τους.
 */
public final class Device {

    /** Πάντα σε ώρα Ελλάδας. */
    public final Clock clock;
    public final AppDatabase database;
    public final PreferencesStore preferences;
    public final SessionRepository session;
    public final ReviewPhotoStore photoStore;
    /** Ένα νήμα για το αποθηκευμένο περιεχόμενο, άρα οι εγγραφές γίνονται με τη σειρά τους. */
    public final Executor diskExecutor = Executors.newSingleThreadExecutor();
    /** Το κύριο νήμα, το μόνο που επιτρέπεται να αλλάζει οθόνες. */
    public final Executor mainExecutor;

    public Device(Context context, Clock clock, String databaseFile, String settingsFile) {
        this.clock = clock;
        mainExecutor = ContextCompat.getMainExecutor(context);
        database = Room.databaseBuilder(context, AppDatabase.class, databaseFile).build();
        // Ένα νήμα και για τις ρυθμίσεις, ώστε δύο γρήγορες αλλαγές να γράφονται με τη σειρά τους.
        preferences = new PreferencesStore(new RxPreferenceDataStoreBuilder(context, settingsFile)
                .setIoScheduler(Schedulers.single()).build());
        session = new SessionRepository(preferences, database.userDao());
        photoStore = new ReviewPhotoStore(context, diskExecutor, mainExecutor);
    }
}
