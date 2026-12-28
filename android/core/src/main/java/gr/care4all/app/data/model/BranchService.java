package gr.care4all.app.data.model;

import java.util.List;

/**
 * Τιμή και διάρκεια μίας υπηρεσίας σε ένα συγκεκριμένο κατάστημα (πίνακας BRANCH_SERVICES).
 */
public class BranchService {

    private final int serviceId;
    /** Ακέραια λεπτά του ευρώ: 14,50 € = 1450. Οι δεκαδικοί double δημιουργούν σφάλματα στρογγύλευσης. */
    private final int priceCents;
    private final int durationMinutes;

    public BranchService(int serviceId, int priceCents, int durationMinutes) {
        this.serviceId = serviceId;
        this.priceCents = priceCents;
        this.durationMinutes = durationMinutes;
    }

    public int getServiceId() {
        return serviceId;
    }

    public int getPriceCents() {
        return priceCents;
    }

    public int getDurationMinutes() {
        return durationMinutes;
    }

    /** Πόσο κοστίζουν όλες μαζί, σε λεπτά του ευρώ. */
    public static int sumPrices(List<BranchService> services) {
        int total = 0;
        for (BranchService service : services) {
            total += service.getPriceCents();
        }
        return total;
    }
}
