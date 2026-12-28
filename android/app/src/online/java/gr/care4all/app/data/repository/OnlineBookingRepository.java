package gr.care4all.app.data.repository;

import androidx.lifecycle.LiveData;

import org.json.JSONException;
import org.json.JSONObject;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import java.util.function.Consumer;

import gr.care4all.app.booking.Actor;
import gr.care4all.app.booking.BookingError;
import gr.care4all.app.booking.BookingJson;
import gr.care4all.app.booking.BookingRecord;
import gr.care4all.app.booking.BookingRequest;
import gr.care4all.app.booking.BookingResult;
import gr.care4all.app.data.local.CatalogDao;
import gr.care4all.app.data.model.BookingStatus;
import gr.care4all.app.search.BusyTime;
import gr.care4all.app.search.VisitPlan;

/**
 * Οι κρατήσεις της έκδοσης online. Όλες τις αποφάσεις τις παίρνει ο server: το κινητό στέλνει τι
 * θέλει ο χρήστης και γράφει στη Room την κράτηση όπως του την επέστρεψε. Χωρίς απάντηση δεν
 * υπάρχει κράτηση.
 */
class OnlineBookingRepository extends BookingRepository {

    /** Το σώμα ενός αιτήματος. Στο Android η δημιουργία JSON δηλώνει ότι μπορεί να αποτύχει. */
    private interface Body {
        JSONObject write() throws JSONException;
    }

    private final CatalogDao catalogDao;
    private final SessionRepository session;
    private final Clock clock;
    private final LocalCopy copy;
    private final ServerActions actions;

    OnlineBookingRepository(Device device, LocalCopy copy, ServerActions actions) {
        super(device.database.bookingDao());
        this.catalogDao = device.database.catalogDao();
        this.session = device.session;
        this.clock = device.clock;
        this.copy = copy;
        this.actions = actions;
    }

    /** Από τους άλλους πελάτες φτάνουν μόνο οι ώρες που έκλεισαν, ποτέ οι κρατήσεις τους. */
    @Override
    public LiveData<List<BusyTime>> getBusyTimes() {
        return catalogDao.observeBusyTimes(LocalDateTime.now(clock));
    }

    @Override
    public void check(VisitPlan plan, Consumer<BookingError> onResult) {
        actions.run(server -> server.post("/bookings/check", BookingJson.writeCheck(plan)),
                answer -> onResult.accept(null),
                e -> onResult.accept(ServerActions.reasonOf(e, BookingError.class)));
    }

    @Override
    public void confirm(BookingRequest request, Consumer<BookingResult> onResult) {
        send("/bookings", () -> BookingJson.writeRequest(request), onResult);
    }

    @Override
    public void changeTime(int bookingId, VisitPlan newPlan, Actor actor,
                           Consumer<BookingResult> onResult) {
        send("/bookings/time",
                () -> BookingJson.writeTimeChange(bookingId, newPlan, actor), onResult);
    }

    @Override
    public void cancel(int bookingId, Actor actor, Consumer<BookingResult> onResult) {
        send("/bookings/cancel",
                () -> BookingJson.writeCancellation(bookingId, actor), onResult);
    }

    @Override
    public void changeStatus(int bookingId, BookingStatus newStatus,
                             Consumer<BookingResult> onResult) {
        send("/bookings/status",
                () -> BookingJson.writeStatusChange(bookingId, newStatus), onResult);
    }

    /** Σε όλες τις αλλαγές ο server απαντά με ολόκληρη την κράτηση, όπως είναι πια. */
    private void send(String path, Body body, Consumer<BookingResult> onResult) {
        int userId = session.getCurrentUserId();
        actions.run(server -> {
            BookingRecord booking = BookingJson.read(server.post(path, body.write()));
            copy.saveBooking(userId, booking);
            return booking;
        }, booking -> onResult.accept(BookingResult.success(booking)),
                e -> onResult.accept(BookingResult.failure(
                        ServerActions.reasonOf(e, BookingError.class))));
    }
}
