package gr.care4all.app.ui.business;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;
import java.util.List;

import gr.care4all.app.data.local.Booking;
import gr.care4all.app.data.model.Branch;

/** Όσα δείχνει η B02 κάθε στιγμή. */
class BusinessCalendarState {

    /** Τα καταστήματα του υπευθύνου, με τη σειρά που φαίνονται στη λίστα επιλογής. */
    final List<Branch> branches;
    final int branchId;
    final LocalDate date;
    final List<Booking> bookings;

    BusinessCalendarState(List<Branch> branches, int branchId, LocalDate date,
                          List<Booking> bookings) {
        this.branches = branches;
        this.branchId = branchId;
        this.date = date;
        this.bookings = bookings;
    }

    /** Η εβδομάδα που φαίνεται αρχίζει πάντα από Δευτέρα. */
    LocalDate getMonday() {
        return date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
    }

    int getBranchPosition() {
        for (int position = 0; position < branches.size(); position++) {
            if (branches.get(position).getId() == branchId) {
                return position;
            }
        }
        return 0;
    }
}
