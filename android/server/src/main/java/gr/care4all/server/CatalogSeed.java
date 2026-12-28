package gr.care4all.server;

import com.google.cloud.firestore.DocumentReference;
import com.google.cloud.firestore.Query;
import com.google.cloud.firestore.QueryDocumentSnapshot;

import org.json.JSONObject;

import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import gr.care4all.app.booking.BookingJson;
import gr.care4all.app.booking.BookingRecord;
import gr.care4all.app.catalog.CatalogChoice;
import gr.care4all.app.catalog.CatalogData;
import gr.care4all.app.catalog.CatalogJson;
import gr.care4all.app.catalog.PublishRules;
import gr.care4all.app.data.model.ApprovalStatus;
import gr.care4all.app.data.model.Branch;
import gr.care4all.app.data.model.Business;
import gr.care4all.app.data.model.Service;
import gr.care4all.app.review.ReviewRules;
import gr.care4all.app.search.BusyDayJson;
import gr.care4all.app.search.BusyTime;

/**
 * Γράφει έναν δοκιμαστικό κατάλογο στην κεντρική βάση. Εκτελείται σε κάθε εκκίνηση, πριν ο server
 * αρχίσει να δέχεται αιτήματα.
 *
 * Κάθε έγγραφο έχει σταθερό id, άρα η επανάληψη το ενημερώνει και δεν δημιουργεί δεύτερο. Από εδώ
 * δεν αλλάζουν ποτέ οι λογαριασμοί, τα αγαπημένα, οι κρατήσεις των χρηστών και όσα έχει αποφασίσει
 * ο διαχειριστής για μια επιχείρηση.
 */
final class CatalogSeed {

    private final CentralDatabase database;
    private final Clock clock;

    CatalogSeed(CentralDatabase database, Clock clock) {
        this.database = database;
        this.clock = clock;
    }

    /** Μετά από αυτό φαίνονται μόνο τα καταστήματα αυτού του καταλόγου, όποιος κι αν υπήρχε. */
    void write(CatalogChoice choice) throws Exception {
        CatalogData data = CatalogData.load(choice);
        saveServices(data.getServices());
        saveBranches(data.getBranches(), saveBusinesses(data.getBusinesses()));
        saveVisits(data);
        savePhoneAppointments(data);
    }

    // ----- Κατάλογος -----

    private void saveServices(List<Service> services) throws Exception {
        Map<DocumentReference, Map<String, Object>> documents = new HashMap<>();
        for (Service service : services) {
            documents.put(database.service(service.getId()),
                    CatalogJson.writeService(service).toMap());
        }
        database.saveAll(documents);
        for (DocumentReference old : findOthers(database.services(), documents)) {
            CentralDatabase.await(old.delete());
        }
    }

    /**
     * Επιστρέφει και την έγκριση κάθε επιχείρησης. Αν υπάρχει ήδη στη βάση ισχύει ό,τι γράφει
     * εκεί, γιατί μπορεί να το έχει αλλάξει ο διαχειριστής.
     */
    private Map<Integer, ApprovalStatus> saveBusinesses(List<Business> businesses)
            throws Exception {
        Map<Integer, ApprovalStatus> approvals = new HashMap<>();
        for (QueryDocumentSnapshot saved : database.find(database.businesses())) {
            Business business = CatalogJson.readBusiness(new JSONObject(saved.getData()));
            approvals.put(business.getId(), business.getApproval());
        }
        Map<DocumentReference, Map<String, Object>> documents = new HashMap<>();
        for (Business business : businesses) {
            approvals.putIfAbsent(business.getId(), business.getApproval());
            documents.put(database.business(business.getId()), CatalogJson.writeBusiness(
                    new Business(business.getId(), business.getName(),
                            approvals.get(business.getId()))).toMap());
        }
        database.saveAll(documents);
        return approvals;
    }

    /** Όσα ανήκουν σε άλλον κατάλογο αποσύρονται αλλά μένουν, γιατί ίσως έχουν κρατήσεις. */
    private void saveBranches(List<Branch> branches, Map<Integer, ApprovalStatus> approvals)
            throws Exception {
        List<BookingRecord> reviewed = findReviewedByUsers();
        Map<DocumentReference, Map<String, Object>> documents = new HashMap<>();
        for (Branch branch : branches) {
            Map<String, Object> document =
                    CatalogJson.writeBranch(addReviews(branch, reviewed)).toMap();
            document.put(CatalogJson.IS_PUBLISHED, PublishRules.canBePublished(
                    approvals.get(branch.getBusinessId()), branch));
            documents.put(database.branch(branch.getId()), document);
        }
        database.saveAll(documents);
        for (DocumentReference old : findOthers(database.branches(), documents)) {
            CentralDatabase.await(old.update(CatalogJson.IS_PUBLISHED, false));
        }
    }

