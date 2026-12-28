package gr.care4all.app.catalog;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import gr.care4all.app.booking.BookingLine;
import gr.care4all.app.booking.BookingRecord;
import gr.care4all.app.booking.BookingRules;
import gr.care4all.app.data.model.BookingStatus;
import gr.care4all.app.data.model.Branch;
import gr.care4all.app.data.model.BranchRating;
import gr.care4all.app.data.model.BranchService;
import gr.care4all.app.data.model.Business;
import gr.care4all.app.data.model.Employee;
import gr.care4all.app.data.model.Service;
import gr.care4all.app.data.model.WorkingHours;
import gr.care4all.app.review.ReviewRecord;
import gr.care4all.app.review.ReviewRules;

/**
 * Διαβάζει τον εμπλουτισμένο κατάλογο. Ξεκινά από τα 11 καταστήματα του {@link SampleData} και
 * προσθέτει ό,τι βρει στα αρχεία patras.json και patras_visits.json, στον φάκελο
 * core/src/main/resources.
 *
 * Όλες οι επωνυμίες, οι τιμές, οι πελάτες και οι κριτικές είναι φανταστικές. Πραγματικές είναι
 * μόνο οι περιοχές της Πάτρας, με τα σημεία τους στον χάρτη κατά προσέγγιση.
 */
final class PatrasCatalog {

    private static final String BRANCHES_FILE = "patras.json";
    private static final String VISITS_FILE = "patras_visits.json";

    private final Map<Integer, Service> services = new TreeMap<>();
    private final List<Business> businesses = SampleData.createBusinesses();
    private final Map<Integer, Branch> branches = new TreeMap<>();
    private final Map<Integer, Integer> phonePercents = new HashMap<>();
    private final List<BookingRecord> visits = new ArrayList<>();

    private PatrasCatalog() {
    }

    static CatalogData load() {
        try {
            PatrasCatalog catalog = new PatrasCatalog();
            catalog.addBranches(new JSONObject(readFile(BRANCHES_FILE)));
            catalog.addVisits(new JSONArray(readFile(VISITS_FILE)));
            return new CatalogData(new ArrayList<>(catalog.services.values()), catalog.businesses,
                    new ArrayList<>(catalog.branches.values()), catalog.visits,
                    catalog.phonePercents);
        } catch (IOException | JSONException e) {
            // Τα αρχεία είναι μέσα στην εφαρμογή. Αν δεν διαβάζονται, το λάθος είναι δικό μας.
            throw new IllegalStateException("Δεν διαβάζεται ο κατάλογος", e);
        }
    }

    // ----- Καταστήματα -----

    private void addBranches(JSONObject file) throws JSONException {
        for (Service service : SampleData.createServices()) {
            services.put(service.getId(), service);
        }
        for (JSONObject json : objectsOf(file.getJSONArray("services"))) {
            Service service = CatalogJson.readService(json);
            services.put(service.getId(), service);
        }
        for (JSONObject json : objectsOf(file.getJSONArray("businesses"))) {
            businesses.add(CatalogJson.readBusiness(json));
        }

        WorkingHours holidays = CatalogJson.readHolidays(file.getJSONArray("holidays"));
        for (Branch branch : SampleData.createBranches()) {
            add(branch, holidays);
        }
        for (JSONObject json : objectsOf(file.getJSONArray("branches"))) {
            Branch branch = CatalogJson.readBranch(json);
            add(branch, holidays);
            phonePercents.put(branch.getId(), json.getInt("phone_bookings_pct"));
        }
    }

    /**
     * Προσθέτει το κατάστημα με τις κοινές αργίες. Αν το ίδιο έχει ορίσει κάτι άλλο για μια
     * ημερομηνία, π.χ. ένα spa που ανοίγει στα Θεοφάνια, ισχύει το δικό του. Εκείνες τις ημέρες οι
     * επαγγελματίες ακολουθούν το ωράριο του καταστήματος, εκτός αν έχουν άδεια.
     */
    private void add(Branch branch, WorkingHours holidays) {
        WorkingHours opening = branch.getOpeningHours().withExceptionsOf(holidays);
        List<Employee> employees = new ArrayList<>();
        for (Employee employee : branch.getEmployees()) {
            employees.add(new Employee(employee.getId(), employee.getName(),
                    employee.getServiceIds(), employee.getSchedule().withExceptionsOf(opening)));
        }
        branches.put(branch.getId(), branch.withHours(opening, employees));
    }

