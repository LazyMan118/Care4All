package gr.care4all.app.data.local;

import androidx.annotation.NonNull;
import androidx.room.Embedded;
import androidx.room.Relation;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import gr.care4all.app.booking.BookingLine;
import gr.care4all.app.booking.BookingRecord;
import gr.care4all.app.data.model.BookingStatus;

/**
 * Μία ολόκληρη κράτηση, όπως τη χρειάζονται οι οθόνες.
 *
 * Δεν είναι πίνακας. Η Room τη συνθέτει από την ίδια την κράτηση, τις υπηρεσίες της, το κατάστημα
 * και την αξιολόγηση. Οι μέθοδοι υπολογίζουν όσα δεν αποθηκεύονται, π.χ. κωδικό και υπόλοιπο.
 */
public class Booking {

    @NonNull
    @Embedded
    public BookingEntity record = new BookingEntity();

    @Relation(parentColumn = "booking_id", entityColumn = "booking_id")
    public List<BookingItemEntity> items = new ArrayList<>();

    @Relation(parentColumn = "branch_id", entityColumn = "branch_id")
    public BranchEntity branch;

    /** Η αξιολόγηση του πελάτη ή null αν δεν έχει γραφτεί. */
    @Relation(entity = ReviewEntity.class,
            parentColumn = "booking_id", entityColumn = "booking_id")
    public Review review;

    public int getId() {
        return record.bookingId;
    }

    /** Ο κωδικός που βλέπει ο πελάτης. Είναι μοναδικός, γιατί προκύπτει από το πρωτεύον κλειδί. */
    public String getCode() {
        return "CA-" + record.bookingId;
    }

    public BookingStatus getStatus() {
        return record.status;
    }

    /** Οι υπηρεσίες με τη σειρά που θα γίνουν. Η Room δεν εγγυάται σειρά στις σχέσεις. */
    public List<BookingItemEntity> getItemsInOrder() {
        List<BookingItemEntity> sorted = new ArrayList<>(items);
        sorted.sort(Comparator.comparingInt(item -> item.lineNo));
        return sorted;
    }

    public Set<Integer> getServiceIds() {
        Set<Integer> ids = new LinkedHashSet<>();
        for (BookingItemEntity item : getItemsInOrder()) {
            ids.add(item.serviceId);
        }
        return ids;
    }

    /** «Μάνος Δ., Ανδρέας Λ.» ή ένα όνομα, αν όλες τις υπηρεσίες τις κάνει ο ίδιος. */
    public String getEmployeeNames() {
        Set<String> names = new LinkedHashSet<>();
        for (BookingItemEntity item : getItemsInOrder()) {
            names.add(item.employeeName);
        }
        return String.join(", ", names);
    }

    public LocalDateTime getStart() {
        return getItemsInOrder().get(0).startsAt;
    }

    public LocalDateTime getEnd() {
        return getItemsInOrder().get(items.size() - 1).endsAt;
    }

    public int getDurationMinutes() {
        return (int) Duration.between(getStart(), getEnd()).toMinutes();
    }

    /** Όσα απομένουν να πληρωθούν στο κατάστημα. */
    public int getRemainingCents() {
        return record.finalTotalCents - record.paidCents;
    }

    /** Η ίδια κράτηση χωρίς τίποτα από τη Room, για τους κοινούς κανόνες του module core. */
    public BookingRecord toRecord() {
        BookingRecord booking = new BookingRecord();
        booking.id = record.bookingId;
        booking.version = record.version;
        booking.requestId = record.requestId;
        booking.customerId = record.userId;
        booking.customerName = record.customerName;
        booking.branchId = record.branchId;
        booking.status = record.status;
        booking.totalCents = record.finalTotalCents;
        booking.paidCents = record.paidCents;
        booking.refundedCents = record.refundedCents;
        booking.lateFeeCents = record.lateFeeCents;
        booking.terms = record.cancellationTerms;
        booking.createdAt = record.createdAt;
        booking.changedAt = record.changedAt;
        booking.cancelledAt = record.cancelledAt;
        booking.cancelledBy = record.cancelledBy;
        for (BookingItemEntity item : getItemsInOrder()) {
            booking.lines.add(new BookingLine(item.serviceId, item.serviceName,
                    item.employeeId, item.employeeName,
                    item.startsAt, item.endsAt, item.agreedPriceCents));
        }
        return booking;
    }
}
