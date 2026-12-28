package gr.care4all.app.data.local;

import static androidx.room.ForeignKey.CASCADE;

import androidx.annotation.NonNull;
import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Index;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import gr.care4all.app.booking.BookingLine;
import gr.care4all.app.booking.BookingRecord;

/**
 * Μία υπηρεσία μιας κράτησης (CACHED_ITEMS, διάγραμμα 15).
 * Τα service_id και employee_id είναι πρόσθετα: από αυτά υπολογίζεται η διαθεσιμότητα.
 */
@Entity(tableName = "cached_items",
        primaryKeys = {"booking_id", "line_no"},
        foreignKeys = @ForeignKey(entity = BookingEntity.class, parentColumns = "booking_id",
                childColumns = "booking_id", onDelete = CASCADE),
        indices = @Index({"employee_id", "starts_at"}))
public class BookingItemEntity {

    @ColumnInfo(name = "booking_id")
    public int bookingId;

    @ColumnInfo(name = "line_no")
    public int lineNo;

    @NonNull
    @ColumnInfo(name = "service_name")
    public String serviceName = "";

    @NonNull
    @ColumnInfo(name = "employee_name")
    public String employeeName = "";

    @NonNull
    @ColumnInfo(name = "starts_at")
    public LocalDateTime startsAt = LocalDateTime.MIN;

    @NonNull
    @ColumnInfo(name = "ends_at")
    public LocalDateTime endsAt = LocalDateTime.MIN;

    @ColumnInfo(name = "agreed_price_cents")
    public int agreedPriceCents;

    @ColumnInfo(name = "service_id")
    public int serviceId;

    @ColumnInfo(name = "employee_id")
    public int employeeId;

    /** Οι γραμμές της κράτησης, αριθμημένες από το 1 με τη σειρά που θα γίνουν. */
    public static List<BookingItemEntity> listFrom(BookingRecord booking) {
        List<BookingItemEntity> items = new ArrayList<>();
        for (BookingLine line : booking.lines) {
            BookingItemEntity item = new BookingItemEntity();
            item.bookingId = booking.id;
            item.lineNo = items.size() + 1;
            item.serviceId = line.serviceId;
            item.serviceName = line.serviceName;
            item.employeeId = line.employeeId;
            item.employeeName = line.employeeName;
            item.startsAt = line.startsAt;
            item.endsAt = line.endsAt;
            item.agreedPriceCents = line.agreedPriceCents;
            items.add(item);
        }
        return items;
    }
}
