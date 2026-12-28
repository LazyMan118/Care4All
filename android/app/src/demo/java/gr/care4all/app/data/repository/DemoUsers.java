package gr.care4all.app.data.repository;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;

import gr.care4all.app.data.model.User;

/**
 * Οι έτοιμοι χρήστες της επίδειξης. Τα στοιχεία τους είναι υποθετικά και δεν έχουν κωδικό, γιατί
 * χωρίς server δεν υπάρχει κανείς να τον ελέγξει.
 */
public final class DemoUsers {

    public static final User ARIS = new User(1, "Άρης", "Μάρκου", "aris@example.com",
            null, false, Collections.emptySet());
    /** Δεύτερος πελάτης, για να φαίνεται ότι ο καθένας βλέπει μόνο τα δικά του δεδομένα. */
    public static final User MARIA = new User(2, "Μαρία", "Δήμου", "maria@example.com",
            null, false, Collections.emptySet());
    /** Επιχειρηματίας με τη Στοά, τη Σκάλα και τα δύο καταστήματα του Φάρου. */
    public static final User ELENI = new User(3, "Ελένη", "Ρήγα", "eleni@example.com",
            null, false, new HashSet<>(Arrays.asList(1, 2, 6)));

    static final List<User> ALL = Arrays.asList(ARIS, MARIA, ELENI);

    private DemoUsers() {
    }
}
