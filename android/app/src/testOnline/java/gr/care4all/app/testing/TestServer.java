package gr.care4all.app.testing;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;

import gr.care4all.app.catalog.CatalogChoice;

/** Ο πραγματικός server σε δική του διεργασία, όπως όταν τον ξεκινά ο χρήστης με το Gradle. */
public final class TestServer {

    /** Για την επιχειρηματία και τον διαχειριστή, που τους δημιουργεί ο ίδιος ο server. */
    public static final String PASSWORD = "only-for-tests";
    private static final String READY = "απαντά στο";

    private static Process process;
    /** Ό,τι έγραψε ο server στην κονσόλα του αφού ξεκίνησε. */
    private static final StringBuffer CONSOLE = new StringBuffer();

    private TestServer() {
    }

    /** Με τον βασικό κατάλογο και το ίδιο ρολόι όπως τα tests. */
    public static void start() throws IOException {
        start(CatalogChoice.BASIC, TestBranches.SUNDAY_MORNING);
    }

    /** Επιστρέφει αφού ο server δηλώσει ότι δέχεται αιτήματα. */
    public static void start(CatalogChoice catalog, LocalDateTime now) throws IOException {
        if (process != null) {
            return;
        }
        ProcessBuilder builder = new ProcessBuilder(
                System.getProperty("java.home") + "/bin/java", "-Dfile.encoding=UTF-8",
                "-Dstdout.encoding=UTF-8", "gr.care4all.server.ServerMain",
                catalog.name(), now.toString());
        builder.environment().put("CLASSPATH", System.getProperty("care4all.server"));
        builder.environment().put("CARE4ALL_DEMO_PASSWORD", PASSWORD);
        builder.redirectErrorStream(true);
        process = builder.start();
        Runtime.getRuntime().addShutdownHook(new Thread(process::destroy));

        BufferedReader output = new BufferedReader(new InputStreamReader(
                process.getInputStream(), StandardCharsets.UTF_8));
        StringBuilder lines = new StringBuilder();
        String line;
        while ((line = output.readLine()) != null) {
            if (line.contains(READY)) {
                CONSOLE.setLength(0);
                new Thread(() -> readConsole(output)).start();
                return;
            }
            lines.append(line).append('\n');
        }
        throw new IllegalStateException("Ο server δεν ξεκίνησε:\n" + lines);
    }

    /** Διαβάζει συνέχεια. Αλλιώς η κονσόλα θα γέμιζε και ο server θα περίμενε για πάντα. */
    private static void readConsole(BufferedReader output) {
        try {
            String line;
            while ((line = output.readLine()) != null) {
                CONSOLE.append(line).append('\n');
            }
        } catch (IOException e) {
            // Ο server σταμάτησε.
        }
    }

    public static String getConsole() {
        return CONSOLE.toString();
    }

    public static void stop() throws InterruptedException {
        if (process != null) {
            process.destroy();
            process.waitFor();
            process = null;
        }
    }
}
