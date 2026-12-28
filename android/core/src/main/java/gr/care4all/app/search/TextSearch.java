package gr.care4all.app.search;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Ετοιμάζει κείμενα για σύγκριση, ώστε «ΣΤΟΆ», «στοα» και «stoa» να σημαίνουν το ίδιο. */
public final class TextSearch {

    private static final String GREEK = "αβγδεζηθικλμνξοπρστυφχψω";
    /** Το λατινικό γράμμα για κάθε ελληνικό, με την ίδια σειρά (πρότυπο ΕΛΟΤ 743). */
    private static final String[] LATIN = {"a", "v", "g", "d", "e", "z", "i", "th", "i", "k", "l",
            "m", "n", "x", "o", "p", "r", "s", "t", "y", "f", "ch", "ps", "o"};

    private TextSearch() {
    }

    /** Χωρίς τόνους, κεφαλαία και τελικό σίγμα. Αρκεί για αλφαβητική ταξινόμηση. */
    public static String simplify(String text) {
        // Το NFD χωρίζει το «ύ» σε «υ» και τόνο. Το \p{M} αφαιρεί όλους τους τόνους.
        return Normalizer.normalize(text.trim(), Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .toLowerCase(Locale.ROOT)
                .replace('ς', 'σ');
    }

    /**
     * Οι λέξεις ενός κειμένου με λατινικά γράμματα: το «Δημ. Γούναρη» δίνει «dim» και «gounari».
     * Έτσι ο χρήστης βρίσκει το ίδιο κατάστημα με ελληνικό ή αγγλικό πληκτρολόγιο.
     */
    public static List<String> wordsOf(String text) {
        List<String> words = new ArrayList<>();
        // Χωρίζουμε σε ό,τι δεν είναι γράμμα ή αριθμός: κενά, τελείες, κόμματα, «&».
        for (String word : simplify(text).split("[^\\p{L}\\p{N}]+")) {
            if (!word.isEmpty()) {
                words.add(toLatin(word));
            }
        }
        return words;
    }

    private static String toLatin(String word) {
        StringBuilder latin = new StringBuilder();
        // Το «ου» είναι ο μόνος συνδυασμός που δεν γράφεται γράμμα προς γράμμα.
        for (char letter : word.replace("ου", "ou").toCharArray()) {
            int position = GREEK.indexOf(letter);
            latin.append(position < 0 ? String.valueOf(letter) : LATIN[position]);
        }
        return latin.toString();
    }
}
