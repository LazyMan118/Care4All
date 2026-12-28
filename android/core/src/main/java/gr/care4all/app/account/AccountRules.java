package gr.care4all.app.account;

import java.util.regex.Pattern;

/**
 * Οι έλεγχοι των στοιχείων ενός λογαριασμού. Απλή Java, ώστε να τους εφαρμόζουν με τον ίδιο τρόπο η
 * οθόνη, για άμεση απάντηση στον χρήστη, και ο server, που δεν εμπιστεύεται την οθόνη.
 */
public final class AccountRules {

    public static final int MIN_PASSWORD_LENGTH = 8;
    private static final int MAX_NAME_LENGTH = 80;

    /** Τουλάχιστον δύο λέξεις από γράμματα. Επιτρέπονται παύλα, τελεία και απόστροφος μέσα τους. */
    private static final Pattern FULL_NAME =
            Pattern.compile("\\p{L}[\\p{L}.'’-]*( \\p{L}[\\p{L}.'’-]*)+");
    /** Απλός έλεγχος μορφής. Αν η διεύθυνση υπάρχει πραγματικά, το δείχνει μόνο ένα μήνυμα εκεί. */
    private static final Pattern EMAIL = Pattern.compile("[^\\s@]+@[^\\s@.]+(\\.[^\\s@.]+)+");
    private static final Pattern GREEK_PHONE = Pattern.compile("\\+30[26]\\d{9}");
    private static final Pattern FOREIGN_PHONE = Pattern.compile("\\+[1-9]\\d{7,14}");

    private AccountRules() {
    }

    /** Αφαιρεί τα περιττά κενά στην αρχή, στο τέλος και ανάμεσα στις λέξεις. */
    public static String cleanName(String text) {
        return text.trim().replaceAll("\\s+", " ");
    }

    /**
     * Φέρνει το τηλέφωνο στη διεθνή μορφή, π.χ. «694 123 4567» -> «+306941234567». Επιστρέφει κενό
     * κείμενο αν δεν δόθηκε τηλέφωνο.
     */
    public static String cleanPhone(String text) {
        String digits = text.replaceAll("[\\s().-]", "");
        if (digits.startsWith("00")) {
            return "+" + digits.substring(2);
        }
        boolean withoutCountry = digits.length() == 10 && !digits.startsWith("+");
        return withoutCountry ? "+30" + digits : digits;
    }

    public static boolean isFullName(String cleanName) {
        return cleanName.length() <= MAX_NAME_LENGTH && FULL_NAME.matcher(cleanName).matches();
    }

    public static boolean isEmail(String text) {
        return EMAIL.matcher(text).matches();
    }

    /** Ελληνικό κινητό ή σταθερό, ή οποιοδήποτε τηλέφωνο άλλης χώρας με τον κωδικό της. */
    public static boolean isPhone(String cleanPhone) {
        return cleanPhone.startsWith("+30")
                ? GREEK_PHONE.matcher(cleanPhone).matches()
                : FOREIGN_PHONE.matcher(cleanPhone).matches();
    }

    /** Μετρά μόνο το μήκος: μια μεγάλη φράση είναι πιο ασφαλής από μια μικρή λέξη με σύμβολα. */
    public static boolean isPassword(String text) {
        return text.length() >= MIN_PASSWORD_LENGTH && !text.trim().isEmpty();
    }
}
