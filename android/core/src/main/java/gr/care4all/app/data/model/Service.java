package gr.care4all.app.data.model;

import java.util.EnumSet;
import java.util.Set;

/**
 * Μία υπηρεσία του κοινού καταλόγου (πίνακας SERVICES).
 * Δεν έχει τιμή, γιατί κάθε κατάστημα ορίζει τη δική του. Δες {@link BranchService}.
 */
public class Service {

    private final int id;
    private final String name;
    /** Σύντομη μορφή για τις συνόψεις, π.χ. «Κούρεμα» αντί για «Ανδρικό κούρεμα». */
    private final String shortName;
    private final String description;
    /** Μια υπηρεσία μπορεί να ανήκει σε πολλές κατηγορίες (πίνακας SERVICE_CATEGORIES). */
    private final Set<ServiceCategory> categories;

    public Service(int id, String name, String shortName, String description,
                   ServiceCategory firstCategory, ServiceCategory... otherCategories) {
        this(id, name, shortName, description, EnumSet.of(firstCategory, otherCategories));
    }

    public Service(int id, String name, String shortName, String description,
                   Set<ServiceCategory> categories) {
        this.id = id;
        this.name = name;
        this.shortName = shortName;
        this.description = description;
        this.categories = categories;
    }

    public int getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getShortName() {
        return shortName;
    }

    public String getDescription() {
        return description;
    }

    public Set<ServiceCategory> getCategories() {
        return categories;
    }

    public boolean belongsTo(ServiceCategory category) {
        return categories.contains(category);
    }
}
