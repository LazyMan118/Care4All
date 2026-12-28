package gr.care4all.app.data.local;

import androidx.annotation.NonNull;
import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

import gr.care4all.app.data.model.Service;

/**
 * Αντίγραφο μιας υπηρεσίας (πίνακας SERVICES). Το γεμίζει μόνο η έκδοση online, για να υπάρχουν οι
 * ονομασίες και χωρίς σύνδεση.
 */
@Entity(tableName = "cached_services")
public class ServiceEntity {

    @PrimaryKey
    @ColumnInfo(name = "service_id")
    public int serviceId;

    @NonNull
    @ColumnInfo(name = "details_json")
    public Service details;

    public ServiceEntity(@NonNull Service details) {
        this.serviceId = details.getId();
        this.details = details;
    }
}
