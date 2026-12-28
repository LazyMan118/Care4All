package gr.care4all.app.testing;

import java.util.ArrayList;
import java.util.List;

import gr.care4all.app.booking.BookingRecord;
import gr.care4all.app.booking.BookingStore;
import gr.care4all.app.catalog.SampleData;
import gr.care4all.app.data.model.Branch;
import gr.care4all.app.data.model.Service;
import gr.care4all.app.search.BusyTime;
import gr.care4all.app.search.VisitPlan;

/** Κρατήσεις στη μνήμη, για tests που ενδιαφέρονται μόνο για τους κανόνες. */
public final class MemoryBookingStore implements BookingStore {

    private final List<BookingRecord> bookings = new ArrayList<>();

    public int count() {
        return bookings.size();
    }

    public BookingRecord find(int bookingId) {
        return bookings.get(bookingId - 1);
    }

    @Override
    public BookingRecord findByRequest(String requestId) {
        for (BookingRecord booking : bookings) {
            if (booking.requestId.equals(requestId)) {
                return booking;
            }
        }
        return null;
    }

    @Override
    public Branch findBranch(int branchId) {
        for (Branch branch : SampleData.createBranches()) {
            if (branch.getId() == branchId) {
                return branch;
            }
        }
        return null;
    }

    @Override
    public String findServiceName(int serviceId) {
        for (Service service : SampleData.createServices()) {
            if (service.getId() == serviceId) {
                return service.getName();
            }
        }
        throw new IllegalArgumentException("Άγνωστη υπηρεσία " + serviceId);
    }

    @Override
    public List<BusyTime> findBusyTimes(VisitPlan plan) {
        List<BusyTime> times = new ArrayList<>();
        for (BookingRecord booking : bookings) {
            times.addAll(booking.getBusyTimes());
        }
        return times;
    }

    @Override
    public void insert(BookingRecord booking) {
        bookings.add(booking);
        booking.id = bookings.size();
    }

    /** Η λίστα έχει το ίδιο αντικείμενο, άρα η αλλαγή έχει ήδη γίνει. */
    @Override
    public void update(BookingRecord booking, List<BusyTime> oldTimes) {
    }
}
