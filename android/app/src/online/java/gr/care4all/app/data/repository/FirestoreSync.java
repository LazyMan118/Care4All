package gr.care4all.app.data.repository;

import androidx.datastore.preferences.core.Preferences;
import androidx.datastore.preferences.core.PreferencesKeys;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.CollectionReference;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.MetadataChanges;
import com.google.firebase.firestore.Query;

import org.json.JSONException;
import org.json.JSONObject;

import java.time.DateTimeException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;

import gr.care4all.app.account.FavoriteJson;
import gr.care4all.app.account.UserJson;
import gr.care4all.app.booking.BookingJson;
import gr.care4all.app.booking.BookingRecord;
import gr.care4all.app.catalog.CatalogJson;
import gr.care4all.app.data.Diagnostics;
import gr.care4all.app.data.local.BranchEntity;
import gr.care4all.app.data.local.FavoriteEntity;
import gr.care4all.app.data.model.Branch;
import gr.care4all.app.data.model.GreekTime;
import gr.care4all.app.data.model.Service;
import gr.care4all.app.data.model.User;
import gr.care4all.app.search.BusyDayJson;
import gr.care4all.app.search.BusyTime;

/**
 * Φέρνει στη Room ό,τι αλλάζει στην κεντρική βάση.
 *
 * Δεν ρωτάμε τη Firestore κάθε φορά που ανοίγει μια οθόνη. Δηλώνουμε μία φορά τι μας ενδιαφέρει,
 * με έναν listener για κάθε ερώτηση, και εκείνη στέλνει την πλήρη απάντηση τώρα και μετά από κάθε
 * αλλαγή, όποιος κι αν την έκανε. Όταν επιστρέψει η σύνδεση συνεχίζει μόνη της.
 */
final class FirestoreSync {

    /** Τι κάνουμε με τα έγγραφα μιας απάντησης, στο νήμα της βάσης. */
    private interface Save {
        void run(List<JSONObject> documents) throws JSONException;
    }

    private static final Preferences.Key<Long> LAST_UPDATE =
            PreferencesKeys.longKey("last_update");

    private final FirebaseFirestore firestore;
    private final FirebaseAuth auth;
    private final LocalCopy copy;
    private final Device device;
    private final MutableLiveData<SyncStatus> status = new MutableLiveData<>();
    /** Οι listeners με προσωπικά στοιχεία. Σταματούν όλοι μόλις αλλάξει ο χρήστης. */
    private final List<ListenerRegistration> userListeners = new ArrayList<>();
    private final List<ListenerRegistration> businessListeners = new ArrayList<>();
    private Set<Integer> followedBusinesses = Collections.emptySet();

    FirestoreSync(FirebaseFirestore firestore, FirebaseAuth auth, LocalCopy copy, Device device) {
        this.firestore = firestore;
        this.auth = auth;
        this.copy = copy;
        this.device = device;
        long lastUpdate = device.preferences.get(LAST_UPDATE, 0L);
        status.setValue(new SyncStatus(SyncStatus.State.CONNECTING,
                lastUpdate == 0 ? null : GreekTime.fromMillis(lastUpdate)));
    }

    LiveData<SyncStatus> getStatus() {
        return status;
    }

    /** Καλείται μία φορά, στην εκκίνηση της εφαρμογής. */
    void start() {
        Query publishedBranches = firestore.collection("branches")
                .whereEqualTo(CatalogJson.IS_PUBLISHED, true);
        follow(firestore.collection("services"), this::saveServices);
        follow(firestore.collection("employee_days").whereGreaterThanOrEqualTo(
                BusyDayJson.DATE, LocalDate.now(device.clock).toString()), this::saveBusyDays);
        follow(publishedBranches, this::saveBranches);
        followConnection(publishedBranches);
        // Ο επισκέπτης δεν έχει προσωπικούς listeners. Σε αλλαγή χρήστη φεύγουν οι προηγούμενοι.
        device.session.getUserId().observeForever(this::followUser);
    }

