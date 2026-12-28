package gr.care4all.app.data.local;

import androidx.annotation.NonNull;
import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

import java.time.LocalDateTime;

import gr.care4all.app.data.model.Branch;
import gr.care4all.app.data.model.GeoPoint;

/** Αντίγραφο ενός καταστήματος (CACHED_BRANCHES, διάγραμμα 15). */
@Entity(tableName = "cached_branches")
public class BranchEntity {

    @PrimaryKey
    @ColumnInfo(name = "branch_id")
    public int branchId;

    @NonNull
    public String name = "";

    @NonNull
    public String address = "";

    public double latitude;

    public double longitude;

    /** Το όνομα της πρώτης φωτογραφίας του ή κενό. */
    @NonNull
    @ColumnInfo(defaultValue = "")
    public String photo = "";

    @ColumnInfo(name = "synced_at")
    public LocalDateTime syncedAt;

    /**
     * Ολόκληρο το κατάστημα, με τις υπηρεσίες, τους επαγγελματίες και τα ωράρια, όπως το έστειλε ο
     * server. Είναι null αν δεν δημοσιεύεται πια, οπότε η γραμμή μένει μόνο για τις παλιές
     * κρατήσεις, και στην έκδοση demo, που έχει τον κατάλογο μέσα στην εφαρμογή.
     */
    @ColumnInfo(name = "details_json")
    public Branch details;

    public static BranchEntity from(Branch branch, LocalDateTime now) {
        BranchEntity entity = new BranchEntity();
        entity.branchId = branch.getId();
        entity.name = branch.getName();
        entity.address = branch.getAddress();
        entity.latitude = branch.getLocation().getLatitude();
        entity.longitude = branch.getLocation().getLongitude();
        entity.photo = branch.getCoverPhoto();
        entity.syncedAt = now;
        return entity;
    }

    public GeoPoint getLocation() {
        return new GeoPoint(latitude, longitude);
    }
}
