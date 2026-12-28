package gr.care4all.server;

import com.google.api.core.ApiFuture;
import com.google.cloud.firestore.CollectionReference;
import com.google.cloud.firestore.DocumentReference;
import com.google.cloud.firestore.DocumentSnapshot;
import com.google.cloud.firestore.Firestore;
import com.google.cloud.firestore.Query;
import com.google.cloud.firestore.QueryDocumentSnapshot;
import com.google.cloud.firestore.Transaction;
import com.google.cloud.firestore.TransactionOptions;
import com.google.cloud.firestore.WriteBatch;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import gr.care4all.app.catalog.CatalogJson;

/**
 * Η σύνδεση με τη Firestore, τα ονόματα των συλλογών της και οι συναλλαγές.
 *
 * Μια συλλογή αντιστοιχεί περίπου σε πίνακα του διαγράμματος και ένα έγγραφο σε γραμμή του. Όσα
 * διαβάζονται πάντα μαζί, π.χ. μια κράτηση και οι υπηρεσίες της, βρίσκονται στο ίδιο έγγραφο.
 */
final class CentralDatabase {

    /** Μία εργασία μέσα σε συναλλαγή. Η Firestore την επαναλαμβάνει αν άλλαξε κάτι στο μεταξύ. */
    interface Work<T> {
        T run(Transaction transaction) throws Exception;
    }

    /** Αν δύο αιτήματα διεκδικούν τα ίδια έγγραφα, το ένα περιμένει και δοκιμάζει ξανά. */
    private static final int ATTEMPTS = 20;
    /** Πόσα έγγραφα στέλνονται μαζί στη saveAll, ώστε κανένα αίτημα να μη γίνεται τεράστιο. */
    private static final int BATCH_SIZE = 500;

    private final Firestore firestore;
    private final ExecutorService threads = Executors.newCachedThreadPool();
    private final TransactionOptions options;

    CentralDatabase(Firestore firestore) {
        this.firestore = firestore;
        this.options = TransactionOptions.createReadWriteOptionsBuilder()
                .setNumberOfAttempts(ATTEMPTS).setExecutor(threads).build();
    }

    // ----- Συλλογές και έγγραφα -----

    DocumentReference user(String uid) {
        return firestore.collection("users").document(uid);
    }

    DocumentReference favorite(String uid, int branchId) {
        return user(uid).collection("favorites").document(String.valueOf(branchId));
    }

    CollectionReference services() {
        return firestore.collection("services");
    }

    DocumentReference service(int serviceId) {
        return services().document(String.valueOf(serviceId));
    }

    CollectionReference businesses() {
        return firestore.collection("businesses");
    }

    DocumentReference business(int businessId) {
        return businesses().document(String.valueOf(businessId));
    }

    CollectionReference branches() {
        return firestore.collection("branches");
    }

    DocumentReference branch(int branchId) {
        return branches().document(String.valueOf(branchId));
    }

    Query branchesOf(int businessId) {
        return branches().whereEqualTo(CatalogJson.BUSINESS_ID, businessId);
    }

    CollectionReference bookings() {
        return firestore.collection("bookings");
    }

    DocumentReference booking(int bookingId) {
        return bookings().document(String.valueOf(bookingId));
    }

    /** Ποια κράτηση δημιούργησε ένα αίτημα. Το uid μέσα στο όνομα χωρίζει τους χρήστες. */
    DocumentReference bookingRequest(String uid, String requestId) {
        return firestore.collection("booking_requests").document(uid + "_" + requestId);
    }

    CollectionReference employeeDays() {
        return firestore.collection("employee_days");
    }

    /** Οι δεσμευμένες ώρες ενός επαγγελματία σε μία ημέρα. */
    DocumentReference employeeDay(int employeeId, LocalDate date) {
        return employeeDays().document(employeeId + "_" + date);
    }

    /** Ο τελευταίος αύξων αριθμός που δόθηκε, π.χ. σε χρήστη. */
    DocumentReference counter(String name) {
        return firestore.collection("counters").document(name);
    }

    // ----- Συναλλαγές -----

    /** Ή γράφονται όλες οι αλλαγές της εργασίας ή καμία. */
    <T> T inTransaction(Work<T> work) throws Exception {
        return await(firestore.runTransaction(work::run, options));
    }

    /**
     * Διαβάζει ένα έγγραφο μέσα στη συναλλαγή. Μέχρι να τελειώσει η συναλλαγή, η Firestore εγγυάται
     * ότι κανείς άλλος δεν το αλλάζει.
     */
    static DocumentSnapshot read(Transaction transaction, DocumentReference document)
            throws Exception {
        return await(transaction.get(document));
    }

    // ----- Χωρίς συναλλαγή -----

    /** Τα έγγραφα που ταιριάζουν στην ερώτηση αυτή τη στιγμή. */
    List<QueryDocumentSnapshot> find(Query query) throws Exception {
        return await(query.get()).getDocuments();
    }

    /**
     * Γράφει πολλά έγγραφα με λίγα αιτήματα. Δεν προστατεύει από ταυτόχρονες αλλαγές, γι' αυτό
     * χρησιμοποιείται μόνο πριν ο server αρχίσει να δέχεται αιτήματα.
     */
    void saveAll(Map<DocumentReference, Map<String, Object>> documents) throws Exception {
        WriteBatch batch = firestore.batch();
        for (Map.Entry<DocumentReference, Map<String, Object>> document : documents.entrySet()) {
            batch.set(document.getKey(), document.getValue());
            if (batch.getMutationsSize() == BATCH_SIZE) {
                await(batch.commit());
                batch = firestore.batch();
            }
        }
        await(batch.commit());
    }

    /**
     * Περιμένει την απάντηση της βάσης και βγάζει το πραγματικό σφάλμα από την ExecutionException.
     * Χρειάζεται και στη Firestore: επαναλαμβάνει τη συναλλαγή μόνο αν δει το δικό της σφάλμα.
     */
    static <T> T await(ApiFuture<T> future) throws Exception {
        try {
            return future.get();
        } catch (ExecutionException e) {
            throw e.getCause() instanceof Exception ? (Exception) e.getCause() : e;
        }
    }

    void close() {
        threads.shutdown();
    }
}
