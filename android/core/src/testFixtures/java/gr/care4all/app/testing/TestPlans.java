package gr.care4all.app.testing;

import static gr.care4all.app.testing.TestBranches.BEARD;
import static gr.care4all.app.testing.TestBranches.HAIRCUT;
import static gr.care4all.app.testing.TestBranches.TUESDAY;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Arrays;

import gr.care4all.app.search.PlannedService;
import gr.care4all.app.search.VisitPlan;

/**
 * Έτοιμα προγράμματα στα πραγματικά καταστήματα της επίδειξης, όπως θα τα έφτιαχνε η αναζήτηση.
 * Δεν ελέγχουν αν γίνονται: αυτό είναι δουλειά του κώδικα που δοκιμάζουμε.
 */
public final class TestPlans {

    public static final int STOA = 1;
    public static final int SKALA = 2;
    public static final int RIO = 8;
    /** Ο μοναδικός επαγγελματίας της Στοάς. Την Τρίτη δουλεύει 09:30–12:00 και 18:00–20:00. */
    public static final int ANDREAS = 1;
    public static final int NIKOS = 2;
    public static final int PETROS = 13;
    private static final int THANOS = 9;

    private TestPlans() {
    }

    /** Κούρεμα και γένια στη Στοά, 40 λεπτά και 21 €, την Τρίτη των δοκιμών. */
    public static VisitPlan stoaAt(String start) {
        return stoaAt(TUESDAY, start);
    }

    public static VisitPlan stoaAt(LocalDate date, String start) {
        return plan(STOA, date, start, ANDREAS, 25, 1400, 15, 700);
    }

    /** Κούρεμα και γένια στη Σκάλα, 35 λεπτά και 23 €, με έναν από τους δύο επαγγελματίες της. */
    public static VisitPlan skalaAt(String start, int employeeId) {
        return plan(SKALA, TUESDAY, start, employeeId, 20, 1500, 15, 800);
    }

    /** Κούρεμα και γένια στο Ρίο, 40 λεπτά και 18 €. */
    public static VisitPlan rioAt(String start) {
        return plan(RIO, TUESDAY, start, THANOS, 25, 1200, 15, 600);
    }

    private static VisitPlan plan(int branchId, LocalDate date, String start, int employeeId,
                                  int haircutMinutes, int haircutCents,
                                  int beardMinutes, int beardCents) {
        LocalTime haircut = LocalTime.parse(start);
        LocalTime beard = haircut.plusMinutes(haircutMinutes);
        return new VisitPlan(branchId, date, Arrays.asList(
                new PlannedService(HAIRCUT, employeeId, "όνομα από το αίτημα",
                        haircut, beard, haircutCents),
                new PlannedService(BEARD, employeeId, "όνομα από το αίτημα",
                        beard, beard.plusMinutes(beardMinutes), beardCents)));
    }
}
