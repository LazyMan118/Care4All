package gr.care4all.app.ui.account;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;

import androidx.activity.EdgeToEdge;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import gr.care4all.app.R;
import gr.care4all.app.account.AccountRules;
import gr.care4all.app.data.model.User;
import gr.care4all.app.data.repository.RepositoryProvider;
import gr.care4all.app.databinding.ActivitySignInBinding;
import gr.care4all.app.databinding.ItemDemoUserBinding;
import gr.care4all.app.ui.common.Formatters;
import gr.care4all.app.ui.common.Photos;
import gr.care4all.app.ui.common.ScreenInsets;

/**
 * C02: σύνδεση. Όποια οθόνη τη χρειάζεται την ανοίγει για αποτέλεσμα και παίρνει RESULT_OK αν ο
 * χρήστης συνδέθηκε. Από κάτω η προηγούμενη οθόνη έχει μείνει όπως ήταν.
 */
public class SignInActivity extends AppCompatActivity {

    private ActivitySignInBinding binding;
    private SignInViewModel viewModel;

    /** Όποιος έκανε εγγραφή είναι ήδη συνδεδεμένος, άρα τελείωσε και αυτή η οθόνη. */
    private final ActivityResultLauncher<Intent> signUpLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(), result -> {
                if (result.getResultCode() == RESULT_OK) {
                    closeSignedIn();
                }
            });

    public static Intent createIntent(Context context) {
        return new Intent(context, SignInActivity.class);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        binding = ActivitySignInBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        ScreenInsets.apply(binding.getRoot(), null);

        viewModel = new ViewModelProvider(this).get(SignInViewModel.class);

        Photos.showLarge(binding.headerPhoto, "hair_curlers");
        binding.backButton.setOnClickListener(
                view -> getOnBackPressedDispatcher().onBackPressed());
        binding.guestButton.setOnClickListener(view -> finish());
        if (RepositoryProvider.isDemo()) {
            setUpDemoUsers();
        } else {
            setUpForm();
        }
    }

    private void closeSignedIn() {
        setResult(RESULT_OK);
        finish();
    }

    // ----- Έκδοση demo -----

    private void setUpDemoUsers() {
        binding.demoSection.setVisibility(View.VISIBLE);
        viewModel.getDemoUsers().observe(this, users -> {
            binding.demoUsers.removeAllViews();
            for (User user : users) {
                addDemoUser(user);
            }
        });
    }

    private void addDemoUser(User user) {
        ItemDemoUserBinding card = ItemDemoUserBinding.inflate(
                getLayoutInflater(), binding.demoUsers, true);
        card.initialsText.setText(Formatters.initials(user.getName()));
        card.nameText.setText(user.getName());
        card.roleText.setText(user.isOwner()
                ? R.string.sign_in_demo_owner : R.string.sign_in_demo_customer);
        card.getRoot().setOnClickListener(view -> {
            viewModel.signInAsDemo(user);
            closeSignedIn();
        });
    }

    // ----- Έκδοση online -----

    private void setUpForm() {
        binding.formSection.setVisibility(View.VISIBLE);
        binding.signInButton.setOnClickListener(view -> signIn());
        binding.passwordInput.setOnEditorActionListener((view, action, event) -> {
            signIn();
            return false;
        });
        binding.forgotButton.setOnClickListener(view -> sendPasswordReset());
        binding.signUpButton.setOnClickListener(
                view -> signUpLauncher.launch(new Intent(this, SignUpActivity.class)));

        viewModel.isSubmitting().observe(this, this::showSubmitting);
        viewModel.getError().observe(this,
                error -> AccountTexts.showError(binding.errorText, error));
        viewModel.isCompleted().observe(this, completed -> {
            if (completed) {
                closeSignedIn();
            }
        });
        viewModel.getResetEmail().observe(this, this::showResetSent);
    }

    private void signIn() {
        boolean emailOk = checkEmail();
        boolean passwordOk = !getPassword().isEmpty();
        AccountTexts.showFieldError(
                binding.passwordField, !passwordOk, R.string.account_missing_password);
        if (emailOk && passwordOk) {
            viewModel.signIn(getEmail(), getPassword());
        }
    }

    /** Χρησιμοποιεί το email που έχει ήδη γραφτεί στη φόρμα. */
    private void sendPasswordReset() {
        AccountTexts.showFieldError(binding.passwordField, false, 0);
        if (checkEmail()) {
            viewModel.sendPasswordReset(getEmail());
        }
    }

    private boolean checkEmail() {
        boolean valid = AccountRules.isEmail(getEmail());
        AccountTexts.showFieldError(binding.emailField, !valid, R.string.account_invalid_email);
        return valid;
    }

    private String getEmail() {
        return binding.emailInput.getText().toString().trim();
    }

    private String getPassword() {
        return binding.passwordInput.getText().toString();
    }

    private void showSubmitting(boolean submitting) {
        binding.progress.setVisibility(submitting ? View.VISIBLE : View.INVISIBLE);
        binding.signInButton.setEnabled(!submitting);
        binding.forgotButton.setEnabled(!submitting);
        binding.signUpButton.setEnabled(!submitting);
    }

    private void showResetSent(String email) {
        if (email == null) {
            return;
        }
        viewModel.clearResetEmail();
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.reset_title)
                .setMessage(getString(R.string.reset_sent, email))
                .setPositiveButton(R.string.action_ok, null)
                .show();
    }
}
