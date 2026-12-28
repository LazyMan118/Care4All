package gr.care4all.app.data.local;

import androidx.annotation.NonNull;
import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Index;
import androidx.room.PrimaryKey;

import java.time.LocalDateTime;

import gr.care4all.app.booking.Actor;
import gr.care4all.app.booking.BookingRecord;
import gr.care4all.app.data.model.BookingStatus;

/**
 * Μία γραμμή του πίνακα κρατήσεων (CACHED_BOOKINGS, διάγραμμα 15).
 *
 * Τα πρώτα επτά πεδία είναι του διαγράμματος. Τα υπόλοιπα υπάρχουν στον κεντρικό πίνακα BOOKINGS:
 * οι οθόνες δείχνουν από αυτά τους όρους και τα ποσά, και η έκδοση demo κάνει μόνη της τους
 * ελέγχους.
 */
@Entity(tableName = "cached_bookings",
        foreignKeys = @ForeignKey(entity = BranchEntity.class,
                parentColumns = "branch_id", childColumns = "branch_id"),
        indices = {
                @Index("user_id"),
                @Index("branch_id"),
                // Μοναδικό: δύο κρατήσεις δεν μπορούν να προέρχονται από το ίδιο αίτημα.
                @Index(value = "request_id", unique = true)
        })
public class BookingEntity {

    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "booking_id")
    public int bookingId;

    @ColumnInfo(name = "user_id")
    public int userId;

    @ColumnInfo(name = "branch_id")
    public int branchId;

    @NonNull
    public BookingStatus status = BookingStatus.CONFIRMED;

    @ColumnInfo(name = "final_total_cents")
    public int finalTotalCents;

    @ColumnInfo(name = "paid_cents")
    public int paidCents;

    @ColumnInfo(name = "synced_at")
    public LocalDateTime syncedAt;

    // ----- Πρόσθετα πεδία -----

    /**
     * Το όνομα του πελάτη όπως ήταν στην κράτηση. Το δείχνει η οθόνη του καταστήματος, που δεν έχει
     * πρόσβαση στο προφίλ του.
     */
    @NonNull
    @ColumnInfo(name = "customer_name", defaultValue = "")
    public String customerName = "";

    @NonNull
    @ColumnInfo(name = "request_id")
    public String requestId = "";

    /** Η παρακράτηση που συμφωνήθηκε. Δεν αλλάζει αν αλλάξει αργότερα ο τιμοκατάλογος. */
    @ColumnInfo(name = "late_fee_cents")
    public int lateFeeCents;

    @ColumnInfo(name = "refunded_cents")
    public int refundedCents;

    @NonNull
    @ColumnInfo(name = "cancellation_terms")
    public String cancellationTerms = "";

    @ColumnInfo(name = "created_at")
    public LocalDateTime createdAt;

    /** Πότε άλλαξε ώρα ο πελάτης ή null. Αλλαγή από το κατάστημα δεν γράφεται εδώ. */
    @ColumnInfo(name = "changed_at")
    public LocalDateTime changedAt;

    @ColumnInfo(name = "cancelled_at")
    public LocalDateTime cancelledAt;

    @ColumnInfo(name = "cancelled_by")
    public Actor cancelledBy;

    /** Ο αύξων αριθμός της τελευταίας αλλαγής. Τον δίνει ο server της έκδοσης online. */
    @ColumnInfo(name = "version", defaultValue = "0")
    public int version;

    /** Έτοιμη επίσκεψη επίδειξης, όχι κράτηση του χρήστη. Σημειώνεται στην οθόνη. */
    @ColumnInfo(name = "is_demo")
    public boolean demo;

    /** @param now πότε γράφτηκε αυτό το αντίγραφο */
    public static BookingEntity from(BookingRecord booking, LocalDateTime now) {
        BookingEntity entity = new BookingEntity();
        entity.bookingId = booking.id;
        entity.version = booking.version;
        entity.requestId = booking.requestId;
        entity.userId = booking.customerId;
        entity.customerName = booking.customerName;
        entity.branchId = booking.branchId;
        entity.status = booking.status;
        entity.finalTotalCents = booking.totalCents;
        entity.paidCents = booking.paidCents;
        entity.refundedCents = booking.refundedCents;
        entity.lateFeeCents = booking.lateFeeCents;
        entity.cancellationTerms = booking.terms;
        entity.createdAt = booking.createdAt;
        entity.changedAt = booking.changedAt;
        entity.cancelledAt = booking.cancelledAt;
        entity.cancelledBy = booking.cancelledBy;
        entity.syncedAt = now;
        return entity;
    }
}
