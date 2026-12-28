package gr.care4all.app.ui.account;

import android.os.Bundle;
import android.view.View;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;

import java.util.Set;

import gr.care4all.app.R;
import gr.care4all.app.account.AccountField;
import gr.care4all.app.account.ProfileForm;
import gr.care4all.app.data.model.User;
import gr.care4all.app.databinding.ActivityEditProfileBinding;
import gr.care4all.app.ui.common.ScreenInsets;

/** Αλλαγή ονόματος και τηλεφώνου, από το μολύβι της C17. */
public class EditProfileActivity extends AppCompatActivity {

    private static final String STATE_FILLED = "filled";

    private ActivityEditProfileBinding binding;
    private EditProfileViewModel viewModel;
    /** Αν γέμισαν ήδη τα πεδία. Μετά δεν τα αγγίζουμε, για να μη σβηστεί ό,τι γράφει ο χρήστης. */
    private boolean filled;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        binding = ActivityEditProfileBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        ScreenInsets.apply(binding.getRoot(), null);
        filled = savedInstanceState != null && savedInstanceState.getBoolean(STATE_FILLED);

        viewModel = new ViewModelProvider(this).get(EditProfileViewModel.class);

        binding.toolbar.setNavigationOnClickListener(
                view -> getOnBackPressedDispatcher().onBackPressed());
        binding.saveButton.setOnClickListener(view -> save());

        viewModel.getUser().observe(this, this::showUser);
        viewModel.isSubmitting().observe(this, submitting -> {
            binding.progress.setVisibility(submitting ? View.VISIBLE : View.INVISIBLE);
            binding.saveButton.setEnabled(!submitting);
        });
        viewModel.getError().observe(this,
                error -> AccountTexts.showError(binding.errorText, error));
        viewModel.isCompleted().observe(this, completed -> {
            if (completed) {
                finish();
            }
        });
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putBoolean(STATE_FILLED, filled);
    }

    private void showUser(User user) {
        if (user == null) {
            finish();
            return;
        }
        binding.emailText.setText(user.getEmail());
        if (!filled) {
            binding.nameInput.setText(user.getName());
            binding.phoneInput.setText(user.getPhone());
            filled = true;
        }
    }

    private void save() {
        User user = viewModel.getUser().getValue();
        if (user == null) {
            return;
        }
        ProfileForm form = new ProfileForm(binding.nameInput.getText().toString(),
                binding.phoneInput.getText().toString(), user.hasAcceptedOffers());
        Set<AccountField> invalid = form.findInvalidFields();
        AccountTexts.showFieldError(binding.nameField,
                invalid.contains(AccountField.NAME), R.string.account_invalid_name);
        AccountTexts.showFieldError(binding.phoneField,
                invalid.contains(AccountField.PHONE), R.string.account_invalid_phone);
        if (invalid.isEmpty()) {
            viewModel.save(form);
        }
    }
}
