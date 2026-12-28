package gr.care4all.app.data.repository;

import androidx.lifecycle.LiveData;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.Executor;
import java.util.function.Consumer;

import gr.care4all.app.booking.Actor;
import gr.care4all.app.booking.BookingDesk;
import gr.care4all.app.booking.BookingError;
import gr.care4all.app.booking.BookingRecord;
import gr.care4all.app.booking.BookingRequest;
import gr.care4all.app.booking.BookingResult;
import gr.care4all.app.data.local.AppDatabase;
import gr.care4all.app.data.local.BookingDao;
import gr.care4all.app.data.model.BookingStatus;
import gr.care4all.app.search.BusyTime;
import gr.care4all.app.search.VisitPlan;

/**
 * Οι κρατήσεις της επίδειξης. Στη θέση του server βρίσκεται η ίδια η Room.
 *
 * Ο έλεγχος και η εγγραφή γίνονται στην ίδια συναλλαγή (transaction) της τοπικής βάσης. Αυτό
 * αποκλείει δύο κρατήσεις για την ίδια ώρα από το ίδιο κινητό. Τον ανταγωνισμό δύο κινητών τον
 * λύνει μόνο η έκδοση online, γιατί χρειάζεται κοινός server.
 */
public class LocalBookingRepository extends BookingRepository {

    /** Μία ενέργεια πάνω στους κοινούς κανόνες των κρατήσεων. */
    private interface Action {
        BookingResult run(BookingDesk desk);
    }

    private final AppDatabase database;
    private final BookingDao dao;
    private final LocalBranchRepository catalog;
    private final Clock clock;
    private final Executor diskExecutor;
    private final Executor mainExecutor;

    /**
     * @param diskExecutor το ίδιο νήμα με τον κατάλογο, άρα ο κατάλογος έχει ήδη ανοίξει
     * @param mainExecutor το κύριο νήμα, όπου επιστρέφουν τα αποτελέσματα
     */
    public LocalBookingRepository(AppDatabase database, LocalBranchRepository catalog,
                                  Clock clock, Executor diskExecutor, Executor mainExecutor) {
        super(database.bookingDao());
        this.database = database;
        this.dao = database.bookingDao();
        this.catalog = catalog;
        this.clock = clock;
        this.diskExecutor = diskExecutor;
        this.mainExecutor = mainExecutor;
    }

    /** Όλες οι κρατήσεις βρίσκονται στο κινητό, άρα οι δεσμευμένες ώρες προκύπτουν από αυτές. */
    @Override
    public LiveData<List<BusyTime>> getBusyTimes() {
        return dao.observeBusyTimes(LocalDateTime.now(clock));
    }

    @Override
    public void check(VisitPlan plan, Consumer<BookingError> onResult) {
        diskExecutor.execute(() -> {
            BookingError error = createDesk().check(plan);
            mainExecutor.execute(() -> onResult.accept(error));
        });
    }

    @Override
    public void confirm(BookingRequest request, Consumer<BookingResult> onResult) {
        run(desk -> desk.confirm(request), onResult);
    }

    @Override
    public void changeTime(int bookingId, VisitPlan newPlan, Actor actor,
                           Consumer<BookingResult> onResult) {
        run(desk -> desk.changeTime(find(bookingId), newPlan, actor), onResult);
    }

    @Override
    public void cancel(int bookingId, Actor actor, Consumer<BookingResult> onResult) {
        run(desk -> desk.cancel(find(bookingId), actor), onResult);
    }

    @Override
    public void changeStatus(int bookingId, BookingStatus newStatus,
                             Consumer<BookingResult> onResult) {
        run(desk -> desk.changeStatus(find(bookingId), newStatus), onResult);
    }

    /**
     * Εκτελεί τον έλεγχο και την εγγραφή ως μία πράξη: ή γίνονται όλα ή τίποτα, και καμία άλλη
     * εγγραφή δεν μπορεί να παρεμβληθεί ανάμεσά τους.
     */
    private void run(Action action, Consumer<BookingResult> onResult) {
        diskExecutor.execute(() -> {
            BookingResult result = database.runInTransaction(() -> action.run(createDesk()));
            mainExecutor.execute(() -> onResult.accept(result));
        });
    }

    private BookingDesk createDesk() {
        LocalDateTime now = LocalDateTime.now(clock);
        return new BookingDesk(new RoomBookingStore(dao, catalog.getCurrent(), now), now);
    }

    private BookingRecord find(int bookingId) {
        return dao.findBooking(bookingId).toRecord();
    }
}
