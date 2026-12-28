package gr.care4all.app.search;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import gr.care4all.app.data.model.Branch;
import gr.care4all.app.data.model.BranchService;
import gr.care4all.app.data.model.Employee;

/**
 * Βρίσκει πώς χωρά μια επίσκεψη στο πρόγραμμα ενός καταστήματος.
 *
 * Οι υπηρεσίες γίνονται η μία αμέσως μετά την άλλη, στο ίδιο κατάστημα. Κάθε μία μπορεί να έχει
 * άλλον επαγγελματία, εκτός αν ο πελάτης ζήτησε συγκεκριμένο για όλες.
 */
public class VisitPlanner {

    /** Οι υποψήφιες ώρες έναρξης απέχουν 5 λεπτά: 17:00, 17:05, 17:10... */
    private static final int START_STEP_MINUTES = 5;

    /**
     * Το νωρίτερο πρόγραμμα μέσα στο διάστημα του πελάτη ή null αν δεν χωρά σε καμία ώρα. Σταματά
     * στο πρώτο που θα βρει, γιατί η αναζήτηση το ζητά για κάθε κατάστημα της πόλης.
     */
    public VisitPlan findFirstPlan(Branch branch, SearchCriteria criteria,
                                   Availability availability) {
        List<VisitPlan> plans = findPlans(branch, criteria, null, availability, 1);
        return plans.isEmpty() ? null : plans.get(0);
    }

    /**
     * Ένα πρόγραμμα για κάθε εφικτή ώρα έναρξης, από τη νωρίτερη προς την αργότερη.
     *
     * @param employeeId ο επαγγελματίας που ζήτησε ο πελάτης ή null αν δεν έχει προτίμηση
     */
    public List<VisitPlan> findPlans(Branch branch, SearchCriteria criteria, Integer employeeId,
                                     Availability availability) {
        return findPlans(branch, criteria, employeeId, availability, Integer.MAX_VALUE);
    }

    /** @param limit μετά από πόσα προγράμματα να σταματήσει */
    private List<VisitPlan> findPlans(Branch branch, SearchCriteria criteria, Integer employeeId,
                                      Availability availability, int limit) {
        List<VisitPlan> plans = new ArrayList<>();
        List<BranchService> services = branch.findAllServices(criteria.getServiceIds());
        if (services == null || services.isEmpty()) {
            return plans;
        }

        int duration = 0;
        for (BranchService service : services) {
            duration += service.getDurationMinutes();
        }

        // Υπολογίζουμε σε λεπτά από τα μεσάνυχτα, π.χ. 17:30 = 17 * 60 + 30 = 1050.
        int firstStart = roundUpToStep(minutesOfDay(criteria.getStartTime()));
        int lastStart = minutesOfDay(criteria.getEndTime()) - duration;
        for (int start = firstStart; start <= lastStart && plans.size() < limit;
                start += START_STEP_MINUTES) {
            List<PlannedService> schedule = new ArrayList<>();
            LocalTime startTime = LocalTime.of(start / 60, start % 60);
            if (arrange(branch, services, criteria.getDate(), startTime,
                    employeeId, availability, schedule)) {
                plans.add(new VisitPlan(branch.getId(), criteria.getDate(), schedule));
            }
        }
        return plans;
    }

    /**
     * Ο επανέλεγχος πριν από την αποθήκευση: ισχύουν ακόμη οι ώρες, οι επαγγελματίες, οι τιμές
     * και οι διάρκειες που είδε ο πελάτης; Στην έκδοση online το πρόγραμμα φτάνει στον server από
     * το κινητό, άρα ελέγχεται και ότι κάθε υπηρεσία υπάρχει μία φορά, αμέσως μετά την προηγούμενη.
     */
    public boolean isStillPossible(VisitPlan plan, Branch branch, Availability availability) {
        Set<Integer> checkedServices = new HashSet<>();
        LocalTime nextStart = plan.getStart();
        for (PlannedService planned : plan.getServices()) {
            BranchService service = branch.findService(planned.getServiceId());
            Employee employee = branch.findEmployee(planned.getEmployeeId());
            if (service == null || employee == null
                    || !checkedServices.add(planned.getServiceId())
                    || !planned.getStart().equals(nextStart)
                    || service.getPriceCents() != planned.getPriceCents()
                    || !planned.getStart().plusMinutes(service.getDurationMinutes())
                            .equals(planned.getEnd())
                    || !canServe(branch, employee, planned.getServiceId(), plan.getDate(),
                            planned.getStart(), planned.getEnd(), availability)) {
                return false;
            }
            nextStart = planned.getEnd();
        }
        return true;
    }

    /**
     * Τοποθετεί τις υπηρεσίες που απομένουν, ξεκινώντας από αυτή την ώρα.
     *
     * Αναδρομή: διαλέγουμε μια υπηρεσία που μπορεί να γίνει τώρα και ζητάμε το ίδιο για τις
     * υπόλοιπες, από την ώρα που τελειώνει. Αν αυτές δεν χωρούν, αφαιρούμε την επιλογή από το
     * schedule και δοκιμάζουμε να ξεκινήσουμε με άλλη υπηρεσία.
     */
    private boolean arrange(Branch branch, List<BranchService> remaining, LocalDate date,
                            LocalTime time, Integer employeeId, Availability availability,
                            List<PlannedService> schedule) {
        if (remaining.isEmpty()) {
            return true;
        }
        for (BranchService next : remaining) {
            LocalTime end = time.plusMinutes(next.getDurationMinutes());
            Employee employee = findFreeEmployee(branch, next.getServiceId(), date, time, end,
                    employeeId, availability);
            if (employee == null) {
                continue;
            }
            schedule.add(new PlannedService(next.getServiceId(), employee.getId(),
                    employee.getName(), time, end, next.getPriceCents()));
            List<BranchService> rest = new ArrayList<>(remaining);
            rest.remove(next);
            if (arrange(branch, rest, date, end, employeeId, availability, schedule)) {
                return true;
            }
            schedule.remove(schedule.size() - 1);
        }
        return false;
    }

    /** Ο πρώτος κατάλληλος και ελεύθερος επαγγελματίας ή null. */
    private Employee findFreeEmployee(Branch branch, int serviceId, LocalDate date,
                                      LocalTime start, LocalTime end, Integer employeeId,
                                      Availability availability) {
        for (Employee employee : branch.getEmployees()) {
            boolean accepted = employeeId == null || employee.getId() == employeeId;
            if (accepted
                    && canServe(branch, employee, serviceId, date, start, end, availability)) {
                return employee;
            }
        }
        return null;
    }

    private boolean canServe(Branch branch, Employee employee, int serviceId, LocalDate date,
                             LocalTime start, LocalTime end, Availability availability) {
        return employee.canPerform(serviceId)
                && availability.isFree(branch, employee, date, start, end);
    }

    private int minutesOfDay(LocalTime time) {
        return time.getHour() * 60 + time.getMinute();
    }

    private int roundUpToStep(int minutes) {
        int remainder = minutes % START_STEP_MINUTES;
        return remainder == 0 ? minutes : minutes + START_STEP_MINUTES - remainder;
    }
}
