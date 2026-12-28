package gr.care4all.app.ui.account;

import androidx.lifecycle.LiveData;

import gr.care4all.app.account.ProfileForm;
import gr.care4all.app.data.model.User;
import gr.care4all.app.data.repository.RepositoryProvider;

/** Τα στοιχεία που μπορεί να αλλάξει μόνος του ο χρήστης. */
public class EditProfileViewModel extends AccountFormViewModel {

    private final LiveData<User> user = RepositoryProvider.getSessionRepository().getUser();

    LiveData<User> getUser() {
        return user;
    }

    void save(ProfileForm form) {
        if (begin()) {
            accounts.updateProfile(form, this::finish);
        }
    }
}
