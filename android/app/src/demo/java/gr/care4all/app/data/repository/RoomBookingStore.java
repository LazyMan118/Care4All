package gr.care4all.app.data.repository;

import java.time.LocalDateTime;
import java.util.List;

import gr.care4all.app.booking.BookingRecord;
import gr.care4all.app.booking.BookingStore;
import gr.care4all.app.catalog.CatalogData;
import gr.care4all.app.data.local.Booking;
import gr.care4all.app.data.local.BookingDao;
import gr.care4all.app.data.local.BookingEntity;
import gr.care4all.app.data.local.BookingItemEntity;
import gr.care4all.app.data.model.Branch;
import gr.care4all.app.data.model.Service;
import gr.care4all.app.search.BusyTime;
import gr.care4all.app.search.VisitPlan;

/** Δίνει στους κοινούς κανόνες των κρατήσεων όσα χρειάζονται από τη Room. */
final class RoomBookingStore implements BookingStore {

    private final BookingDao dao;
    private final CatalogData catalog;
    private final LocalDateTime now;

    RoomBookingStore(BookingDao dao, CatalogData catalog, LocalDateTime now) {
        this.dao = dao;
        this.catalog = catalog;
        this.now = now;
    }

    @Override
    public BookingRecord findByRequest(String requestId) {
        Booking saved = dao.findByRequestId(requestId);
        return saved == null ? null : saved.toRecord();
    }

    @Override
    public Branch findBranch(int branchId) {
        for (Branch branch : catalog.getPublishedBranches()) {
            if (branch.getId() == branchId) {
                return branch;
            }
        }
        return null;
    }

    @Override
    public String findServiceName(int serviceId) {
        for (Service service : catalog.getServices()) {
            if (service.getId() == serviceId) {
                return service.getName();
            }
        }
        throw new IllegalArgumentException("Άγνωστη υπηρεσία " + serviceId);
    }

    @Override
    public List<BusyTime> findBusyTimes(VisitPlan plan) {
        return dao.findBusyTimes(now);
    }

    @Override
    public void insert(BookingRecord booking) {
        booking.id = (int) dao.insertBooking(BookingEntity.from(booking, now));
        dao.insertItems(BookingItemEntity.listFrom(booking));
    }

    /** Οι παλιές ώρες ελευθερώνονται μόνες τους, γιατί διαβάζονται πάντα από τις γραμμές. */
    @Override
    public void update(BookingRecord booking, List<BusyTime> oldTimes) {
        dao.updateBooking(BookingEntity.from(booking, now));
        dao.deleteItems(booking.id);
        dao.insertItems(BookingItemEntity.listFrom(booking));
    }
}