    // ----- Αξιολογήσεις των χρηστών -----

    /** Οι κρατήσεις των χρηστών που έχουν αξιολόγηση, από την παλιότερη προς τη νεότερη. */
    private List<BookingRecord> findReviewedByUsers() throws Exception {
        List<BookingRecord> reviewed = new ArrayList<>();
        for (QueryDocumentSnapshot saved : database.find(database.bookings().whereGreaterThan(
                BookingJson.BOOKING_ID, FirestoreBookingStore.LAST_RESERVED_ID))) {
            BookingRecord booking = BookingJson.read(new JSONObject(saved.getData()));
            if (booking.review != null) {
                reviewed.add(booking);
            }
        }
        reviewed.sort(Comparator.comparing(booking -> booking.review.createdAt));
        return reviewed;
    }

    /** Η βαθμολογία του καταλόγου προκύπτει μόνο από τις δικές του επισκέψεις. */
    private static Branch addReviews(Branch branch, List<BookingRecord> reviewed) {
        Branch rated = branch;
        for (BookingRecord booking : reviewed) {
            if (booking.branchId == branch.getId()) {
                rated = rated.withRating(rated.getRating().with(
                        ReviewRules.publish(booking.customerName, booking.review)));
            }
        }
        return rated;
    }

    // ----- Επισκέψεις και τηλεφωνικά ραντεβού -----

    /** Οι πελάτες είναι φανταστικοί: κανένας λογαριασμός δεν έχει το uid που γράφεται εδώ. */
    private void saveVisits(CatalogData data) throws Exception {
        Map<Integer, Branch> branches = new HashMap<>();
        for (Branch branch : data.getBranches()) {
            branches.put(branch.getId(), branch);
        }
        Map<DocumentReference, Map<String, Object>> documents = new HashMap<>();
        for (BookingRecord visit : data.getVisits()) {
            documents.put(database.booking(visit.id), FirestoreBookingStore.toDocument(visit,
                    "sample-customer-" + visit.customerId, branches.get(visit.branchId)));
        }
        database.saveAll(documents);
        Query allVisits = database.bookings().whereLessThanOrEqualTo(
                BookingJson.BOOKING_ID, FirestoreBookingStore.LAST_RESERVED_ID);
        for (DocumentReference old : findOthers(allVisits, documents)) {
            CentralDatabase.await(old.delete());
        }
    }

    /**
     * Γεμίζει μόνο τις ημέρες που δεν έχουν ακόμη έγγραφο. Σε όποια υπάρχει ήδη μπορεί να έχει
     * κλείσει ώρα ένας χρήστης, και ένα τηλεφωνικό ραντεβού θα έπεφτε πάνω στη δική του.
     */
    private void savePhoneAppointments(CatalogData data) throws Exception {
        LocalDate today = LocalDate.now(clock);
        Map<DocumentReference, List<BusyTime>> days = new HashMap<>();
        for (BusyTime time : data.createPhoneAppointments(today)) {
            days.computeIfAbsent(database.employeeDay(time.getEmployeeId(),
                    time.getStart().toLocalDate()), day -> new ArrayList<>()).add(time);
        }
        for (QueryDocumentSnapshot saved : database.find(database.employeeDays()
                .whereGreaterThanOrEqualTo(BusyDayJson.DATE, today.toString()))) {
            days.remove(saved.getReference());
        }
        Map<DocumentReference, Map<String, Object>> documents = new HashMap<>();
        days.forEach((day, times) -> documents.put(day, BusyDayJson.write(
                times.get(0).getEmployeeId(), times.get(0).getStart().toLocalDate(), times)
                .toMap()));
        database.saveAll(documents);
    }

    /** Όσα έγγραφα υπάρχουν στη βάση αλλά όχι σε αυτά που μόλις γράφτηκαν. */
    private List<DocumentReference> findOthers(
            Query saved, Map<DocumentReference, Map<String, Object>> written) throws Exception {
        List<DocumentReference> others = new ArrayList<>();
        for (QueryDocumentSnapshot document : database.find(saved)) {
            if (!written.containsKey(document.getReference())) {
                others.add(document.getReference());
            }
        }
        return others;
    }
}
