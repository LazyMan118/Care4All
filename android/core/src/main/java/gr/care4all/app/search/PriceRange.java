package gr.care4all.app.search;

import java.util.List;
import java.util.Set;

import gr.care4all.app.data.model.Branch;
import gr.care4all.app.data.model.BranchService;

/** Πόσο κοστίζουν μαζί οι ζητούμενες υπηρεσίες, στο φθηνότερο και στο ακριβότερο κατάστημα. */
public class PriceRange {

    private final int lowestCents;
    private final int highestCents;

    private PriceRange(int lowestCents, int highestCents) {
        this.lowestCents = lowestCents;
        this.highestCents = highestCents;
    }

    /** Επιστρέφει null αν κανένα κατάστημα δεν προσφέρει όλες τις υπηρεσίες. */
    public static PriceRange find(List<Branch> branches, Set<Integer> serviceIds) {
        PriceRange range = null;
        for (Branch branch : branches) {
            List<BranchService> services = branch.findAllServices(serviceIds);
            if (services != null && !services.isEmpty()) {
                int total = BranchService.sumPrices(services);
                range = range == null ? new PriceRange(total, total)
                        : new PriceRange(Math.min(range.lowestCents, total),
                                Math.max(range.highestCents, total));
            }
        }
        return range;
    }

    public int getLowestCents() {
        return lowestCents;
    }

    public int getHighestCents() {
        return highestCents;
    }
}
