package gr.care4all.app.data.local;

import androidx.annotation.NonNull;
import androidx.room.ColumnInfo;
import androidx.room.Entity;

import java.time.LocalDateTime;

import gr.care4all.app.search.BusyTime;

/**
 * Μια ώρα που έχει δεσμευτεί σε έναν επαγγελματία από οποιονδήποτε πελάτη. Στην έκδοση online οι
 * κρατήσεις των άλλων δεν φτάνουν ποτέ στο κινητό. Φτάνουν μόνο αυτά τα διαστήματα.
 */
@Entity(tableName = "cached_busy_times", primaryKeys = {"employee_id", "starts_at", "ends_at"})
public class BusyTimeEntity {

    @ColumnInfo(name = "employee_id")
    public int employeeId;

    @NonNull
    @ColumnInfo(name = "starts_at")
    public LocalDateTime startsAt = LocalDateTime.MIN;

    @NonNull
    @ColumnInfo(name = "ends_at")
    public LocalDateTime endsAt = LocalDateTime.MIN;

    public static BusyTimeEntity from(BusyTime time) {
        BusyTimeEntity entity = new BusyTimeEntity();
        entity.employeeId = time.getEmployeeId();
        entity.startsAt = time.getStart();
        entity.endsAt = time.getEnd();
        return entity;
    }
}
