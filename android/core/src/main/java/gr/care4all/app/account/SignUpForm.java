package gr.care4all.app.account;

import java.util.Set;

/** Η φόρμα της εγγραφής (C03). Ο κωδικός μένει μόνο στη μνήμη, μέχρι να σταλεί στην ταυτοποίηση. */
public class SignUpForm {

    private final String email;
    private final String password;
    private final ProfileForm profile;

    public SignUpForm(String email, String password, ProfileForm profile) {
        this.email = email.trim();
        this.password = password;
        this.profile = profile;
    }

    public Set<AccountField> findInvalidFields() {
        Set<AccountField> invalid = profile.findInvalidFields();
        if (!AccountRules.isEmail(email)) {
            invalid.add(AccountField.EMAIL);
        }
        if (!AccountRules.isPassword(password)) {
            invalid.add(AccountField.PASSWORD);
        }
        return invalid;
    }

    public String getEmail() {
        return email;
    }

    public String getPassword() {
        return password;
    }

    public ProfileForm getProfile() {
        return profile;
    }
}
