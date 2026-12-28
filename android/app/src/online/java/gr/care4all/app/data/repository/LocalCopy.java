package gr.care4all.app.data.repository;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import gr.care4all.app.booking.BookingRecord;
import gr.care4all.app.data.local.AppDatabase;
import gr.care4all.app.data.local.BookingEntity;
import gr.care4all.app.data.local.BookingItemEntity;
import gr.care4all.app.data.local.BranchEntity;
import gr.care4all.app.data.local.BusyTimeEntity;
import gr.care4all.app.data.local.FavoriteEntity;
import gr.care4all.app.data.local.ReviewEntity;
import gr.care4all.app.data.local.ReviewImageEntity;
import gr.care4all.app.data.local.ReviewPhotoStore;
import gr.care4all.app.data.local.ServiceEntity;
import gr.care4all.app.data.local.UserEntity;
import gr.care4all.app.data.model.Branch;
import gr.care4all.app.data.model.Service;
import gr.care4all.app.data.model.User;
import gr.care4all.app.search.BusyTime;

/**
 * Το αντίγραφο της κεντρικής βάσης μέσα στο κινητό. Στην έκδοση online μόνο από εδώ γράφονται στη
 * Room όσα έρχονται από τον server.
 *
 * Κάθε μέθοδος είναι μία συναλλαγή, άρα οι οθόνες δεν βλέπουν ποτέ μισή ενημέρωση. Καλούνται όλες
 * από νήματα παρασκηνίου.
 */
final class LocalCopy {

    private final AppDatabase database;
    private final ReviewPhotoStore photoStore;
    private final SessionRepository session;
    private final Clock clock;

    LocalCopy(Device device) {
        this.database = device.database;
        this.photoStore = device.photoStore;
        this.session = device.session;
        this.clock = device.clock;
    }

    // ----- Δημόσια στοιχεία. Κάθε φορά έρχονται ολόκληρα και αντικαθιστούν τα προηγούμενα. -----

    void saveServices(List<Service> services) {
        List<ServiceEntity> entities = new ArrayList<>();
        for (Service service : services) {
            entities.add(new ServiceEntity(service));
        }
        database.runInTransaction(() -> {
            database.catalogDao().deleteServices();
            database.catalogDao().insertServices(entities);
        });
    }

    /** Όσα καταστήματα δεν υπάρχουν στη λίστα παύουν να εμφανίζονται, αλλά δεν διαγράφονται. */
    void saveBranches(List<Branch> branches) {
        List<BranchEntity> entities = new ArrayList<>();
        for (Branch branch : branches) {
            BranchEntity entity = BranchEntity.from(branch, LocalDateTime.now(clock));
            entity.details = branch;
            entities.add(entity);
        }
        database.runInTransaction(() -> {
            database.catalogDao().hideBranches();
            database.bookingDao().saveBranches(entities);
        });
    }

    void saveBusyTimes(List<BusyTime> times) {
        List<BusyTimeEntity> entities = new ArrayList<>();
        for (BusyTime time : times) {
            entities.add(BusyTimeEntity.from(time));
        }
        database.runInTransaction(() -> {
            database.catalogDao().deleteBusyTimes();
            database.catalogDao().insertBusyTimes(entities);
        });
    }

    // ----- Στοιχεία του συνδεδεμένου χρήστη -----

    /** Το προφίλ μιας σύνδεσης που μόλις ξεκινά. */
    void saveUser(User user) {
        database.userDao().save(UserEntity.from(user, LocalDateTime.now(clock)));
    }

    void updateUser(int userId, User user) {
        writeFor(userId, () -> saveUser(user));
    }

    void saveFavorites(int userId, List<FavoriteEntity> favorites) {
        List<BranchEntity> branches = new ArrayList<>();
        for (FavoriteEntity favorite : favorites) {
            branches.add(createEmptyBranch(favorite.branchId));
        }
        writeFor(userId, () -> {
            database.catalogDao().addMissingBranches(branches);
            database.favoriteDao().deleteAll();
            for (FavoriteEntity favorite : favorites) {
                database.favoriteDao().insert(favorite);
            }
        });
    }

