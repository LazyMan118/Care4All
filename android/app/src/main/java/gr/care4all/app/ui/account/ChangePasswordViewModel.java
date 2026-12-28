package gr.care4all.app.ui.account;

/** Αλλαγή κωδικού. Χρειάζεται και ο τωρινός, για να μην αρκεί ένα ξεκλείδωτο κινητό. */
public class ChangePasswordViewModel extends AccountFormViewModel {

    void change(String currentPassword, String newPassword) {
        if (begin()) {
            accounts.changePassword(currentPassword, newPassword, this::finish);
        }
    }
}
