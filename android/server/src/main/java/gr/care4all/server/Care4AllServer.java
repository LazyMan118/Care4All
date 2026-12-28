package gr.care4all.server;

import com.google.firebase.FirebaseApp;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.cloud.FirestoreClient;

import java.io.IOException;
import java.time.Clock;

import gr.care4all.app.account.UserJson;
import gr.care4all.app.catalog.CatalogChoice;

/** Συνδέει τα κομμάτια του server και ορίζει ποιες λειτουργίες προσφέρει. */
final class Care4AllServer {

    private final FirebaseApp firebase;
    private final CentralDatabase database;
    private final ApiServer api;
    private final CatalogSeed catalogSeed;
    private final TestAccounts testAccounts;

    /**
     * @param name όνομα για τη σύνδεση με το Firebase, ώστε να χωρούν πολλές στο ίδιο πρόγραμμα
     * @param port η θύρα όπου θα ακούει ή 0 για οποιαδήποτε ελεύθερη
     */
    Care4AllServer(String name, int port, Clock clock) throws IOException {
        firebase = FirebaseApp.initializeApp(Emulators.createOptions(), name);
        FirebaseAuth auth = FirebaseAuth.getInstance(firebase);
        database = new CentralDatabase(FirestoreClient.getFirestore(firebase));
        Accounts accounts = new Accounts(database, clock);
        Bookings bookings = new Bookings(database, accounts, clock);
        Favorites favorites = new Favorites(database, clock);
        Approvals approvals = new Approvals(database, accounts);
        catalogSeed = new CatalogSeed(database, clock);
        testAccounts = new TestAccounts(auth, accounts);

        api = new ApiServer(auth, port);
        api.on("GET /account",
                (caller, body) -> UserJson.write(accounts.find(caller)));
        api.on("POST /account",
                (caller, body) -> UserJson.write(
                        accounts.create(caller, UserJson.readForm(body))));
        api.on("POST /account/update",
                (caller, body) -> UserJson.write(
                        accounts.update(caller, UserJson.readForm(body))));
        api.on("POST /favorites", favorites::change);
        api.on("POST /bookings", bookings::confirm);
        api.on("POST /bookings/check", bookings::check);
        api.on("POST /bookings/time", bookings::changeTime);
        api.on("POST /bookings/cancel", bookings::cancel);
        api.on("POST /bookings/status", bookings::changeStatus);
        api.on("POST /bookings/review", bookings::review);
        api.on("POST /admin/business", approvals::change);
    }

    /** Γράφει ή ενημερώνει έναν δοκιμαστικό κατάλογο. Καλείται πριν από τη start. */
    void prepareCatalog(CatalogChoice choice) throws Exception {
        catalogSeed.write(choice);
    }

    void prepareTestAccounts(String password) throws Exception {
        testAccounts.prepare(password);
    }

    void start() {
        api.start();
    }

    int getPort() {
        return api.getPort();
    }

    void stop() {
        api.stop();
        database.close();
        firebase.delete();
    }
}
