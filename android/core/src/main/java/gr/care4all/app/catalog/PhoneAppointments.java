package gr.care4all.app.catalog;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import gr.care4all.app.data.model.Branch;
import gr.care4all.app.data.model.BranchService;
import gr.care4all.app.data.model.Employee;
import gr.care4all.app.data.model.TimeRange;
import gr.care4all.app.search.BusyTime;

/**
 * Ραντεβού που υποτίθεται ότι έκλεισαν από το τηλέφωνο. Χωρίς αυτά κάθε νέο κατάστημα θα ήταν
 * εντελώς άδειο και η αναζήτηση θα έδινε παντού την ώρα που ανοίγει.
 *
 * Είναι τυχαία αλλά πάντα τα ίδια: η γεννήτρια ξεκινά κάθε φορά από τον επαγγελματία και την
 * ημερομηνία, άρα δεύτερη εκκίνηση της εφαρμογής δεν αλλάζει το πρόγραμμα.
 */
final class PhoneAppointments {

    private PhoneAppointments() {
    }

    /** @param percent πόσο γεμάτη είναι η ημέρα. Με 100 δεν χωρά άλλο ραντεβού. */
    static List<BusyTime> create(Branch branch, int percent, LocalDate date) {
        List<BusyTime> appointments = new ArrayList<>();
        for (Employee employee : branch.getEmployees()) {
            Random random = new Random(seedFor(employee.getId(), date));
            for (TimeRange range : employee.getSchedule().on(date)) {
                fill(appointments, branch, employee, percent, random,
                        date.atTime(range.getStart()), date.atTime(range.getEnd()));
            }
        }
        return appointments;
    }

    /** Βάζει στη σειρά υπηρεσίες του επαγγελματία και κρατά μόνο όσες χρειάζονται. */
    private static void fill(List<BusyTime> appointments, Branch branch, Employee employee,
                             int percent, Random random, LocalDateTime start, LocalDateTime end) {
        LocalDateTime time = start;
        while (true) {
            List<Integer> durations = new ArrayList<>();
            for (BranchService service : branch.getServices()) {
                if (employee.canPerform(service.getServiceId())
                        && !time.plusMinutes(service.getDurationMinutes()).isAfter(end)) {
                    durations.add(service.getDurationMinutes());
                }
            }
            if (durations.isEmpty()) {
                return;
            }
            LocalDateTime finish =
                    time.plusMinutes(durations.get(random.nextInt(durations.size())));
            if (random.nextInt(100) < percent) {
                appointments.add(new BusyTime(employee.getId(), time, finish));
            }
            time = finish;
        }
    }

    /**
     * Η Random δίνει παρόμοιους πρώτους αριθμούς όταν ξεκινά από γειτονικές τιμές. Ο μεγάλος
     * πολλαπλασιαστής απομακρύνει τη μία ημέρα από την επόμενη.
     */
    private static long seedFor(int employeeId, LocalDate date) {
        return (employeeId * 100_000L + date.toEpochDay()) * 6_364_136_223_846_793_005L;
    }
}
