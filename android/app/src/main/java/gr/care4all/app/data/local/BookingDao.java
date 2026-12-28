package gr.care4all.app.data.local;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Transaction;
import androidx.room.Update;
import androidx.room.Upsert;

import java.time.LocalDateTime;
import java.util.List;

import gr.care4all.app.search.BusyTime;

/**
 * Τα ερωτήματα για τις κρατήσεις. Γράφουμε μόνο το interface και η Room παράγει τον κώδικα.
 *
 * Όσες μέθοδοι επιστρέφουν LiveData εκτελούνται μόνες τους εκτός του UI thread και ξανατρέχουν
 * κάθε φορά που αλλάζουν οι πίνακες. Οι υπόλοιπες καλούνται μόνο από το νήμα της βάσης.
 */
@Dao
public interface BookingDao {

    /**
     * Οι ώρες που δεσμεύουν οι ενεργές κρατήσεις του κινητού, μαζί με τα τηλεφωνικά ραντεβού της
     * επίδειξης. Όσες κρατήσεις ακυρώθηκαν έχουν ελευθερωθεί.
     */
    String BUSY_TIMES = "SELECT employee_id AS employeeId, starts_at AS start, ends_at AS `end`"
            + " FROM cached_items"
            + " INNER JOIN cached_bookings ON cached_bookings.booking_id = cached_items.booking_id"
            + " WHERE status NOT IN ('CANCELLED', 'NO_SHOW') AND ends_at > :after"
            + " UNION ALL SELECT employee_id, starts_at, ends_at"
            + " FROM cached_busy_times WHERE ends_at > :after";

    // Το @Transaction χρειάζεται γιατί κάθε Booking διαβάζεται με περισσότερα από ένα ερωτήματα.
    @Transaction
    @Query("SELECT * FROM cached_bookings WHERE user_id = :userId")
    LiveData<List<Booking>> observeBookings(int userId);

    @Transaction
    @Query("SELECT * FROM cached_bookings WHERE branch_id IN (:branchIds)")
    LiveData<List<Booking>> observeBranchBookings(List<Integer> branchIds);

    @Transaction
    @Query("SELECT * FROM cached_bookings WHERE booking_id = :bookingId")
    LiveData<Booking> observeBooking(int bookingId);

    @Transaction
    @Query("SELECT * FROM cached_bookings WHERE booking_id = :bookingId")
    Booking findBooking(int bookingId);

    @Transaction
    @Query("SELECT * FROM cached_bookings WHERE request_id = :requestId")
    Booking findByRequestId(String requestId);

    @Query(BUSY_TIMES)
    LiveData<List<BusyTime>> observeBusyTimes(LocalDateTime after);

    @Query(BUSY_TIMES)
    List<BusyTime> findBusyTimes(LocalDateTime after);

    /** Επιστρέφει το booking_id που έδωσε η βάση. */
    @Insert
    long insertBooking(BookingEntity booking);

    @Insert
    void insertItems(List<BookingItemEntity> items);

    @Update
    void updateBooking(BookingEntity booking);

    @Query("DELETE FROM cached_items WHERE booking_id = :bookingId")
    void deleteItems(int bookingId);

    // ----- Αντίγραφα από αλλού: από τον server ή, στην demo, από τον κατάλογο της εφαρμογής -----

    /** Ο αριθμός αλλαγής του αντιγράφου ή null αν η κράτηση δεν υπάρχει στο κινητό. */
    @Query("SELECT version FROM cached_bookings WHERE booking_id = :bookingId")
    Integer findVersion(int bookingId);

    /** Προσθέτει ή ενημερώνει. Το id το έχει δώσει ήδη ο server. */
    @Upsert
    void saveBooking(BookingEntity booking);

    /**
     * Προσθέτει τα νέα καταστήματα και ενημερώνει τα υπάρχοντα. Δεν χρησιμοποιούμε το REPLACE,
     * γιατί διαγράφει πρώτα τη γραμμή και θα έσπαγε τα ξένα κλειδιά των κρατήσεων.
     */
    @Upsert
    void saveBranches(List<BranchEntity> branches);

    /** Μαζί με κάθε κράτηση διαγράφονται και οι υπηρεσίες της (onDelete = CASCADE). */
    @Query("DELETE FROM cached_bookings")
    void deleteAll();

    // ----- Για την έκδοση demo -----

    /** Οι κρατήσεις πριν από την έκδοση 0.7 δεν είχαν το όνομα του πελάτη. */
    @Query("UPDATE cached_bookings SET customer_name = IFNULL("
            + "(SELECT first_name || ' ' || last_name FROM cached_users"
            + " WHERE cached_users.user_id = cached_bookings.user_id), '')"
            + " WHERE customer_name = ''")
    void fillMissingCustomerNames();

    @Insert
    void insertBookings(List<BookingEntity> bookings);

    /** Διαγράφει τις επισκέψεις του καταλόγου, που έχουν μικρότερα id από κάθε χρήστη. */
    @Query("DELETE FROM cached_bookings WHERE booking_id < :firstId")
    void deleteBookingsBefore(int firstId);
}
