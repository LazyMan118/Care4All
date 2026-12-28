package gr.care4all.app.data.model;

/**
 * Πόσα ζητά το κατάστημα με την κράτηση. Είναι ένας κανόνας για όλες τις υπηρεσίες του
 * (πεδία deposit_pct, deposit_fixed ή full του πίνακα BRANCHES).
 */
public class PaymentPolicy {

    public enum Type {
        /** Ποσοστό του συνόλου. */
        PERCENT,
        /** Σταθερό ποσό. */
        FIXED,
        /** Όλο το ποσό με την κράτηση. */
        FULL
    }

    private final Type type;
    /** Ποσοστό για το PERCENT, λεπτά του ευρώ για το FIXED. Στο FULL δεν χρησιμοποιείται. */
    private final int value;

    public PaymentPolicy(Type type, int value) {
        this.type = type;
        this.value = value;
    }

    public static PaymentPolicy percent(int percent) {
        return new PaymentPolicy(Type.PERCENT, percent);
    }

    public static PaymentPolicy fixed(int cents) {
        return new PaymentPolicy(Type.FIXED, cents);
    }

    public static PaymentPolicy full() {
        return new PaymentPolicy(Type.FULL, 0);
    }

    public Type getType() {
        return type;
    }

    public int getValue() {
        return value;
    }
}
