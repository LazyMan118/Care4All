package gr.care4all.app.data.local;

import androidx.room.AutoMigration;
import androidx.room.Database;
import androidx.room.RoomDatabase;
import androidx.room.TypeConverters;

/**
 * Η τοπική βάση SQLite της εφαρμογής, σύμφωνα με το διάγραμμα 15.
 *
 * Κάθε αλλαγή πίνακα απαιτεί μεγαλύτερο version και migration. Το σχήμα κάθε έκδοσης γράφεται στον
 * φάκελο app/schemas. Από τη σύγκριση των δύο σχημάτων η Room γράφει μόνη της την αναβάθμιση
 * (AutoMigration) και τα δεδομένα του χρήστη μένουν στη θέση τους.
 */
@Database(version = 6,
        entities = {
                ServiceEntity.class,
                BranchEntity.class,
                BusyTimeEntity.class,
                BookingEntity.class,
                BookingItemEntity.class,
                FavoriteEntity.class,
                RecentSearchEntity.class,
                ReviewEntity.class,
                ReviewImageEntity.class,
                UserEntity.class
        },
        autoMigrations = {
                // 1 -> 2: προστέθηκαν τα αγαπημένα και οι πρόσφατες αναζητήσεις.
                @AutoMigration(from = 1, to = 2),
                // 2 -> 3: προστέθηκαν οι αξιολογήσεις και οι φωτογραφίες τους.
                @AutoMigration(from = 2, to = 3),
                // 3 -> 4: προστέθηκαν τα στοιχεία των χρηστών και το όνομα του πελάτη στην κράτηση.
                @AutoMigration(from = 3, to = 4),
                // 4 -> 5: προστέθηκαν το αντίγραφο του καταλόγου, οι δεσμευμένες ώρες και ο αριθμός
                // αλλαγής κάθε κράτησης, για τον συγχρονισμό της έκδοσης online.
                @AutoMigration(from = 4, to = 5),
                // 5 -> 6: προστέθηκε η φωτογραφία κάθε καταστήματος.
                @AutoMigration(from = 5, to = 6)
        })
@TypeConverters(Converters.class)
public abstract class AppDatabase extends RoomDatabase {

    public static final String FILE_NAME = "care4all.db";

    public abstract CatalogDao catalogDao();

    public abstract BookingDao bookingDao();

    public abstract FavoriteDao favoriteDao();

    public abstract RecentSearchDao recentSearchDao();

    public abstract ReviewDao reviewDao();

    public abstract UserDao userDao();
}
