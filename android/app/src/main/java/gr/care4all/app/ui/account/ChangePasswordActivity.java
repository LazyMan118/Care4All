package gr.care4all.app.ui.account;

import android.os.Bundle;
import android.view.View;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;

import gr.care4all.app.R;
import gr.care4all.app.account.AccountError;
import gr.care4all.app.account.AccountRules;
import gr.care4all.app.databinding.ActivityChangePasswordBinding;
import gr.care4all.app.ui.common.ScreenInsets;

/** Αλλαγή κωδικού, από τη C17. Υπάρχει μόνο στην έκδοση online. */
public class ChangePasswordActivity extends AppCompatActivity {

    private ActivityChangePasswordBinding binding;
    private ChangePasswordViewModel viewModel;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        binding = ActivityChangePasswordBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        ScreenInsets.apply(binding.getRoot(), null);

        viewModel = new ViewModelProvider(this).get(ChangePasswordViewModel.class);

        binding.toolbar.setNavigationOnClickListener(
                view -> getOnBackPressedDispatcher().onBackPressed());
        binding.saveButton.setOnClickListener(view -> save());

        viewModel.isSubmitting().observe(this, submitting -> {
            binding.progress.setVisibility(submitting ? View.VISIBLE : View.INVISIBLE);
            binding.saveButton.setEnabled(!submitting);
        });
        viewModel.getError().observe(this, this::showError);
        viewModel.isCompleted().observe(this, completed -> {
            if (completed) {
                Toast.makeText(this, R.string.change_password_done, Toast.LENGTH_LONG).show();
                finish();
            }
        });
    }

    private void save() {
        String current = binding.currentPasswordInput.getText().toString();
        String next = binding.newPasswordInput.getText().toString();
        boolean nextOk = AccountRules.isPassword(next);
        AccountTexts.showFieldError(binding.currentPasswordField,
                current.isEmpty(), R.string.account_missing_password);
        AccountTexts.showFieldError(binding.newPasswordField,
                !nextOk, R.string.account_invalid_password);
        if (!current.isEmpty() && nextOk) {
            viewModel.change(current, next);
        }
    }

    /** Εδώ το email είναι γνωστό, άρα το λάθος μπορεί να είναι μόνο στον τωρινό κωδικό. */
    private void showError(AccountError error) {
        if (error == AccountError.SESSION_EXPIRED) {
            finish();
        } else if (error == AccountError.WRONG_CREDENTIALS) {
            AccountTexts.showError(binding.errorText, null);
            AccountTexts.showFieldError(binding.currentPasswordField,
                    true, R.string.change_password_wrong_current);
        } else {
            AccountTexts.showError(binding.errorText, error);
        }
    }
}
