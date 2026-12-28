package gr.care4all.app.data.repository;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MediatorLiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.Transformations;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.Executor;

import gr.care4all.app.booking.BookingRecord;
import gr.care4all.app.catalog.CatalogChoice;
import gr.care4all.app.catalog.CatalogData;
import gr.care4all.app.data.local.AppDatabase;
import gr.care4all.app.data.local.BookingDao;
import gr.care4all.app.data.local.BookingEntity;
import gr.care4all.app.data.local.BookingItemEntity;
import gr.care4all.app.data.local.BranchEntity;
import gr.care4all.app.data.local.BusyTimeEntity;
import gr.care4all.app.data.local.ReviewEntity;
import gr.care4all.app.data.local.SavedReview;
import gr.care4all.app.data.model.Branch;
import gr.care4all.app.data.model.BranchRating;
import gr.care4all.app.data.model.Service;
import gr.care4all.app.review.ReviewRules;
import gr.care4all.app.search.BusyTime;

/**
 * Ο κατάλογος της επίδειξης. Υπάρχει έτοιμος μέσα στην εφαρμογή και μένει στη μνήμη.
 *
 * Στη Room γράφονται μόνο όσα χρειάζονται οι κρατήσεις: τα στοιχεία των καταστημάτων, οι παλιές
 * επισκέψεις φανταστικών πελατών και τα ραντεβού που έκλεισαν από το τηλέφωνο. Αυτά μπορούν να
 * γραφτούν ξανά όσες φορές χρειαστεί. Οι κρατήσεις των χρηστών δεν αλλάζουν ποτέ από εδώ.
 */
public class LocalBranchRepository implements BranchRepository {

    private final AppDatabase database;
    private final BookingDao bookingDao;
    private final Clock clock;
    private final Executor diskExecutor;
    private final Executor mainExecutor;
    private final MutableLiveData<CatalogData> catalog = new MutableLiveData<>();
    private final MediatorLiveData<List<Branch>> branches = new MediatorLiveData<>();
    /** Ο ίδιος κατάλογος για το νήμα της βάσης, που δεν επιτρέπεται να διαβάζει LiveData. */
    private volatile CatalogData current;

    public LocalBranchRepository(AppDatabase database, Clock clock,
                                 Executor diskExecutor, Executor mainExecutor) {
        this.database = database;
        this.bookingDao = database.bookingDao();
        this.clock = clock;
        this.diskExecutor = diskExecutor;
        this.mainExecutor = mainExecutor;

        LiveData<List<SavedReview>> userReviews =
                database.reviewDao().observeReviews(DemoVisit.BOOKING_ID);
        branches.addSource(catalog, value -> updateBranches(userReviews.getValue()));
        branches.addSource(userReviews, this::updateBranches);
    }

    /** Ανοίγει τον κατάλογο στη θέση όποιου ήταν ανοιχτός. Καλείται και σε κάθε εκκίνηση. */
    public void open(CatalogChoice choice) {
        diskExecutor.execute(() -> {
            CatalogData loaded = CatalogData.load(choice);
            // Οι οθόνες τον δείχνουν αμέσως. Μια κράτηση θα περιμένει στο ίδιο νήμα την εγγραφή.
            mainExecutor.execute(() -> catalog.setValue(loaded));
            current = loaded;
            database.runInTransaction(() -> save(loaded));
        });
    }

    /** Ο ανοιχτός κατάλογος, για όσα εκτελούνται στο νήμα της βάσης μετά την open. */
    CatalogData getCurrent() {
        return current;
    }

    @Override
    public LiveData<List<Service>> getServices() {
        return Transformations.map(catalog, CatalogData::getServices);
    }

    @Override
    public LiveData<List<Branch>> getBranches() {
        return branches;
    }

    @Override
    public LiveData<Branch> getBranch(int branchId) {
        return Transformations.map(branches, list -> {
            for (Branch branch : list) {
                if (branch.getId() == branchId) {
                    return branch;
                }
            }
            return null;
        });
    }