    // ----- Επισκέψεις -----

    private void addVisits(JSONArray file) throws JSONException {
        for (JSONObject json : objectsOf(file)) {
            visits.add(readVisit(json));
        }
        // Η βαθμολογία δεν γράφεται πουθενά με το χέρι. Προκύπτει από τις επισκέψεις.
        List<BookingRecord> byReviewTime = new ArrayList<>(visits);
        byReviewTime.sort(Comparator.comparing(visit -> visit.review.createdAt));
        branches.replaceAll((id, branch) -> branch.withRating(BranchRating.none()));
        for (BookingRecord visit : byReviewTime) {
            Branch branch = branches.get(visit.branchId);
            branches.put(visit.branchId, branch.withRating(branch.getRating().with(
                    ReviewRules.publish(visit.customerName, visit.review))));
        }
    }

    /**
     * Στο αρχείο υπάρχει μόνο ποιος πήγε, πού, πότε και τι έκανε. Οι τιμές, οι διάρκειες και η
     * προκαταβολή συμπληρώνονται από το κατάστημα, όπως σε κάθε κράτηση.
     */
    private BookingRecord readVisit(JSONObject json) throws JSONException {
        Branch branch = branches.get(json.getInt("branch_id"));
        BookingRecord visit = new BookingRecord();
        visit.id = json.getInt("booking_id");
        visit.version = 1;
        visit.requestId = "visit-" + visit.id;
        visit.customerId = json.getInt("customer_id");
        visit.customerName = json.getString("customer_name");
        visit.branchId = branch.getId();
        visit.businessId = branch.getBusinessId();
        visit.status = BookingStatus.COMPLETED;
        visit.terms = "";
        visit.createdAt = LocalDateTime.parse(json.getString("created_at"));

        LocalDateTime start = LocalDateTime.parse(json.getString("starts_at"));
        for (JSONObject item : objectsOf(json.getJSONArray("items"))) {
            BranchService service = branch.findService(item.getInt("service_id"));
            Employee employee = branch.findEmployee(item.getInt("employee_id"));
            LocalDateTime end = start.plusMinutes(service.getDurationMinutes());
            visit.lines.add(new BookingLine(service.getServiceId(),
                    services.get(service.getServiceId()).getName(), employee.getId(),
                    employee.getName(), start, end, service.getPriceCents()));
            visit.totalCents += service.getPriceCents();
            start = end;
        }
        visit.paidCents = BookingRules.depositCents(branch.getPaymentPolicy(), visit.totalCents);
        visit.lateFeeCents = BookingRules.lateFeeCents(visit.totalCents);
        visit.review = new ReviewRecord(json.getInt("rating"), json.getString("comment"),
                LocalDateTime.parse(json.getString("reviewed_at")));
        return visit;
    }

    // ----- Βοηθητικές μέθοδοι -----

    /** Τα στοιχεία ενός πίνακα JSON, για να διαβάζονται με μια απλή for. */
    private static List<JSONObject> objectsOf(JSONArray array) throws JSONException {
        List<JSONObject> objects = new ArrayList<>();
        for (int i = 0; i < array.length(); i++) {
            objects.add(array.getJSONObject(i));
        }
        return objects;
    }

    private static String readFile(String name) throws IOException {
        try (InputStream input = PatrasCatalog.class.getResourceAsStream(name)) {
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            byte[] buffer = new byte[8192];
            int count = input.read(buffer);
            while (count != -1) {
                bytes.write(buffer, 0, count);
                count = input.read(buffer);
            }
            return bytes.toString("UTF-8");
        }
    }
}
