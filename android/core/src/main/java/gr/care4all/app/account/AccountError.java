package gr.care4all.app.account;

/** Γιατί δεν έγινε μια ενέργεια του λογαριασμού. */
public enum AccountError {
    /** Λάθος email ή κωδικός. Δεν λέμε ποιο, για να μη μαθαίνει κανείς ποιος έχει λογαριασμό. */
    WRONG_CREDENTIALS,
    EMAIL_IN_USE,
    /** Ο κωδικός είναι σωστός, αλλά η εγγραφή κόπηκε πριν αποκτήσει προφίλ. */
    INCOMPLETE_SIGN_UP,
    /** Κάποιο πεδίο δεν πέρασε τον έλεγχο του server. */
    INVALID_DATA,
    ACCOUNT_DISABLED,
    TOO_MANY_ATTEMPTS,
    NO_CONNECTION,
    /** Η σύνδεση έληξε, π.χ. επειδή ο κωδικός άλλαξε από άλλη συσκευή. */
    SESSION_EXPIRED,
    UNKNOWN
}
