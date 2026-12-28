package gr.care4all.app.ui.account;

import gr.care4all.app.account.SignUpForm;

/** Η εγγραφή νέου πελάτη. */
public class SignUpViewModel extends AccountFormViewModel {

    /** Καλείται μόνο αφού η φόρμα περάσει τον έλεγχο. */
    void signUp(SignUpForm form) {
        if (begin()) {
            accounts.signUp(form, this::finish);
        }
    }
}
