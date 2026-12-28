package gr.care4all.app.booking;

import java.time.LocalDateTime;

/** Μία υπηρεσία μιας κράτησης (πίνακας BOOKING_ITEMS): ποιος, πότε και με ποια τιμή. */
public final class BookingLine {

    public final int serviceId;
    /** Τα ονόματα μένουν όπως ήταν στην κράτηση, ακόμη κι αν αλλάξει αργότερα ο κατάλογος. */
    public final String serviceName;
    public final int employeeId;
    public final String employeeName;
    public final LocalDateTime startsAt;
    public final LocalDateTime endsAt;
    public final int agreedPriceCents;

    public BookingLine(int serviceId, String serviceName, int employeeId, String employeeName,
                       LocalDateTime startsAt, LocalDateTime endsAt, int agreedPriceCents) {
        this.serviceId = serviceId;
        this.serviceName = serviceName;
        this.employeeId = employeeId;
        this.employeeName = employeeName;
        this.startsAt = startsAt;
        this.endsAt = endsAt;
        this.agreedPriceCents = agreedPriceCents;
    }
}
