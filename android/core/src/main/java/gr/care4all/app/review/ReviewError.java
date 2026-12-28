package gr.care4all.app.review;

/** Γιατί δεν δέχεται η εφαρμογή μία αξιολόγηση. Το κείμενο κάθε λόγου βρίσκεται στο strings.xml. */
public enum ReviewError {
    NOT_YOUR_VISIT,
    NOT_COMPLETED,
    ALREADY_REVIEWED,
    NO_RATING,
    COMMENT_TOO_LONG,
    TOO_MANY_PHOTOS,

    // ----- Μόνο στην έκδοση online, όπως και στο BookingError -----

    NO_CONNECTION,
    SESSION_EXPIRED,
    REFUSED
}
