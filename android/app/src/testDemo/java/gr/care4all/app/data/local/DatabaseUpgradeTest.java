package gr.care4all.app.data.local;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import android.app.Application;
import android.content.Context;
import android.database.sqlite.SQLiteDatabase;

import androidx.room.Room;
import androidx.test.core.app.ApplicationProvider;

import org.json.JSONArray;
import org.json.JSONObject;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.time.LocalDateTime;
import java.util.Collections;

import gr.care4all.app.catalog.CatalogChoice;
import gr.care4all.app.data.model.BookingStatus;
import gr.care4all.app.data.repository.DemoUsers;
import gr.care4all.app.data.repository.LocalBranchRepository;
import gr.care4all.app.testing.TestClock;

/**
 * Όποιος είχε παλαιότερη έκδοση της εφαρμογής δεν χάνει τις κρατήσεις του με την ενημέρωση.
 * Η παλιά βάση φτιάχνεται από το σχήμα που είχε αποθηκεύσει τότε η Room στο app/schemas.
 */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class)
public class DatabaseUpgradeTest {

    private static final LocalDateTime START = LocalDateTime.of(2026, 12, 29, 17, 30);

    private final Context context = ApplicationProvider.getApplicationContext();

    @Test
    public void bookingOfVersion1_isStillThereInCurrentVersion() throws Exception {
        try (SQLiteDatabase old = createOldDatabase(1)) {
            insertBooking(old);
        }
        AppDatabase database = openCurrentVersion();
        checkBooking(database);

        // Οι νέοι πίνακες δουλεύουν κανονικά πάνω στα παλιά δεδομένα.
        FavoriteEntity favorite = new FavoriteEntity();
        favorite.userId = 1;
        favorite.branchId = 2;
        favorite.savedAt = START;
        database.favoriteDao().insert(favorite);
        assertEquals(1, countFavorites(database));
        database.close();
    }

    @Test
    public void dataOfVersion2_isStillThereAndVisitCanBeReviewed() throws Exception {
        try (SQLiteDatabase old = createOldDatabase(2)) {
            insertBooking(old);
            old.execSQL("INSERT INTO local_favorites (user_id, branch_id, saved_at)"
                    + " VALUES (1, 2, 0)");
        }
        AppDatabase database = openCurrentVersion();
        checkBooking(database);
        assertEquals(1, countFavorites(database));
        assertNull(database.bookingDao().findBooking(2907).review);

        ReviewEntity review = new ReviewEntity();
        review.bookingId = 2907;
        review.rating = 5;
        database.reviewDao().insertReview(review);
        assertEquals(5, database.bookingDao().findBooking(2907).review.record.rating);
        database.close();
    }

    /** Μέχρι την έκδοση 3 η κράτηση δεν είχε όνομα πελάτη και δεν υπήρχε πίνακας χρηστών. */
    @Test
    public void bookingOfVersion3_getsItsCustomerName() throws Exception {
        try (SQLiteDatabase old = createOldDatabase(3)) {
            insertBooking(old);
        }
        AppDatabase database = openCurrentVersion();
        checkBooking(database);
        assertEquals("", database.bookingDao().findBooking(2907).record.customerName);

        database.userDao().addMissing(Collections.singletonList(
                UserEntity.from(DemoUsers.ARIS, START)));
        database.bookingDao().fillMissingCustomerNames();
        assertEquals("Άρης Μάρκου", database.bookingDao().findBooking(2907).record.customerName);
        database.close();
    }

    /** Η έκδοση 5 πρόσθεσε τον κατάλογο και τον αριθμό αλλαγής, για την έκδοση online. */
    @Test
    public void bookingOfVersion4_isStillThereNextToTheEmptyCatalog() throws Exception {
        try (SQLiteDatabase old = createOldDatabase(4)) {
            insertBooking(old);
        }
        AppDatabase database = openCurrentVersion();
        checkBooking(database);
        assertEquals(0, database.bookingDao().findBooking(2907).record.version);
        assertNull(database.bookingDao().findBooking(2907).branch.details);
        assertEquals(0, database.query("SELECT * FROM cached_services", null).getCount());
        assertEquals(0, database.query("SELECT * FROM cached_busy_times", null).getCount());
        database.close();
    }

