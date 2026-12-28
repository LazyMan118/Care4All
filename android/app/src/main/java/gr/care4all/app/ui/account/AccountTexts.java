package gr.care4all.app.ui.account;

import android.view.View;
import android.widget.TextView;

import androidx.annotation.StringRes;

import com.google.android.material.textfield.TextInputLayout;

import gr.care4all.app.R;
import gr.care4all.app.account.AccountError;

/** Τα μηνύματα των φορμών του λογαριασμού. */
public final class AccountTexts {

    private AccountTexts() {
    }

    @StringRes
    public static int error(AccountError error) {
        switch (error) {
            case WRONG_CREDENTIALS:
                return R.string.account_error_wrong_credentials;
            case EMAIL_IN_USE:
                return R.string.account_error_email_in_use;
            case INCOMPLETE_SIGN_UP:
                return R.string.account_error_incomplete_sign_up;
            case INVALID_DATA:
                return R.string.account_error_invalid_data;
            case ACCOUNT_DISABLED:
                return R.string.account_error_disabled;
            case TOO_MANY_ATTEMPTS:
                return R.string.account_error_too_many_attempts;
            case NO_CONNECTION:
                return R.string.account_error_no_connection;
            case SESSION_EXPIRED:
                return R.string.account_error_session_expired;
            case UNKNOWN:
            default:
                return R.string.account_error_unknown;
        }
    }

    /** Δείχνει το σφάλμα πάνω από το κουμπί ή κρύβει τον χώρο του αν δεν υπάρχει. */
    static void showError(TextView view, AccountError error) {
        view.setVisibility(error == null ? View.GONE : View.VISIBLE);
        if (error != null) {
            view.setText(error(error));
        }
    }

    /** Το μήνυμα κάτω από ένα πεδίο. Με null το πεδίο γυρίζει στην κανονική του εμφάνιση. */
    static void showFieldError(TextInputLayout field, boolean invalid, @StringRes int message) {
        field.setError(invalid ? field.getContext().getString(message) : null);
    }
}
