package gr.care4all.server;

import java.time.Clock;
import java.time.LocalDateTime;

import gr.care4all.app.catalog.CatalogChoice;
import gr.care4all.app.data.model.GreekTime;

/** Η εκκίνηση του server: gradlew :server:run, αφού ξεκινήσουν οι emulators. */
public final class ServerMain {

    static final int PORT = 8085;
    private static final String PASSWORD = "CARE4ALL_DEMO_PASSWORD";

    private ServerMain() {
    }

    /**
     * @param args προαιρετικά ο κατάλογος, PATRAS ή BASIC, και μετά μία σταθερή ώρα, π.χ.
     *             2026-12-27T10:00, που τη χρειάζονται μόνο τα tests της εφαρμογής
     */
    public static void main(String[] args) throws Exception {
        CatalogChoice choice = args.length == 0
                ? CatalogChoice.PATRAS : CatalogChoice.valueOf(args[0]);
        Clock clock = args.length < 2 ? Clock.system(GreekTime.ZONE)
                : Clock.fixed(LocalDateTime.parse(args[1]).atZone(GreekTime.ZONE).toInstant(),
                        GreekTime.ZONE);
        Care4AllServer server = new Care4AllServer("server", PORT, clock);
        server.prepareCatalog(choice);
        System.out.println("Φορτώθηκε ο κατάλογος " + choice + ".");
        String password = System.getenv(PASSWORD);
        if (password == null) {
            System.out.println("Δεν δόθηκε " + PASSWORD
                    + ", άρα δεν υπάρχουν έτοιμοι λογαριασμοί επιχειρηματία και διαχειριστή.");
        } else {
            server.prepareTestAccounts(password);
            System.out.println("Έτοιμοι λογαριασμοί, με τον κωδικό που όρισες όταν ξεκίνησαν οι"
                    + " emulators: " + TestAccounts.OWNER.getEmail()
                    + ", " + TestAccounts.ADMIN.getEmail());
        }
        server.start();
        System.out.println("Ο server του Care4All απαντά στο http://127.0.0.1:"
                + server.getPort() + ". Σταματά με Ctrl+C.");
    }
}
