package gr.care4all.app.data.remote;

/** Ο server απάντησε, αλλά αρνήθηκε το αίτημα. Αν δεν απαντήσει καθόλου, έχουμε IOException. */
public class ServerException extends Exception {

    private final int status;

    /** @param code η σταθερή λέξη που εξηγεί τον λόγο, π.χ. «INVALID_DATA» */
    ServerException(int status, String code) {
        super(code);
        this.status = status;
    }

    public int getStatus() {
        return status;
    }

    /** Π.χ. «409 SLOT_NOT_AVAILABLE». Είναι σταθερές λέξεις, άρα μπορεί να γραφτεί στο Logcat. */
    String describe() {
        return status + " " + getMessage();
    }
}