    // ----- Δημόσια στοιχεία -----

    private void saveServices(List<JSONObject> documents) throws JSONException {
        List<Service> services = new ArrayList<>();
        for (JSONObject document : documents) {
            services.add(CatalogJson.readService(document));
        }
        copy.saveServices(services);
    }

    private void saveBranches(List<JSONObject> documents) throws JSONException {
        List<Branch> branches = new ArrayList<>();
        for (JSONObject document : documents) {
            branches.add(CatalogJson.readBranch(document));
        }
        copy.saveBranches(branches);
    }

    private void saveBusyDays(List<JSONObject> documents) throws JSONException {
        List<BusyTime> times = new ArrayList<>();
        for (JSONObject document : documents) {
            times.addAll(BusyDayJson.read(document));
        }
        copy.saveBusyTimes(times);
    }

    // ----- Προσωπικά στοιχεία -----

    private void followUser(int userId) {
        stop(userListeners);
        followBusinesses(userId, Collections.emptySet());
        FirebaseUser account = auth.getCurrentUser();
        if (userId == SessionRepository.GUEST || account == null) {
            return;
        }
        DocumentReference profile = firestore.collection("users").document(account.getUid());
        userListeners.add(profile.addSnapshotListener(device.diskExecutor,
                MetadataChanges.INCLUDE, (document, error) -> {
                    if (document != null && document.exists()
                            && !document.getMetadata().isFromCache()) {
                        save(Collections.singletonList(document),
                                documents -> saveProfile(userId, documents.get(0)));
                    }
                }));
        userListeners.add(follow(profile.collection("favorites"),
                documents -> saveFavorites(userId, documents)));
        userListeners.add(follow(bookings().whereEqualTo("customer_uid", account.getUid()),
                documents -> saveBookings(userId, documents)));
    }

    /** Ο επιχειρηματίας παρακολουθεί και τις κρατήσεις των πελατών στις επιχειρήσεις του. */
    private void followBusinesses(int userId, Set<Integer> businessIds) {
        if (businessIds.equals(followedBusinesses)) {
            return;
        }
        stop(businessListeners);
        followedBusinesses = businessIds;
        for (int businessId : businessIds) {
            businessListeners.add(follow(
                    bookings().whereEqualTo(CatalogJson.BUSINESS_ID, businessId),
                    documents -> saveBookings(userId, documents)));
        }
    }

    private void saveProfile(int userId, JSONObject document) throws JSONException {
        User user = UserJson.read(document);
        copy.updateUser(userId, user);
        device.mainExecutor.execute(() -> {
            if (device.session.getCurrentUserId() == userId) {
                followBusinesses(userId, user.getBusinessIds());
            }
        });
    }

    private void saveFavorites(int userId, List<JSONObject> documents) throws JSONException {
        List<FavoriteEntity> favorites = new ArrayList<>();
        for (JSONObject document : documents) {
            favorites.add(FavoriteEntity.create(userId,
                    document.getInt(FavoriteJson.BRANCH_ID),
                    LocalDateTime.parse(document.getString(FavoriteJson.SAVED_AT))));
        }
        copy.saveFavorites(userId, favorites);
    }

    private void saveBookings(int userId, List<JSONObject> documents) throws JSONException {
        List<BookingRecord> bookings = new ArrayList<>();
        List<BranchEntity> branches = new ArrayList<>();
        for (JSONObject document : documents) {
            bookings.add(BookingJson.read(document));
            branches.add(readBranchSummary(document.getJSONObject(BookingJson.BRANCH)));
        }
        copy.saveBookings(userId, bookings, branches);
    }

