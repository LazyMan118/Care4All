package gr.care4all.app.data.model;

/** Η κατάσταση μιας κράτησης (πεδίο BOOKINGS.status). */
public enum BookingStatus {
    /** Επιβεβαιώθηκε και περιμένουμε την επίσκεψη. */
    CONFIRMED,
    /** Το κατάστημα δήλωσε ότι ο πελάτης έφτασε. */
    ARRIVED,
    /** Το κατάστημα δήλωσε ότι η επίσκεψη έγινε. Μόνο τώρα επιτρέπεται αξιολόγηση. */
    COMPLETED,
    /** Το κατάστημα δήλωσε ότι ο πελάτης δεν ήρθε. */
    NO_SHOW,
    CANCELLED;

    /** Αν κρατά ακόμη τις ώρες των επαγγελματιών. */
    public boolean holdsTime() {
        return this != NO_SHOW && this != CANCELLED;
    }
}
