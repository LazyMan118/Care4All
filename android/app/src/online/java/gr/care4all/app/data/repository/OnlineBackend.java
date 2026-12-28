package gr.care4all.app.data.repository;

import androidx.lifecycle.LiveData;

import com.google.firebase.FirebaseApp;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.FirebaseFirestoreSettings;
import com.google.firebase.firestore.MemoryCacheSettings;

import java.util.concurrent.Executor;
import java.util.concurrent.Executors;

import gr.care4all.app.data.remote.DevelopmentHost;
import gr.care4all.app.data.remote.ServerClient;

/**
 * Συνδέει τα κομμάτια της έκδοσης online. Τα δεδομένα κάνουν πάντα τον ίδιο κύκλο:
 *
 * οθόνη -> repository -> ServerClient -> server -> Firestore -> FirestoreSync -> Room -> οθόνη
 *
 * Οι οθόνες διαβάζουν μόνο από τη Room, άρα δείχνουν κάτι και χωρίς σύνδεση. Οι αλλαγές όμως
 * γίνονται μόνο στον server. Αν δεν απαντήσει, δεν γράφεται τίποτα στη θέση τους.
 */
final class OnlineBackend implements Backend {

    private final OnlineAccountRepository accounts;
    private final BranchRepository branches;
    private final BookingRepository bookings;
    private final FavoriteRepository favorites;
    private final ReviewRepository reviews;
    private final FirestoreSync sync;

    OnlineBackend(Device device, FirebaseApp firebase) {
        String host = DevelopmentHost.find();
        FirebaseAuth auth = FirebaseAuth.getInstance(firebase);
        auth.useEmulator(host, DevelopmentHost.AUTH_PORT);
        // Ένα νήμα, ώστε οι ενέργειες του χρήστη να τελειώνουν με τη σειρά που ζητήθηκαν.
        Executor networkExecutor = Executors.newSingleThreadExecutor();
        ServerClient server = new ServerClient(host, auth);
        LocalCopy copy = new LocalCopy(device);

        accounts = new OnlineAccountRepository(auth, server, copy, device.session,
                networkExecutor, device.mainExecutor);
        ServerActions actions = new ServerActions(server, networkExecutor, device.mainExecutor,
                accounts::expireSession);
        branches = new OnlineBranchRepository(device.database.catalogDao());
        bookings = new OnlineBookingRepository(device, copy, actions);
        favorites = new OnlineFavoriteRepository(device, actions);
        reviews = new OnlineReviewRepository(device.session, copy, actions);
        sync = new FirestoreSync(connectToFirestore(firebase, host), auth, copy, device);

        accounts.restoreSession();
        sync.start();
    }

    /**
     * Η Firestore έχει και δική της αποθήκευση στο κινητό. Την κλείνουμε, γιατί αυτόν τον ρόλο τον
     * έχει η Room και δύο αντίγραφα θα μπορούσαν να διαφωνούν.
     */
    private static FirebaseFirestore connectToFirestore(FirebaseApp firebase, String host) {
        FirebaseFirestore firestore = FirebaseFirestore.getInstance(firebase);
        firestore.useEmulator(host, DevelopmentHost.FIRESTORE_PORT);
        firestore.setFirestoreSettings(new FirebaseFirestoreSettings.Builder()
                .setLocalCacheSettings(MemoryCacheSettings.newBuilder().build())
                .build());
        return firestore;
    }

    @Override
    public boolean isDemo() {
        return false;
    }

    @Override
    public AccountRepository getAccountRepository() {
        return accounts;
    }

    @Override
    public BranchRepository getBranchRepository() {
        return branches;
    }

    @Override
    public BookingRepository getBookingRepository() {
        return bookings;
    }

    @Override
    public FavoriteRepository getFavoriteRepository() {
        return favorites;
    }

    @Override
    public ReviewRepository getReviewRepository() {
        return reviews;
    }

    @Override
    public LiveData<SyncStatus> getSyncStatus() {
        return sync.getStatus();
    }
}
