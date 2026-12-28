package gr.care4all.server;

/** Σταματά ένα αίτημα και λέει στο κινητό γιατί: ένας κωδικός HTTP και μια σταθερή λέξη. */
final class ApiException extends RuntimeException {

    private final int status;

    ApiException(int status, String code) {
        super(code);
        this.status = status;
    }

    /** Τα στοιχεία δεν περνούν τους ελέγχους. */
    static ApiException invalidData() {
        return new ApiException(400, "INVALID_DATA");
    }

    /** Δεν ξέρουμε ποιος είναι: χρειάζεται νέα σύνδεση. */
    static ApiException notSignedIn() {
        return new ApiException(401, "NOT_SIGNED_IN");
    }

    /** Ξέρουμε ποιος είναι, αλλά δεν του επιτρέπεται. */
    static ApiException forbidden() {
        return new ApiException(403, "FORBIDDEN");
    }

    static ApiException notFound() {
        return new ApiException(404, "NOT_FOUND");
    }

    /** Το αίτημα είναι σωστό, αλλά το εμποδίζει ένας κανόνας, π.χ. η ώρα δεν είναι ελεύθερη. */
    static ApiException refused(String code) {
        return new ApiException(409, code);
    }

    int getStatus() {
        return status;
    }
}
