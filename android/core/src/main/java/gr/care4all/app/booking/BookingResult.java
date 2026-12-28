package gr.care4all.app.booking;

/** Η απάντηση σε αίτημα κράτησης, αλλαγής ή ακύρωσης: η κράτηση όπως έγινε ή ο λόγος αποτυχίας. */
public final class BookingResult {

    private final BookingRecord booking;
    private final BookingError error;

    private BookingResult(BookingRecord booking, BookingError error) {
        this.booking = booking;
        this.error = error;
    }

    public static BookingResult success(BookingRecord booking) {
        return new BookingResult(booking, null);
    }

    public static BookingResult failure(BookingError error) {
        return new BookingResult(null, error);
    }

    public boolean isSuccess() {
        return error == null;
    }

    /** Η κράτηση μετά την ενέργεια ή null αν απέτυχε. */
    public BookingRecord getBooking() {
        return booking;
    }

    /** Ο λόγος αποτυχίας ή null αν το αίτημα πέτυχε. */
    public BookingError getError() {
        return error;
    }
}
