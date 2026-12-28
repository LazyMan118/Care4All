package gr.care4all.app.catalog;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import gr.care4all.app.data.model.ApprovalStatus;
import gr.care4all.app.data.model.Branch;
import gr.care4all.app.data.model.BranchRating;
import gr.care4all.app.data.model.BranchService;
import gr.care4all.app.data.model.Business;
import gr.care4all.app.data.model.Employee;
import gr.care4all.app.data.model.GeoPoint;
import gr.care4all.app.data.model.PaymentPolicy;
import gr.care4all.app.data.model.Service;
import gr.care4all.app.data.model.ServiceCategory;
import gr.care4all.app.data.model.ServiceIds;
import gr.care4all.app.data.model.TimeRange;
import gr.care4all.app.data.model.WorkingHours;

/**
 * Ο βασικός κατάλογος: 11 υποθετικά καταστήματα στην Πάτρα, σύμφωνα με το σενάριο της αναφοράς.
 * Μένει σταθερός, γιατί πάνω του στηρίζονται οι δοκιμές.
 *
 * Εδώ υπάρχουν μόνο δεδομένα: τιμές, διάρκειες, θέσεις, ωράρια και όροι πληρωμής. Το ποια
 * καταστήματα ταιριάζουν σε μια αναζήτηση το υπολογίζει αποκλειστικά το
 * {@link gr.care4all.app.search.SearchEngine}.
 *
 * Όπου ο επαγγελματίας έχει λιγότερες ώρες από το ωράριο του καταστήματος, θεωρούμε ότι τον
 * υπόλοιπο χρόνο τον έχουν καλύψει τηλεφωνικά ραντεβού.
 */
public final class SampleData {

    private SampleData() {
    }

    public static List<Service> createServices() {
        List<Service> services = new ArrayList<>();
        services.add(new Service(ServiceIds.MENS_HAIRCUT, "Ανδρικό κούρεμα", "Κούρεμα",
                "Με ψαλίδι ή μηχανή", ServiceCategory.BARBER));
        services.add(new Service(ServiceIds.BEARD_CARE, "Περιποίηση γενειάδας", "Γένια",
                "Σχήμα και καθαρισμός", ServiceCategory.BARBER));
        services.add(new Service(ServiceIds.HAIR_WASH, "Λούσιμο", "Λούσιμο",
                "Με σαμπουάν και μασάζ", ServiceCategory.BARBER, ServiceCategory.HAIR));
        services.add(new Service(ServiceIds.TRADITIONAL_SHAVE, "Παραδοσιακό ξύρισμα", "Ξύρισμα",
                "Με ζεστή πετσέτα", ServiceCategory.BARBER));
        services.add(new Service(ServiceIds.EYEBROWS, "Περιποίηση φρυδιών", "Φρύδια",
                "Καθαρισμός και σχήμα", ServiceCategory.BARBER, ServiceCategory.FACE));
        services.add(new Service(ServiceIds.WOMENS_HAIRCUT,
                "Γυναικείο κούρεμα", "Γυναικείο κούρεμα",
                "Κόψιμο και φορμάρισμα", ServiceCategory.HAIR));
        services.add(new Service(ServiceIds.BLOW_DRY, "Χτένισμα", "Χτένισμα",
                "Ίσιωμα ή κυματισμός", ServiceCategory.HAIR));
        services.add(new Service(ServiceIds.HAIR_COLOR, "Βαφή ρίζας", "Βαφή",
                "Κάλυψη στη φυσική απόχρωση", ServiceCategory.HAIR));
        services.add(new Service(ServiceIds.MANICURE, "Μανικιούρ", "Μανικιούρ",
                "Σχήμα και βερνίκι", ServiceCategory.NAILS));
        services.add(new Service(ServiceIds.PEDICURE, "Πεντικιούρ", "Πεντικιούρ",
                "Περιποίηση και βερνίκι", ServiceCategory.NAILS));
        services.add(new Service(ServiceIds.FACIAL_CLEANSING, "Καθαρισμός προσώπου", "Πρόσωπο",
                "Καθαρισμός και ενυδάτωση", ServiceCategory.FACE));
        return services;
    }

    /** Οι επιχειρήσεις των καταστημάτων. Μόνο ο Φάρος (6) έχει δύο. */
    static List<Business> createBusinesses() {
        String[] names = {"Στοά Barber", "Σκάλα Barber", "Ψηλαλώνια Barber", "Μόλος Grooming",
                "Αγία Σοφία Cuts", "Φάρος", "Ρίο Barber", "Μωβ Hair Studio", "Άνθος Nails",
                "Λωτός Skin Care"};
        List<Business> businesses = new ArrayList<>();
        for (String name : names) {
            businesses.add(new Business(businesses.size() + 1, name, ApprovalStatus.APPROVED));
        }
        return businesses;
    }

