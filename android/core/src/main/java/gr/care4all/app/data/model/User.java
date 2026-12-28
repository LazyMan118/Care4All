package gr.care4all.app.data.model;

import java.util.Collections;
import java.util.Set;
import java.util.TreeSet;

/**
 * Ο χρήστης που έχει συνδεθεί (πίνακας USERS). Ο κωδικός πρόσβασης δεν υπάρχει εδώ ούτε σε κάποιον
 * πίνακα της εφαρμογής: τον γνωρίζει μόνο η υπηρεσία ταυτοποίησης.
 */
public class User {

    private final int id;
    private final String firstName;
    private final String lastName;
    private final String email;
    /** Προαιρετικό: null αν δεν το έχει δώσει. */
    private final String phone;
    private final boolean offersAccepted;
    /** Οι επιχειρήσεις που του ανήκουν (πίνακας BUSINESS_OWNERS). Κενό για τους πελάτες. */
    private final Set<Integer> businessIds;

    public User(int id, String firstName, String lastName, String email, String phone,
                boolean offersAccepted, Set<Integer> businessIds) {
        this.id = id;
        this.firstName = firstName;
        this.lastName = lastName;
        this.email = email;
        this.phone = phone;
        this.offersAccepted = offersAccepted;
        this.businessIds = Collections.unmodifiableSet(new TreeSet<>(businessIds));
    }

    public int getId() {
        return id;
    }

    public String getFirstName() {
        return firstName;
    }

    public String getLastName() {
        return lastName;
    }

    /** Το ονοματεπώνυμο όπως το δείχνουν οι οθόνες. */
    public String getName() {
        return (firstName + " " + lastName).trim();
    }

    public String getEmail() {
        return email;
    }

    public String getPhone() {
        return phone;
    }

    /** Αν έχει δεχτεί να λαμβάνει προσωπικές προσφορές. */
    public boolean hasAcceptedOffers() {
        return offersAccepted;
    }

    public Set<Integer> getBusinessIds() {
        return businessIds;
    }

    /** Οι οθόνες του καταστήματος υπάρχουν μόνο για όσους έχουν επιχείρηση. */
    public boolean isOwner() {
        return !businessIds.isEmpty();
    }

    public boolean ownsBusiness(int businessId) {
        return businessIds.contains(businessId);
    }
}
