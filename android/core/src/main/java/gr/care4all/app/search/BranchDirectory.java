package gr.care4all.app.search;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

import gr.care4all.app.data.model.Branch;
import gr.care4all.app.data.model.ServiceCategory;

/**
 * Ο κατάλογος με όλα τα δημοσιευμένα καταστήματα, για όποιον θέλει πρώτα να τα δει.
 *
 * Σε αντίθεση με το {@link SearchEngine} δεν γνωρίζει υπηρεσίες, κόστος, ακτίνα ή ώρες. Κανένα
 * κατάστημα δεν λείπει επειδή είναι μακριά ή γεμάτο: τη λίστα μικραίνει μόνο η κατηγορία.
 */
public final class BranchDirectory {

    private BranchDirectory() {
    }

    /**
     * @param category η κατηγορία που διάλεξε ο χρήστης ή null για όλες
     * @param origin   το σημείο από το οποίο μετρά η απόσταση
     */
    public static List<Branch> list(List<Branch> branches, ServiceCategory category,
                                    BranchSort sort, SearchOrigin origin) {
        List<Branch> listed = new ArrayList<>();
        for (Branch branch : branches) {
            if (category == null || branch.getCategory() == category) {
                listed.add(branch);
            }
        }
        listed.sort(comparatorFor(sort, origin));
        return listed;
    }

    /** Όσες κατηγορίες έχουν τουλάχιστον ένα κατάστημα, με τη σειρά που έχουν παντού. */
    public static List<ServiceCategory> categoriesOf(List<Branch> branches) {
        Set<ServiceCategory> used = EnumSet.noneOf(ServiceCategory.class);
        for (Branch branch : branches) {
            used.add(branch.getCategory());
        }
        return new ArrayList<>(used);
    }

    /** Σε ισοβαθμία αποφασίζει ένα δεύτερο κριτήριο, ώστε η σειρά να είναι πάντα η ίδια. */
    private static Comparator<Branch> comparatorFor(BranchSort sort, SearchOrigin origin) {
        // Χωρίς τόνους, αλλιώς το «Άνθος» θα έμπαινε πριν από κάθε «Α».
        Comparator<Branch> byName = Comparator.comparing(
                branch -> TextSearch.simplify(branch.getName()));
        switch (sort) {
            case BEST_RATING:
                // Το μείον βάζει πρώτο το μεγαλύτερο.
                return Comparator.<Branch>comparingLong(branch -> -shownRating(branch))
                        .thenComparingInt(branch -> -branch.getRating().getCount())
                        .thenComparing(byName);
            case NAME:
                return byName;
            case SHORTEST_DISTANCE:
            default:
                return Comparator.<Branch>comparingInt(
                        branch -> origin.distanceInMetersTo(branch.getLocation()))
                        .thenComparing(byName);
        }
    }

    /**
     * Η βαθμολογία με ένα δεκαδικό, όπως γράφεται στην κάρτα. Αν στην οθόνη φαίνονται δύο «4,8»,
     * προηγείται όποιο έχει περισσότερες αξιολογήσεις.
     */
    private static long shownRating(Branch branch) {
        return Math.round(branch.getRating().getAverage() * 10);
    }
}
