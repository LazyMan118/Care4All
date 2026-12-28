package gr.care4all.app.account;

import java.util.EnumSet;
import java.util.Set;

import gr.care4all.app.data.model.User;

/** Τα στοιχεία που συμπληρώνει ο χρήστης στην εγγραφή και στην επεξεργασία του προφίλ του. */
public class ProfileForm {

    private final String fullName;
    private final String phone;
    private final boolean offersAccepted;

    public ProfileForm(String fullName, String phone, boolean offersAccepted) {
        this.fullName = AccountRules.cleanName(fullName);
        this.phone = AccountRules.cleanPhone(phone);
        this.offersAccepted = offersAccepted;
    }

    /** Η φόρμα με όσα έχει ήδη δηλώσει ο χρήστης. */
    public static ProfileForm of(User user) {
        return new ProfileForm(user.getName(), user.getPhone() == null ? "" : user.getPhone(),
                user.hasAcceptedOffers());
    }

    public ProfileForm withOffersAccepted(boolean accepted) {
        return new ProfileForm(fullName, phone, accepted);
    }

    public Set<AccountField> findInvalidFields() {
        Set<AccountField> invalid = EnumSet.noneOf(AccountField.class);
        if (!AccountRules.isFullName(fullName)) {
            invalid.add(AccountField.NAME);
        }
        if (!phone.isEmpty() && !AccountRules.isPhone(phone)) {
            invalid.add(AccountField.PHONE);
        }
        return invalid;
    }

    public String getFullName() {
        return fullName;
    }

    /** Η βάση έχει χωριστά όνομα και επώνυμο. Επώνυμο θεωρείται η τελευταία λέξη. */
    public String getFirstName() {
        int lastSpace = fullName.lastIndexOf(' ');
        return lastSpace < 0 ? fullName : fullName.substring(0, lastSpace);
    }

    public String getLastName() {
        return fullName.substring(fullName.lastIndexOf(' ') + 1);
    }

    /** Σε διεθνή μορφή ή null αν δεν δόθηκε. */
    public String getPhone() {
        return phone.isEmpty() ? null : phone;
    }

    public boolean hasAcceptedOffers() {
        return offersAccepted;
    }

    /** Ο ίδιος χρήστης με τα νέα στοιχεία. Id, email και επιχειρήσεις δεν αλλάζουν από φόρμα. */
    public User applyTo(User user) {
        return new User(user.getId(), getFirstName(), getLastName(), user.getEmail(), getPhone(),
                offersAccepted, user.getBusinessIds());
    }
}
