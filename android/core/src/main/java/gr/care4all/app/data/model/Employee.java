package gr.care4all.app.data.model;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Collection;
import java.util.Set;

/**
 * Επαγγελματίας ενός καταστήματος: τι ξέρει να κάνει και ποιες ώρες δουλεύει.
 *
 * Εδώ δεν υπάρχουν κρατήσεις. Το αν είναι πραγματικά ελεύθερος μια συγκεκριμένη ημερομηνία
 * το απαντά το {@link gr.care4all.app.search.Availability}.
 */
public class Employee {

    private final int id;
    private final String name;
    private final Set<Integer> serviceIds;
    private final WorkingHours schedule;

    /** @param schedule οι εξαιρέσεις του είναι άδειες (πίνακας TIME_OFF) ή έκτακτες βάρδιες */
    public Employee(int id, String name, Set<Integer> serviceIds, WorkingHours schedule) {
        this.id = id;
        this.name = name;
        this.serviceIds = serviceIds;
        this.schedule = schedule;
    }

    public int getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public Set<Integer> getServiceIds() {
        return serviceIds;
    }

    public WorkingHours getSchedule() {
        return schedule;
    }

    public boolean canPerform(int serviceId) {
        return serviceIds.contains(serviceId);
    }

    public boolean canPerformAll(Collection<Integer> requestedServiceIds) {
        return serviceIds.containsAll(requestedServiceIds);
    }

    /** Αν δουλεύει σε ολόκληρο το διάστημα, σύμφωνα με το πρόγραμμά του. */
    public boolean worksDuring(LocalDate date, LocalTime start, LocalTime end) {
        return schedule.contains(date, start, end);
    }
}
