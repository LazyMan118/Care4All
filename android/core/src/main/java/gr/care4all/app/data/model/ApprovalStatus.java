package gr.care4all.app.data.model;

/** Η απόφαση του διαχειριστή για μια επιχείρηση (πεδίο BUSINESSES.approval_status). */
public enum ApprovalStatus {
    PENDING,
    /** Μόνο τώρα τα καταστήματά της φαίνονται στους πελάτες και δέχονται κρατήσεις. */
    APPROVED,
    REJECTED
}
