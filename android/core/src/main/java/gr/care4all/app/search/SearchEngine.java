package gr.care4all.app.search;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import gr.care4all.app.data.model.Branch;
import gr.care4all.app.data.model.BranchService;

/**
 * Ο αλγόριθμος αναζήτησης. Είναι απλή Java, χωρίς τίποτα από το Android, οπότε ελέγχεται με unit tests.
 *
 * Για κάθε κατάστημα γίνονται με τη σειρά τέσσερις έλεγχοι:
 *   1. είναι μέσα στην ακτίνα;
 *   2. προσφέρει το ίδιο κατάστημα όλες τις υπηρεσίες;
 *   3. το συνολικό κόστος είναι μέσα στο όριο;
 *   4. χωρά ολόκληρη η επίσκεψη στο διάστημα του πελάτη; Αυτό το απαντά το {@link VisitPlanner}.
 * Όποιος έλεγχος αποτύχει, απορρίπτει το κατάστημα. Στο τέλος η λίστα ταξινομείται.
 */
public class SearchEngine {

    private final VisitPlanner planner = new VisitPlanner();

    public SearchOutcome search(List<Branch> branches, SearchCriteria criteria,
                                Availability availability) {
        List<SearchResult> results = new ArrayList<>();
        int candidateCount = 0;

        for (Branch branch : branches) {
            int distanceMeters = criteria.getOrigin().distanceInMetersTo(branch.getLocation());
            if (distanceMeters > criteria.getRadiusMeters()) {
                continue;
            }

            List<BranchService> services = branch.findAllServices(criteria.getServiceIds());
            if (services == null || services.isEmpty()) {
                continue;
            }
            candidateCount++;

            if (BranchService.sumPrices(services) > criteria.getMaxCostCents()) {
                continue;
            }

            VisitPlan plan = planner.findFirstPlan(branch, criteria, availability);
            if (plan == null) {
                continue;
            }

            results.add(new SearchResult(branch, distanceMeters, plan));
        }

        results.sort(comparatorFor(criteria.getSortOption()));
        return new SearchOutcome(results, candidateCount);
    }

    /** Σε ισοβαθμία αποφασίζει ένα δεύτερο κριτήριο, ώστε η σειρά να είναι πάντα η ίδια. */
    private Comparator<SearchResult> comparatorFor(SortOption sortOption) {
        Comparator<SearchResult> byPrice = Comparator.comparingInt(SearchResult::getTotalPriceCents);
        Comparator<SearchResult> byTime = Comparator.comparing(SearchResult::getStartTime);
        Comparator<SearchResult> byDistance = Comparator.comparingInt(SearchResult::getDistanceMeters);
        switch (sortOption) {
            case EARLIEST_TIME:
                return byTime.thenComparing(byPrice);
            case SHORTEST_DISTANCE:
                return byDistance.thenComparing(byPrice);
            case LOWEST_PRICE:
            default:
                return byPrice.thenComparing(byTime);
        }
    }
}