    private static BranchEntity readBranchSummary(JSONObject json) throws JSONException {
        BranchEntity branch = new BranchEntity();
        branch.branchId = json.getInt(CatalogJson.BRANCH_ID);
        branch.name = json.getString(CatalogJson.NAME);
        branch.address = json.getString(CatalogJson.ADDRESS);
        branch.latitude = json.getDouble(CatalogJson.LATITUDE);
        branch.longitude = json.getDouble(CatalogJson.LONGITUDE);
        // Οι κρατήσεις πριν από την έκδοση 0.9 δεν την έχουν.
        branch.photo = json.optString(CatalogJson.PHOTO);
        return branch;
    }

    private CollectionReference bookings() {
        return firestore.collection("bookings");
    }

    // ----- Listeners -----

    /**
     * Όσο δεν υπάρχει σύνδεση, η Firestore απαντά με ό,τι θυμάται η ίδια, δηλαδή ίσως με τίποτα.
     * Αυτές οι απαντήσεις (isFromCache) αγνοούνται, αλλιώς θα άδειαζαν το αντίγραφο της Room. Με το
     * INCLUDE ειδοποιεί ξανά όταν η ίδια απάντηση επιβεβαιωθεί από τον server.
     */
    private ListenerRegistration follow(Query query, Save save) {
        return query.addSnapshotListener(device.diskExecutor, MetadataChanges.INCLUDE,
                (snapshot, error) -> {
                    if (error != null) {
                        // Π.χ. οι κανόνες δεν επιτρέπουν πια την ανάγνωση. Το αντίγραφο μένει.
                        Diagnostics.report("Συγχρονισμός", error.getCode().name());
                    } else if (!snapshot.getMetadata().isFromCache()) {
                        save(snapshot.getDocuments(), save);
                    }
                });
    }

    private static void save(List<DocumentSnapshot> documents, Save save) {
        try {
            List<JSONObject> contents = new ArrayList<>();
            for (DocumentSnapshot document : documents) {
                contents.add(new JSONObject(document.getData()));
            }
            save.run(contents);
        } catch (JSONException | IllegalArgumentException | DateTimeException e) {
            // Ο server έγραψε κάτι που αυτή η έκδοση της εφαρμογής δεν γνωρίζει.
            Diagnostics.report("Ανάγνωση εγγράφου", e);
        }
    }

    private static void stop(List<ListenerRegistration> listeners) {
        for (ListenerRegistration listener : listeners) {
            listener.remove();
        }
        listeners.clear();
    }

    // ----- Σύνδεση -----

    /**
     * Όλοι οι listeners μοιράζονται την ίδια σύνδεση, άρα αρκεί να ρωτάμε για έναν. Διαλέγουμε τον
     * κατάλογο και δηλώνουμε δεύτερο listener μετά τον πρώτο, στο ίδιο νήμα. Έτσι όταν η οθόνη λέει
     * «ενημερωμένα», τα καταστήματα έχουν ήδη γραφτεί στη Room.
     */
    private void followConnection(Query catalog) {
        catalog.addSnapshotListener(device.diskExecutor, MetadataChanges.INCLUDE,
                (snapshot, error) -> {
                    boolean connected = error == null && !snapshot.getMetadata().isFromCache();
                    device.mainExecutor.execute(() -> showConnection(connected));
                });
    }

    private void showConnection(boolean connected) {
        SyncStatus previous = status.getValue();
        LocalDateTime lastUpdate = previous.lastUpdate;
        if (connected || previous.state == SyncStatus.State.UP_TO_DATE) {
            // Αν η σύνδεση χάθηκε μόλις τώρα, μέχρι αυτή τη στιγμή ήμασταν ενημερωμένοι.
            lastUpdate = LocalDateTime.now(device.clock);
            device.preferences.save(LAST_UPDATE, GreekTime.toMillis(lastUpdate));
        }
        status.setValue(new SyncStatus(connected
                ? SyncStatus.State.UP_TO_DATE : SyncStatus.State.OFFLINE, lastUpdate));
    }
}
