package gr.care4all.app.search;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import gr.care4all.app.data.model.Branch;
import gr.care4all.app.data.model.Employee;

/**
 * Απαντά στο ερώτημα «είναι ελεύθερος ο επαγγελματίας σε αυτό το διάστημα;».
 *
 * Η αναζήτηση, η επιλογή ώρας και η τελική επιβεβαίωση χρησιμοποιούν όλες αυτή την κλάση.
 * Έτσι δεν μπορεί η μία οθόνη να θεωρεί ελεύθερη μια ώρα που η άλλη απορρίπτει.
 */
public class Availability {

    private final LocalDateTime now;
    private final List<BusyTime> busyTimes;
    /**
     * Τα ίδια διαστήματα ανά επαγγελματία. Μία αναζήτηση ρωτά χιλιάδες φορές για κάποιον και με το
     * ευρετήριο ελέγχει μόνο τα δικά του ραντεβού, όχι όλης της πόλης.
     */
    private final Map<Integer, List<BusyTime>> busyByEmployee = new HashMap<>();

    public Availability(LocalDateTime now, List<BusyTime> busyTimes) {
        this.now = now;
        this.busyTimes = busyTimes;
        for (BusyTime busy : busyTimes) {
            busyByEmployee.computeIfAbsent(busy.getEmployeeId(), id -> new ArrayList<>())
                    .add(busy);
        }
    }

    /**
     * Η διαθεσιμότητα σαν να μην υπήρχαν αυτά τα διαστήματα. Χρειάζεται στην αλλαγή ώρας: το
     * ραντεβού 17:30 – 18:05 μπορεί να μετακινηθεί στις 17:45, αν και τα δύο επικαλύπτονται.
     */
    public Availability without(List<BusyTime> ownTimes) {
        List<BusyTime> others = new ArrayList<>(busyTimes);
        others.removeAll(ownTimes);
        return new Availability(now, others);
    }

    public boolean isFree(Branch branch, Employee employee, LocalDate date,
                          LocalTime start, LocalTime end) {
        LocalDateTime from = date.atTime(start);
        LocalDateTime to = date.atTime(end);
        // 1. Η ώρα δεν έχει περάσει.
        if (!from.isAfter(now)) {
            return false;
        }
        // 2. Το κατάστημα είναι ανοιχτό. Σε αργία κλείνει, ό,τι κι αν λέει η βάρδια.
        if (!branch.isOpenDuring(date, start, end)) {
            return false;
        }
        // 3. Ο επαγγελματίας δουλεύει τότε και δεν έχει άδεια.
        if (!employee.worksDuring(date, start, end)) {
            return false;
        }
        // 4. Δεν έχει άλλο ραντεβού εκείνη την ημερομηνία.
        for (BusyTime busy : busyByEmployee.getOrDefault(
                employee.getId(), Collections.emptyList())) {
            if (busy.overlaps(from, to)) {
                return false;
            }
        }
        return true;
    }
}
