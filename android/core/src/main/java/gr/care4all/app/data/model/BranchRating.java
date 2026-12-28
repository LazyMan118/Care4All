package gr.care4all.app.data.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Η βαθμολογία ενός καταστήματος: μέσος όρος, πλήθος και οι πιο πρόσφατες αξιολογήσεις.
 *
 * Τα τρία μαζί βρίσκονται έτοιμα στο κατάστημα, ώστε μια λίστα με 40 καταστήματα να μη διαβάζει
 * πρώτα όλες τις αξιολογήσεις τους.
 */
public class BranchRating {

    /** Τόσες κρατά το κατάστημα. Οι παλιότερες μετρούν μόνο στον μέσο όρο. */
    public static final int LATEST_LIMIT = 20;

    private final double average;
    private final int count;
    private final List<BranchReview> latest;

    /** @param latest από την πιο πρόσφατη προς την παλιότερη */
    public BranchRating(double average, int count, List<BranchReview> latest) {
        this.average = average;
        this.count = count;
        this.latest = latest;
    }

    public static BranchRating none() {
        return new BranchRating(0, 0, Collections.emptyList());
    }

    /** Νέο αντίγραφο με μία αξιολόγηση ακόμη, που γράφτηκε μετά από όλες τις άλλες. */
    public BranchRating with(BranchReview review) {
        List<BranchReview> newLatest = new ArrayList<>();
        newLatest.add(review);
        newLatest.addAll(latest);
        double newAverage = (average * count + review.getRating()) / (count + 1);
        return new BranchRating(newAverage, count + 1, new ArrayList<>(
                newLatest.subList(0, Math.min(newLatest.size(), LATEST_LIMIT))));
    }

    /** Ο ακριβής μέσος όρος. Στρογγυλοποιείται μόνο όταν γράφεται στην οθόνη. */
    public double getAverage() {
        return average;
    }

    public int getCount() {
        return count;
    }

    public List<BranchReview> getLatest() {
        return latest;
    }
}
