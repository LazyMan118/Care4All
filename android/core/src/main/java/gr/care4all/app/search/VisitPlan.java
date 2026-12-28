package gr.care4all.app.search;

import java.io.Serializable;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Συγκεκριμένο πρόγραμμα μίας επίσκεψης: κατάστημα, ημερομηνία και οι υπηρεσίες με τη σειρά τους.
 * Είναι Serializable για να περνά ολόκληρο από την επιλογή ώρας (C09) στη σύνοψη (C10).
 */
public class VisitPlan implements Serializable {

    private static final long serialVersionUID = 1L;

    private final int branchId;
    private final LocalDate date;
    private final ArrayList<PlannedService> services;

    public VisitPlan(int branchId, LocalDate date, List<PlannedService> services) {
        this.branchId = branchId;
        this.date = date;
        this.services = new ArrayList<>(services);
    }

    public int getBranchId() {
        return branchId;
    }

    public LocalDate getDate() {
        return date;
    }

    public List<PlannedService> getServices() {
        return Collections.unmodifiableList(services);
    }

    public LocalTime getStart() {
        return services.get(0).getStart();
    }

    public LocalTime getEnd() {
        return services.get(services.size() - 1).getEnd();
    }

    public int getDurationMinutes() {
        return (int) Duration.between(getStart(), getEnd()).toMinutes();
    }

    /** Τα διαστήματα που θα δεσμεύσει στους επαγγελματίες, με τη σειρά των υπηρεσιών. */
    public List<BusyTime> getBusyTimes() {
        List<BusyTime> times = new ArrayList<>();
        for (PlannedService service : services) {
            times.add(new BusyTime(service.getEmployeeId(),
                    date.atTime(service.getStart()), date.atTime(service.getEnd())));
        }
        return times;
    }

    public int getTotalPriceCents() {
        int total = 0;
        for (PlannedService service : services) {
            total += service.getPriceCents();
        }
        return total;
    }
}