    /** @param branches όνομα και θέση κάθε καταστήματος, αν δεν υπάρχει ήδη στο κινητό */
    void saveBookings(int userId, List<BookingRecord> bookings, List<BranchEntity> branches) {
        writeFor(userId, () -> {
            database.catalogDao().addMissingBranches(branches);
            for (BranchEntity branch : branches) {
                database.catalogDao().describeBranch(branch.branchId, branch.name, branch.address,
                        branch.latitude, branch.longitude, branch.photo);
            }
            for (BookingRecord booking : bookings) {
                save(booking);
            }
        });
    }

    /** Η απάντηση του server σε μια ενέργεια του ίδιου του χρήστη. */
    void saveBooking(int userId, BookingRecord booking) {
        saveBookings(userId, Collections.singletonList(booking),
                Collections.singletonList(createEmptyBranch(booking.branchId)));
    }

    /** Οι φωτογραφίες της αξιολόγησης δεν στέλνονται. Μένουν στο κινητό που τις διάλεξε. */
    void keepReviewPhotos(int userId, int bookingId, List<String> photoNames) {
        writeFor(userId, () -> {
            List<ReviewImageEntity> images = new ArrayList<>();
            for (String fileName : photoStore.keepDrafts(photoNames)) {
                ReviewImageEntity image = new ReviewImageEntity();
                image.reviewId = bookingId;
                image.fileName = fileName;
                images.add(image);
            }
            database.reviewDao().insertImages(images);
        });
    }

    /** Μετά την αποσύνδεση μένουν μόνο ο δημόσιος κατάλογος και οι αναζητήσεις του επισκέπτη. */
    void deletePersonalData() {
        database.runInTransaction(() -> {
            database.reviewDao().deleteAll();
            database.bookingDao().deleteAll();
            database.favoriteDao().deleteAll();
            database.recentSearchDao().deleteAllOfUsers();
            database.userDao().deleteAll();
        });
        photoStore.deleteAll();
    }

    // ----- Βοηθητικές μέθοδοι -----

    /**
     * Αν ο χρήστης αποσυνδέθηκε ενώ τα στοιχεία του ήταν στον δρόμο, δεν γράφονται. Ο έλεγχος
     * γίνεται μέσα στη συναλλαγή, άρα ή προηγείται ολόκληρος της διαγραφής ή δεν γράφει τίποτα.
     */
    private void writeFor(int userId, Runnable write) {
        database.runInTransaction(() -> {
            if (session.getCurrentUserId() == userId) {
                write.run();
            }
        });
    }

    /**
     * Η ίδια αλλαγή φτάνει από δύο δρόμους: ως απάντηση στο αίτημα και από τον συγχρονισμό. Αν το
     * παλιότερο αντίγραφο αργήσει, δεν επιτρέπεται να σβήσει το νεότερο.
     */
    private void save(BookingRecord booking) {
        Integer savedVersion = database.bookingDao().findVersion(booking.id);
        if (savedVersion != null && savedVersion > booking.version) {
            return;
        }
        BookingEntity entity = BookingEntity.from(booking, LocalDateTime.now(clock));
        // Στον πίνακα είναι μοναδικό, αλλά δύο πελάτες μπορεί να έστειλαν το ίδιο. Εδώ δεν μας
        // χρειάζεται: τις επαναλήψεις ενός αιτήματος τις αναγνωρίζει ο server.
        entity.requestId = String.valueOf(booking.id);
        database.bookingDao().saveBooking(entity);
        database.bookingDao().deleteItems(booking.id);
        database.bookingDao().insertItems(BookingItemEntity.listFrom(booking));
        if (booking.review != null) {
            database.reviewDao().saveReview(ReviewEntity.from(booking.id, booking.review));
        }
    }

    /**
     * Τα αγαπημένα μπορεί να φτάσουν πριν από τον κατάλογο. Μια κενή γραμμή κρατά τη θέση του
     * καταστήματος, ώστε να ισχύει το ξένο κλειδί, και συμπληρώνεται μόλις έρθει ο κατάλογος.
     */
    private static BranchEntity createEmptyBranch(int branchId) {
        BranchEntity branch = new BranchEntity();
        branch.branchId = branchId;
        return branch;
    }
}
