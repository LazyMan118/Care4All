package gr.care4all.app.testing;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;

import gr.care4all.app.data.model.Branch;
import gr.care4all.app.data.model.BranchRating;
import gr.care4all.app.data.model.BranchService;
import gr.care4all.app.data.model.Employee;
import gr.care4all.app.data.model.GeoPoint;
import gr.care4all.app.data.model.PaymentPolicy;
import gr.care4all.app.data.model.ServiceCategory;
import gr.care4all.app.data.model.ServiceIds;
import gr.care4all.app.data.model.TimeRange;
import gr.care4all.app.data.model.WorkingHours;
import gr.care4all.app.search.Availability;
import gr.care4all.app.search.BusyTime;
import gr.care4all.app.search.SearchCriteria;
import gr.care4all.app.search.SearchOrigin;
import gr.care4all.app.search.SortOption;

/** Μικρά καταστήματα και κριτήρια που χρησιμοποιούν πολλά tests. */
public final class TestBranches {

    public static final int HAIRCUT = ServiceIds.MENS_HAIRCUT;
    public static final int BEARD = ServiceIds.BEARD_CARE;
    public static final LocalDate TUESDAY = LocalDate.of(2026, 12, 29);
    /** Κυριακή πρωί, πριν από την Τρίτη των δοκιμών. */
    public static final LocalDateTime SUNDAY_MORNING = LocalDateTime.of(2026, 12, 27, 10, 0);

    private TestBranches() {
    }

    /** Κούρεμα και γένια, Τρίτη 17:00–19:00, έως 25 €, 3 km από την Πλατεία Γεωργίου. */
    public static SearchCriteria patrasSearch() {
        return new SearchCriteria(new LinkedHashSet<>(Arrays.asList(HAIRCUT, BEARD)), TUESDAY,
                LocalTime.of(17, 0), LocalTime.of(19, 0), 2500, 3000,
                SearchOrigin.DEFAULT, SortOption.LOWEST_PRICE);
    }

    /** Καμία κράτηση και τρέχουσα ώρα την Κυριακή, άρα η Τρίτη είναι ολόκληρη στο μέλλον. */
    public static Availability noBookings() {
        return new Availability(SUNDAY_MORNING, Collections.emptyList());
    }

    public static Availability bookedBy(BusyTime... busyTimes) {
        return new Availability(SUNDAY_MORNING, Arrays.asList(busyTimes));
    }

    public static BusyTime busy(int employeeId, LocalDate date, String start, String end) {
        return new BusyTime(employeeId,
                date.atTime(LocalTime.parse(start)), date.atTime(LocalTime.parse(end)));
    }

    /** Κούρεμα 20 λεπτά και γένια 10 λεπτά, σύνολο 15 €. */
    public static List<BranchService> bothServices() {
        return services(service(HAIRCUT, 1000, 20), service(BEARD, 500, 10));
    }

    public static List<BranchService> services(BranchService... services) {
        return Arrays.asList(services);
    }

    public static BranchService service(int id, int priceCents, int minutes) {
        return new BranchService(id, priceCents, minutes);
    }

    /** Κατάστημα που δεν κλείνει ποτέ, ώστε να μετρά μόνο το πρόγραμμα των επαγγελματιών. */
    public static Branch branch(int id, int businessId, List<BranchService> services,
                                Employee... employees) {
        WorkingHours always = WorkingHours.empty();
        for (DayOfWeek day : DayOfWeek.values()) {
            always = always.withDay(day, range("00:00", "23:59"));
        }
        return branch(id, businessId, always, services, employees);
    }

    public static Branch branch(int id, int businessId, WorkingHours openingHours,
                                List<BranchService> services, Employee... employees) {
        GeoPoint nearby = new GeoPoint(38.2470, 21.7360);
        return new Branch(id, businessId, ServiceCategory.BARBER, "Κατάστημα " + id,
                "Κέντρο", "Κέντρο, Πάτρα", nearby, Collections.singletonList("scissors"),
                BranchRating.none(), PaymentPolicy.percent(10), openingHours, services,
                Arrays.asList(employees));
    }

    /** Επαγγελματίας που δουλεύει μόνο τις Τρίτες, στα διαστήματα που δίνονται. */
    public static Employee employee(int id, List<TimeRange> tuesday, Integer... serviceIds) {
        return new Employee(id, "Επαγγελματίας " + id, new HashSet<>(Arrays.asList(serviceIds)),
                WorkingHours.empty().withDay(DayOfWeek.TUESDAY, tuesday.toArray(new TimeRange[0])));
    }

    public static List<TimeRange> freeFrom(String start, String end) {
        return Collections.singletonList(range(start, end));
    }

    public static TimeRange range(String start, String end) {
        return new TimeRange(LocalTime.parse(start), LocalTime.parse(end));
    }
}
