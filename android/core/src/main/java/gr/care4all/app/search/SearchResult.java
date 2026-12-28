package gr.care4all.app.search;

import java.time.LocalTime;

import gr.care4all.app.data.model.Branch;

/** Ένα κατάστημα που ταιριάζει, με την απόσταση και το νωρίτερο πρόγραμμα για την επίσκεψη. */
public class SearchResult {

    private final Branch branch;
    private final int distanceMeters;
    private final VisitPlan plan;

    public SearchResult(Branch branch, int distanceMeters, VisitPlan plan) {
        this.branch = branch;
        this.distanceMeters = distanceMeters;
        this.plan = plan;
    }

    public Branch getBranch() {
        return branch;
    }

    public int getDistanceMeters() {
        return distanceMeters;
    }

    public int getTotalPriceCents() {
        return plan.getTotalPriceCents();
    }

    public int getTotalDurationMinutes() {
        return plan.getDurationMinutes();
    }

    public LocalTime getStartTime() {
        return plan.getStart();
    }

    public LocalTime getEndTime() {
        return plan.getEnd();
    }
}
