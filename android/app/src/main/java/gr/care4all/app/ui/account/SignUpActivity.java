package gr.care4all.app.ui.account;

import android.os.Bundle;
import android.view.View;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;

import java.util.Set;

import gr.care4all.app.R;
import gr.care4all.app.account.AccountField;
import gr.care4all.app.account.ProfileForm;
import gr.care4all.app.account.SignUpForm;
import gr.care4all.app.databinding.ActivitySignUpBinding;
import gr.care4all.app.ui.common.ScreenInsets;

/**
 * C03: εγγραφή. Δημιουργεί μόνο λογαριασμούς πελατών. Ανοίγει από τη C02 και της επιστρέφει
 * RESULT_OK αν ο λογαριασμός δημιουργήθηκε.
 */
public class SignUpActivity extends AppCompatActivity {

    private ActivitySignUpBinding binding;
    private SignUpViewModel viewModel;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        binding = ActivitySignUpBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        ScreenInsets.apply(binding.getRoot(), null);

        viewModel = new ViewModelProvider(this).get(SignUpViewModel.class);

        binding.toolbar.setNavigationOnClickListener(
                view -> getOnBackPressedDispatcher().onBackPressed());
        binding.createButton.setOnClickListener(view -> signUp());
        binding.passwordInput.setOnEditorActionListener((view, action, event) -> {
            signUp();
            return false;
        });
        binding.haveAccountButton.setOnClickListener(view -> finish());

        viewModel.isSubmitting().observe(this, submitting -> {
            binding.progress.setVisibility(submitting ? View.VISIBLE : View.INVISIBLE);
            binding.createButton.setEnabled(!submitting);
        });
        viewModel.getError().observe(this,
                error -> AccountTexts.showError(binding.errorText, error));
        viewModel.isCompleted().observe(this, completed -> {
            if (completed) {
                setResult(RESULT_OK);
                finish();
            }
        });
    }

    /** Πρώτα όλα τα λάθη μαζί, το καθένα στο πεδίο του. Χωρίς λάθη στέλνεται το αίτημα. */
    private void signUp() {
        SignUpForm form = readForm();
        Set<AccountField> invalid = form.findInvalidFields();
        AccountTexts.showFieldError(binding.nameField,
                invalid.contains(AccountField.NAME), R.string.account_invalid_name);
        AccountTexts.showFieldError(binding.emailField,
                invalid.contains(AccountField.EMAIL), R.string.account_invalid_email);
        AccountTexts.showFieldError(binding.phoneField,
                invalid.contains(AccountField.PHONE), R.string.account_invalid_phone);
        AccountTexts.showFieldError(binding.passwordField,
                invalid.contains(AccountField.PASSWORD), R.string.account_invalid_password);
        if (invalid.isEmpty()) {
            viewModel.signUp(form);
        }
    }

    private SignUpForm readForm() {
        ProfileForm profile = new ProfileForm(
                binding.nameInput.getText().toString(),
                binding.phoneInput.getText().toString(),
                binding.offersCheck.isChecked());
        return new SignUpForm(binding.emailInput.getText().toString(),
                binding.passwordInput.getText().toString(), profile);
    }
}
