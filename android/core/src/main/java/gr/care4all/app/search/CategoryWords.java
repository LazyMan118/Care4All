package gr.care4all.app.search;

import java.util.EnumMap;
import java.util.Map;

import gr.care4all.app.data.model.ServiceCategory;

/**
 * Με ποιες λέξεις ζητά κάποιος μια κατηγορία, στα ελληνικά και στα αγγλικά. Δεν εμφανίζονται ποτέ
 * στην οθόνη, γι' αυτό δεν βρίσκονται στο strings.xml. Ένα test ελέγχει ότι εδώ υπάρχουν και όλες
 * οι ονομασίες που βλέπει ο χρήστης.
 */
final class CategoryWords {

    private static final Map<ServiceCategory, CategoryWords> ALL =
            new EnumMap<>(ServiceCategory.class);

    static {
        ALL.put(ServiceCategory.BARBER, new CategoryWords(
                "", "κουρείο κουρεία κουρέας barber barbershop"));
        ALL.put(ServiceCategory.HAIR, new CategoryWords(
                "μαλλιά hair", "κομμωτήριο κομμωτήρια κομμωτής κομμώτρια hairdresser"));
        ALL.put(ServiceCategory.NAILS, new CategoryWords(
                "νύχια περιποίηση άκρων άκρα nails manicure pedicure", ""));
        ALL.put(ServiceCategory.FACE, new CategoryWords(
                "πρόσωπο αισθητική face facial skin", "αισθητικός"));
        ALL.put(ServiceCategory.BROWS, new CategoryWords(
                "φρύδια βλεφαρίδες eyebrows brows lashes", ""));
        ALL.put(ServiceCategory.HAIR_REMOVAL, new CategoryWords(
                "αποτρίχωση κερί waxing", ""));
        ALL.put(ServiceCategory.MAKEUP, new CategoryWords(
                "μακιγιάζ makeup", ""));
        ALL.put(ServiceCategory.MASSAGE, new CategoryWords(
                "μασάζ massage", "spa"));
        ALL.put(ServiceCategory.TATTOO, new CategoryWords(
                "τατουάζ τρύπημα tattoo piercing", ""));
    }

    /** Τι αφορά η κατηγορία, π.χ. «νύχια». Βρίσκει και υπηρεσίες και καταστήματα. */
    final String topic;
    /** Τι κατάστημα είναι, π.χ. «κουρείο». Όποιος το γράφει ψάχνει πού να πάει. */
    final String branchType;

    private CategoryWords(String topic, String branchType) {
        this.topic = topic;
        this.branchType = branchType;
    }

    static CategoryWords of(ServiceCategory category) {
        return ALL.get(category);
    }
}