    /** @param userReviews null μέχρι να απαντήσει η Room */
    private void updateBranches(List<SavedReview> userReviews) {
        if (catalog.getValue() == null) {
            return;
        }
        List<Branch> rated = new ArrayList<>();
        for (Branch branch : catalog.getValue().getPublishedBranches()) {
            rated.add(userReviews == null ? branch
                    : branch.withRating(addReviews(branch, userReviews)));
        }
        branches.setValue(rated);
    }

    /** Η βαθμολογία του καταλόγου μαζί με όσα έγραψαν οι χρήστες αυτού του κινητού. */
    private static BranchRating addReviews(Branch branch, List<SavedReview> userReviews) {
        BranchRating rating = branch.getRating();
        for (SavedReview review : userReviews) {
            if (review.branchId == branch.getId()) {
                rating = rating.with(
                        ReviewRules.publish(review.customerName, review.toRecord()));
            }
        }
        return rating;
    }

    // ----- Εγγραφή στη Room, όλη σε μία συναλλαγή -----

    private void save(CatalogData loaded) {
        LocalDateTime now = LocalDateTime.now(clock);
        List<BranchEntity> entities = new ArrayList<>();
        for (Branch branch : loaded.getBranches()) {
            entities.add(BranchEntity.from(branch, now));
        }
        bookingDao.saveBranches(entities);
        saveVisits(loaded.getVisits(), now);
        savePhoneAppointments(loaded, now);

        if (bookingDao.findBooking(DemoVisit.BOOKING_ID) == null) {
            bookingDao.insertBooking(DemoVisit.createBooking(now));
            bookingDao.insertItems(DemoVisit.createItems(now));
        }
        bookingDao.fillMissingCustomerNames();
    }

    /** Αντικαθιστά όλες μαζί τις επισκέψεις του καταλόγου. Έχουν μικρότερα id από του χρήστη. */
    private void saveVisits(List<BookingRecord> visits, LocalDateTime now) {
        List<BookingEntity> bookings = new ArrayList<>();
        List<BookingItemEntity> items = new ArrayList<>();
        List<ReviewEntity> reviews = new ArrayList<>();
        for (BookingRecord visit : visits) {
            BookingEntity booking = BookingEntity.from(visit, now);
            booking.demo = true;
            bookings.add(booking);
            items.addAll(BookingItemEntity.listFrom(visit));
            reviews.add(ReviewEntity.from(visit.id, visit.review));
        }
        database.reviewDao().deleteReviewsBefore(DemoVisit.BOOKING_ID);
        bookingDao.deleteBookingsBefore(DemoVisit.BOOKING_ID);
        bookingDao.insertBookings(bookings);
        bookingDao.insertItems(items);
        database.reviewDao().insertReviews(reviews);
    }

    /**
     * Γεμίζει όσες από τις επόμενες ημέρες είναι ακόμη άδειες. Μια ημέρα όπου ο επαγγελματίας έχει
     * ήδη κράτηση ή τηλεφωνικά ραντεβού δεν αλλάζει, αλλιώς θα μπορούσε να μπει ραντεβού πάνω σε
     * κράτηση του χρήστη.
     */
    private void savePhoneAppointments(CatalogData loaded, LocalDateTime now) {
        LocalDateTime startOfToday = now.toLocalDate().atStartOfDay();
        List<BusyTime> appointments = loaded.createPhoneAppointments(now.toLocalDate());
        if (appointments.isEmpty()) {
            // Ο βασικός κατάλογος δεν έχει. Φεύγουν και όσα είχε γράψει ο εμπλουτισμένος.
            database.catalogDao().deleteBusyTimes();
            return;
        }
        database.catalogDao().deleteBusyTimesBefore(startOfToday);
        Set<String> filledDays = new HashSet<>();
        for (BusyTime busy : bookingDao.findBusyTimes(startOfToday)) {
            filledDays.add(employeeDay(busy));
        }
        List<BusyTimeEntity> missing = new ArrayList<>();
        for (BusyTime appointment : appointments) {
            if (!filledDays.contains(employeeDay(appointment))) {
                missing.add(BusyTimeEntity.from(appointment));
            }
        }
        database.catalogDao().insertBusyTimes(missing);
    }

    private static String employeeDay(BusyTime busy) {
        return busy.getEmployeeId() + " " + busy.getStart().toLocalDate();
    }
}
