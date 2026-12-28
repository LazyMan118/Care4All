package gr.care4all.app.data.local;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;

import java.time.LocalDateTime;
import java.util.List;

import gr.care4all.app.search.BusyTime;

/**
 * Το αντίγραφο του καταλόγου και των δεσμευμένων ωρών που κρατά η έκδοση online. Στην demo ο πίνακας
 * των δεσμευμένων ωρών έχει μόνο τα τηλεφωνικά ραντεβού.
 */
@Dao
public interface CatalogDao {

    @Query("SELECT * FROM cached_services ORDER BY service_id")
    LiveData<List<ServiceEntity>> observeServices();

    /** Μόνο όσα δημοσιεύονται αυτή τη στιγμή. */
    @Query("SELECT * FROM cached_branches WHERE details_json IS NOT NULL ORDER BY branch_id")
    LiveData<List<BranchEntity>> observePublishedBranches();

    @Query("SELECT employee_id AS employeeId, starts_at AS start, ends_at AS `end`"
            + " FROM cached_busy_times WHERE ends_at > :after")
    LiveData<List<BusyTime>> observeBusyTimes(LocalDateTime after);

    // ----- Αντικατάσταση με όσα έστειλε ο server. Καλούνται μέσα σε συναλλαγή. -----

    @Query("DELETE FROM cached_services")
    void deleteServices();

    @Insert
    void insertServices(List<ServiceEntity> services);

    /** Οι γραμμές μένουν, γιατί σε αυτές δείχνουν οι κρατήσεις και τα αγαπημένα. */
    @Query("UPDATE cached_branches SET details_json = NULL")
    void hideBranches();

    /** IGNORE: όσα καταστήματα υπάρχουν ήδη δεν αλλάζουν. */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    void addMissingBranches(List<BranchEntity> branches);

    /** Συμπληρώνει ένα κατάστημα που έχει μπει χωρίς στοιχεία, χωρίς να πειράζει τα υπόλοιπα. */
    @Query("UPDATE cached_branches SET name = :name, address = :address, latitude = :latitude,"
            + " longitude = :longitude, photo = :photo WHERE branch_id = :branchId AND name = ''")
    void describeBranch(int branchId, String name, String address, double latitude,
                        double longitude, String photo);

    @Query("DELETE FROM cached_busy_times")
    void deleteBusyTimes();

    @Query("DELETE FROM cached_busy_times WHERE ends_at <= :time")
    void deleteBusyTimesBefore(LocalDateTime time);

    @Insert
    void insertBusyTimes(List<BusyTimeEntity> times);
}