    /** Η έκδοση 6 κρατά και τη φωτογραφία του καταστήματος δίπλα στην κράτηση. */
    @Test
    public void bookingOfVersion5_hasNoPhotoUntilTheCatalogIsWrittenAgain() throws Exception {
        try (SQLiteDatabase old = createOldDatabase(5)) {
            insertBooking(old);
            old.execSQL("INSERT INTO local_favorites (user_id, branch_id, saved_at)"
                    + " VALUES (1, 2, 0)");
        }
        AppDatabase database = openCurrentVersion();
        checkBooking(database);
        assertEquals(1, countFavorites(database));
        assertEquals("", database.bookingDao().findBooking(2907).branch.photo);

        LocalBranchRepository catalog = new LocalBranchRepository(
                database, new TestClock(START.minusDays(2)), Runnable::run, Runnable::run);
        catalog.open(CatalogChoice.BASIC);
        checkBooking(database);
        assertEquals("green_barber_chair",
                database.bookingDao().findBooking(2907).branch.photo);
        database.close();
    }

    private static void insertBooking(SQLiteDatabase old) {
        old.execSQL("INSERT INTO cached_branches"
                + " (branch_id, name, address, latitude, longitude, synced_at)"
                + " VALUES (2, 'Σκάλα Barber', 'Γ. Ρούφου', 38.2, 21.7, 0)");
        old.execSQL("INSERT INTO cached_bookings"
                + " (booking_id, request_id, user_id, branch_id, status, final_total_cents,"
                + " paid_cents, late_fee_cents, refunded_cents, cancellation_terms, is_demo)"
                + " VALUES (2907, 'request', 1, 2, 'CONFIRMED', 2300, 230, 230, 0, 'Όροι', 0)");
        long start = Converters.toMillis(START);
        long end = Converters.toMillis(START.plusMinutes(20));
        old.execSQL("INSERT INTO cached_items"
                + " (booking_id, line_no, service_id, service_name, employee_id, employee_name,"
                + " starts_at, ends_at, agreed_price_cents)"
                + " VALUES (2907, 1, 1, 'Ανδρικό κούρεμα', 2, 'Νίκος Κ.', "
                + start + ", " + end + ", 2300)");
    }

    /** Εδώ εκτελούνται οι αναβαθμίσεις. Αν έλειπε κάποια, η Room θα σταματούσε με σφάλμα. */
    private AppDatabase openCurrentVersion() {
        return Room.databaseBuilder(context, AppDatabase.class, AppDatabase.FILE_NAME)
                .allowMainThreadQueries().build();
    }

    private static void checkBooking(AppDatabase database) {
        Booking booking = database.bookingDao().findBooking(2907);
        assertEquals(BookingStatus.CONFIRMED, booking.getStatus());
        assertEquals(START, booking.getStart());
        assertEquals(2300, booking.record.finalTotalCents);
        assertEquals("Όροι", booking.record.cancellationTerms);
        assertEquals("Σκάλα Barber", booking.branch.name);
    }

    private static int countFavorites(AppDatabase database) {
        return database.query("SELECT * FROM local_favorites", null).getCount();
    }

    /** Εκτελεί τις εντολές CREATE που έχει καταγράψει η Room για αυτή την έκδοση. */
    private SQLiteDatabase createOldDatabase(int version) throws Exception {
        File schemaFile = new File("schemas/" + AppDatabase.class.getName(), version + ".json");
        JSONObject schema = new JSONObject(new String(
                Files.readAllBytes(schemaFile.toPath()), StandardCharsets.UTF_8))
                .getJSONObject("database");

        File databaseFile = context.getDatabasePath(AppDatabase.FILE_NAME);
        databaseFile.getParentFile().mkdirs();
        SQLiteDatabase database = SQLiteDatabase.openOrCreateDatabase(databaseFile, null);
        JSONArray tables = schema.getJSONArray("entities");
        for (int i = 0; i < tables.length(); i++) {
            JSONObject table = tables.getJSONObject(i);
            String name = table.getString("tableName");
            database.execSQL(table.getString("createSql").replace("${TABLE_NAME}", name));
            JSONArray indices = table.optJSONArray("indices");
            for (int j = 0; indices != null && j < indices.length(); j++) {
                database.execSQL(indices.getJSONObject(j).getString("createSql")
                        .replace("${TABLE_NAME}", name));
            }
        }
        JSONArray setup = schema.getJSONArray("setupQueries");
        for (int i = 0; i < setup.length(); i++) {
            database.execSQL(setup.getString(i));
        }
        database.setVersion(version);
        return database;
    }
}