    public static List<Branch> createBranches() {
        List<Branch> branches = new ArrayList<>();

        // 1. Κούρεμα και γένια 21 €. Την Τρίτη το απόγευμα είναι ελεύθερο από τις 18:00.
        WorkingHours stoaHours = everyWorkingDay(range("09:30", "13:00"), range("17:00", "20:30"));
        branches.add(new Branch(1, 1, ServiceCategory.BARBER,
                "Στοά Barber", "Κορίνθου", "Κορίνθου, Πάτρα",
                new GeoPoint(38.2478, 21.7392),
                photos("checkered_floor_chair", "razor_and_alum"), rating(4.8, 96),
                PaymentPolicy.fixed(500), stoaHours,
                Arrays.asList(
                        new BranchService(ServiceIds.MENS_HAIRCUT, 1400, 25),
                        new BranchService(ServiceIds.BEARD_CARE, 700, 15),
                        new BranchService(ServiceIds.HAIR_WASH, 300, 10),
                        new BranchService(ServiceIds.TRADITIONAL_SHAVE, 1000, 25)),
                Collections.singletonList(new Employee(1, "Ανδρέας Λ.", serviceIds(
                        ServiceIds.MENS_HAIRCUT, ServiceIds.BEARD_CARE,
                        ServiceIds.HAIR_WASH, ServiceIds.TRADITIONAL_SHAVE),
                        stoaHours
                                .withDay(DayOfWeek.TUESDAY,
                                        range("09:30", "12:00"), range("18:00", "20:00"))
                                .withDay(DayOfWeek.WEDNESDAY,
                                        range("10:30", "11:00"), range("17:00", "20:30"))))));

        // 2. Κούρεμα και γένια 23 €. Ανοίγει ξανά στις 17:30. Δύο επαγγελματίες κάνουν τα ίδια.
        WorkingHours skalaHours =
                everyWorkingDay(range("09:00", "14:00"), range("17:30", "21:00"));
        branches.add(new Branch(2, 2, ServiceCategory.BARBER,
                "Σκάλα Barber", "Άνω Πόλη", "Γ. Ρούφου, Άνω Πόλη, Πάτρα",
                new GeoPoint(38.2411, 21.7414),
                photos("green_barber_chair", "lounge_leather"), rating(4.9, 128),
                PaymentPolicy.percent(10), skalaHours,
                Arrays.asList(
                        new BranchService(ServiceIds.MENS_HAIRCUT, 1500, 20),
                        new BranchService(ServiceIds.BEARD_CARE, 800, 15),
                        new BranchService(ServiceIds.HAIR_WASH, 400, 10),
                        new BranchService(ServiceIds.EYEBROWS, 600, 10)),
                Arrays.asList(
                        new Employee(2, "Νίκος Κ.", serviceIds(
                                ServiceIds.MENS_HAIRCUT, ServiceIds.BEARD_CARE,
                                ServiceIds.HAIR_WASH, ServiceIds.EYEBROWS),
                                skalaHours.withDay(DayOfWeek.WEDNESDAY,
                                        range("11:30", "12:00"), range("17:30", "21:00"))),
                        new Employee(13, "Πέτρος Μ.", serviceIds(
                                ServiceIds.MENS_HAIRCUT, ServiceIds.BEARD_CARE,
                                ServiceIds.HAIR_WASH),
                                skalaHours
                                        .withDay(DayOfWeek.TUESDAY,
                                                range("09:00", "14:00"), range("18:00", "21:00"))
                                        .withDay(DayOfWeek.WEDNESDAY,
                                                range("18:00", "21:00"))))));

        // 3. Φθηνό, αλλά την Τρίτη έχει μόνο μικρά κενά των 30 και 20 λεπτών. Χρειάζονται 40.
        WorkingHours psilaHours = everyWorkingDay(range("10:00", "13:30"), range("17:00", "20:30"));
        branches.add(new Branch(3, 3, ServiceCategory.BARBER,
                "Ψηλαλώνια Barber", "Ψηλά Αλώνια", "Πλατεία Ψηλαλωνίων, Πάτρα",
                new GeoPoint(38.2409, 21.7311),
                photos("barber_two_chairs", "waiting_red_chairs"), rating(4.6, 54),
                PaymentPolicy.percent(10), psilaHours,
                Arrays.asList(
                        new BranchService(ServiceIds.MENS_HAIRCUT, 1300, 25),
                        new BranchService(ServiceIds.BEARD_CARE, 600, 15)),
                Collections.singletonList(new Employee(3, "Γιώργος Τ.", serviceIds(
                        ServiceIds.MENS_HAIRCUT, ServiceIds.BEARD_CARE),
                        everyWorkingDay(range("10:00", "13:30"), range("18:00", "20:30"))
                                .withDay(DayOfWeek.TUESDAY,
                                        range("17:00", "17:30"), range("18:40", "19:00"))
                                .withDay(DayOfWeek.WEDNESDAY, range("18:00", "20:30"))))));

        // 4. Την Τρίτη το απόγευμα είναι πλήρες.
        WorkingHours molosHours = everyWorkingDay(range("10:00", "14:00"), range("17:00", "19:30"));
        branches.add(new Branch(4, 4, ServiceCategory.BARBER,
                "Μόλος Grooming", "Αγίου Ανδρέου", "Αγίου Ανδρέου, Πάτρα",
                new GeoPoint(38.2406, 21.7248),
                photos("safety_razor", "lounge_dark"), rating(4.7, 81),
                PaymentPolicy.percent(20), molosHours,
                Arrays.asList(
                        new BranchService(ServiceIds.MENS_HAIRCUT, 1600, 25),
                        new BranchService(ServiceIds.BEARD_CARE, 800, 15),
                        new BranchService(ServiceIds.TRADITIONAL_SHAVE, 1200, 30)),
                Collections.singletonList(new Employee(4, "Δημήτρης Α.", serviceIds(
                        ServiceIds.MENS_HAIRCUT, ServiceIds.BEARD_CARE,
                        ServiceIds.TRADITIONAL_SHAVE),
                        everyWorkingDay(range("12:00", "14:00"), range("17:00", "19:30"))
                                .withDay(DayOfWeek.TUESDAY, range("10:00", "13:00"))))));

        // 5. Δύο επαγγελματίες με άλλη ειδικότητα. Την Τρίτη τα κενά τους δεν είναι διαδοχικά.
        WorkingHours agiaSofiaHours = everyWorkingDay(range("17:00", "20:30"));
        branches.add(new Branch(5, 5, ServiceCategory.BARBER,
                "Αγία Σοφία Cuts", "Αγία Σοφία", "Αγία Σοφία, Πάτρα",
                new GeoPoint(38.2547, 21.7500),
                photos("scissors", "waiting_blue_chairs"), rating(4.5, 37),
                PaymentPolicy.percent(10), agiaSofiaHours,
                Arrays.asList(
                        new BranchService(ServiceIds.MENS_HAIRCUT, 1200, 25),
                        new BranchService(ServiceIds.BEARD_CARE, 700, 15)),
                Arrays.asList(
                        new Employee(5, "Μάριος Σ.", serviceIds(ServiceIds.MENS_HAIRCUT),
                                everyWorkingDay(range("17:00", "20:00"))
                                        .withDay(DayOfWeek.TUESDAY, range("18:30", "19:00"))),
                        new Employee(6, "Στέλιος Β.", serviceIds(ServiceIds.BEARD_CARE),
                                everyWorkingDay(range("17:30", "20:30"))
                                        .withDay(DayOfWeek.TUESDAY, range("17:00", "18:00"))))));

        // 6 και 7. Ίδια επιχείρηση, δύο σημεία. Το ένα κάνει μόνο κούρεμα και το άλλο μόνο γένια.
        WorkingHours farosHours = everyWorkingDay(range("10:00", "20:00"));
        branches.add(new Branch(6, 6, ServiceCategory.BARBER,
                "Φάρος Κέντρο", "Γερμανού", "Γερμανού, Πάτρα",
                new GeoPoint(38.2364, 21.7374),
                photos("barber_chair_cape"), rating(4.4, 29),
                PaymentPolicy.fixed(300), farosHours,
                Collections.singletonList(new BranchService(ServiceIds.MENS_HAIRCUT, 1100, 25)),
                Collections.singletonList(new Employee(7, "Σπύρος Δ.",
                        serviceIds(ServiceIds.MENS_HAIRCUT), farosHours))));
        branches.add(new Branch(7, 6, ServiceCategory.BARBER,
                "Φάρος Αγυιά", "Αγυιά", "Αγυιά, Πάτρα",
                new GeoPoint(38.2517, 21.7569),
                photos("razor_blade"), rating(4.3, 18),
                PaymentPolicy.fixed(300), farosHours,
                Collections.singletonList(new BranchService(ServiceIds.BEARD_CARE, 600, 15)),
                Collections.singletonList(new Employee(8, "Κώστας Ρ.",
                        serviceIds(ServiceIds.BEARD_CARE), farosHours))));

        // 8. Διαθέσιμο και φθηνό, αλλά πάνω από 7 km μακριά.
        WorkingHours rioHours = everyWorkingDay(range("10:00", "20:00"));
        branches.add(new Branch(8, 7, ServiceCategory.BARBER,
                "Ρίο Barber", "Ρίο", "Ρίο, Πάτρα",
                new GeoPoint(38.2931, 21.7924),
                photos("barber_chair_vintage", "lounge_blue_sofa"), rating(4.7, 63),
                PaymentPolicy.percent(15), rioHours,
                Arrays.asList(
                        new BranchService(ServiceIds.MENS_HAIRCUT, 1200, 25),
                        new BranchService(ServiceIds.BEARD_CARE, 600, 15)),
                Collections.singletonList(new Employee(9, "Θάνος Π.",
                        serviceIds(ServiceIds.MENS_HAIRCUT, ServiceIds.BEARD_CARE), rioHours))));

        // 9 έως 11. Οι υπόλοιπες κατηγορίες. Το Άνθος Nails ζητά ολόκληρο το ποσό με την κράτηση.
        WorkingHours movHours = everyWorkingDay(range("10:00", "14:00"), range("17:00", "20:30"));
        branches.add(new Branch(9, 8, ServiceCategory.HAIR,
                "Μωβ Hair Studio", "Δημ. Γούναρη", "Δημ. Γούναρη, Πάτρα",
                new GeoPoint(38.2499, 21.7385),
                photos("blow_dry_at_work", "hair_dryer"), rating(4.8, 72),
                PaymentPolicy.percent(20), movHours,
                Arrays.asList(
                        new BranchService(ServiceIds.HAIR_WASH, 400, 10),
                        new BranchService(ServiceIds.WOMENS_HAIRCUT, 1800, 40),
                        new BranchService(ServiceIds.BLOW_DRY, 1500, 30),
                        new BranchService(ServiceIds.HAIR_COLOR, 2800, 75)),
                Collections.singletonList(new Employee(10, "Ελένη Γ.", serviceIds(
                        ServiceIds.HAIR_WASH, ServiceIds.WOMENS_HAIRCUT,
                        ServiceIds.BLOW_DRY, ServiceIds.HAIR_COLOR), movHours))));
        WorkingHours anthosHours =
                everyWorkingDay(range("10:00", "14:30"), range("17:00", "20:30"));
        branches.add(new Branch(10, 9, ServiceCategory.NAILS,
                "Άνθος Nails", "Ρήγα Φεραίου", "Ρήγα Φεραίου, Πάτρα",
                new GeoPoint(38.2475, 21.7334),
                photos("mint_nails", "nail_polish_row"), rating(4.9, 64),
                PaymentPolicy.full(), anthosHours,
                Arrays.asList(
                        new BranchService(ServiceIds.MANICURE, 1500, 40),
                        new BranchService(ServiceIds.PEDICURE, 2200, 50)),
                Collections.singletonList(new Employee(11, "Μαρία Χ.",
                        serviceIds(ServiceIds.MANICURE, ServiceIds.PEDICURE), anthosHours))));
        WorkingHours lotosHours = everyWorkingDay(range("10:00", "14:00"), range("17:30", "20:30"));
        branches.add(new Branch(11, 10, ServiceCategory.FACE,
                "Λωτός Skin Care", "Κανάρη", "Κανάρη, Πάτρα",
                new GeoPoint(38.2463, 21.7431),
                photos("bowl_succulent"), rating(4.7, 41),
                PaymentPolicy.fixed(1000), lotosHours,
                Arrays.asList(
                        new BranchService(ServiceIds.FACIAL_CLEANSING, 3000, 50),
                        new BranchService(ServiceIds.EYEBROWS, 800, 15)),
                Collections.singletonList(new Employee(12, "Ιωάννα Φ.",
                        serviceIds(ServiceIds.FACIAL_CLEANSING, ServiceIds.EYEBROWS),
                        lotosHours))));
        return branches;
    }

    /** Ίδιες ώρες Δευτέρα έως Σάββατο. Την Κυριακή τα καταστήματα είναι κλειστά. */
    private static WorkingHours everyWorkingDay(TimeRange... ranges) {
        WorkingHours week = WorkingHours.empty();
        for (DayOfWeek day : DayOfWeek.values()) {
            if (day != DayOfWeek.SUNDAY) {
                week = week.withDay(day, ranges);
            }
        }
        return week;
    }

    /** Ονόματα αρχείων από τον φάκελο assets/photos της εφαρμογής. Η πρώτη είναι το εξώφυλλο. */
    private static List<String> photos(String... names) {
        return Arrays.asList(names);
    }

    /** Οι βαθμολογίες των σχεδίων. Εδώ είναι σκέτοι αριθμοί, χωρίς αξιολογήσεις από πίσω. */
    private static BranchRating rating(double average, int count) {
        return new BranchRating(average, count, Collections.emptyList());
    }

    private static TimeRange range(String start, String end) {
        return new TimeRange(LocalTime.parse(start), LocalTime.parse(end));
    }

    private static Set<Integer> serviceIds(Integer... ids) {
        return new HashSet<>(Arrays.asList(ids));
    }
}
