package gr.care4all.app.data.model;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/**
 * Κατηγορίες υπηρεσιών (πίνακας CATEGORIES), με τη σειρά που εμφανίζονται. Το κείμενό τους
 * βρίσκεται στο strings.xml.
 */
public enum ServiceCategory {
    BARBER,
    HAIR,
    NAILS,
    FACE,
    BROWS,
    HAIR_REMOVAL,
    MAKEUP,
    MASSAGE,
    TATTOO;

    /** Όσες έχουν τουλάχιστον μία υπηρεσία, με την ίδια σειρά. Οι άδειες δεν εμφανίζονται. */
    public static List<ServiceCategory> usedBy(List<Service> services) {
        Set<ServiceCategory> used = EnumSet.noneOf(ServiceCategory.class);
        for (Service service : services) {
            used.addAll(service.getCategories());
        }
        return new ArrayList<>(used);
    }
}
