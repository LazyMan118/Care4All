package gr.care4all.app.ui.profile;

import android.content.Intent;
import android.os.Bundle;
import android.provider.Settings;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;

import androidx.activity.EdgeToEdge;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;

import com.google.android.material.snackbar.Snackbar;

import java.util.ArrayList;
import java.util.List;

import gr.care4all.app.R;
import gr.care4all.app.account.AccountError;
import gr.care4all.app.booking.ReminderRules;
import gr.care4all.app.catalog.CatalogChoice;
import gr.care4all.app.data.model.AppTheme;
import gr.care4all.app.data.model.User;
import gr.care4all.app.data.repository.RepositoryProvider;
import gr.care4all.app.databinding.ActivityProfileBinding;
import gr.care4all.app.notifications.BookingNotifications;
import gr.care4all.app.ui.account.AccountTexts;
import gr.care4all.app.ui.account.ChangePasswordActivity;
import gr.care4all.app.ui.account.EditProfileActivity;
import gr.care4all.app.ui.account.SignInActivity;
import gr.care4all.app.ui.common.BottomNavigation;
import gr.care4all.app.ui.common.Formatters;
import gr.care4all.app.ui.common.LargeText;
import gr.care4all.app.ui.common.ScreenInsets;
import gr.care4all.app.ui.common.ThemeMode;
import gr.care4all.app.ui.credits.CreditsActivity;
import gr.care4all.app.ui.home.HomeActivity;

/** C17: ο λογαριασμός του χρήστη και οι ρυθμίσεις του κινητού. */
public class ProfileActivity extends AppCompatActivity {

    private ActivityProfileBinding binding;
    private ProfileViewModel viewModel;

    private final ActivityResultLauncher<String> permissionLauncher = registerForActivityResult(
            new ActivityResultContracts.RequestPermission(), granted -> showReminderDetail());

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        binding = ActivityProfileBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        ScreenInsets.apply(binding.getRoot(), null);

        viewModel = new ViewModelProvider(this).get(ProfileViewModel.class);

        binding.toolbar.setNavigationOnClickListener(
                view -> getOnBackPressedDispatcher().onBackPressed());
        BottomNavigation.setUp(this, binding.bottomNavigation, R.id.nav_profile, () -> { });
        LargeText.stackIfNeeded(binding.themeGroup);
        LargeText.stackIfNeeded(binding.catalogGroup);
        setUpAccount();
        setUpSettings();
        setUpCatalog();
        binding.creditsButton.setOnClickListener(
                view -> startActivity(new Intent(this, CreditsActivity.class)));
        viewModel.getDefaultRadiusKm().observe(this, this::showDefaultRadius);
        viewModel.getRemindersEnabled().observe(this, enabled -> {
            binding.remindersSwitch.setChecked(enabled);
            showReminderDetail();
        });
    }

    /** Ο χρήστης μπορεί να γυρίζει από τις ρυθμίσεις του Android, όπου άλλαξε την άδεια. */
    @Override
    protected void onStart() {
        super.onStart();
        showReminderDetail();
    }

    private void setUpSettings() {
        binding.themeSystem.setOnClickListener(view -> chooseTheme(AppTheme.SYSTEM));
        binding.themeLight.setOnClickListener(view -> chooseTheme(AppTheme.LIGHT));
        binding.themeDark.setOnClickListener(view -> chooseTheme(AppTheme.DARK));
        showTheme(viewModel.getTheme());
        binding.remindersSwitch.setOnCheckedChangeListener(
                (button, checked) -> changeReminders(checked));
        binding.notificationSettingsButton.setOnClickListener(view -> openNotificationSettings());

        List<String> labels = new ArrayList<>();
        for (int kilometers : getResources().getIntArray(R.array.radius_options_km)) {
            labels.add(Formatters.distance(kilometers * 1000));
        }
        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                this, R.layout.item_spinner, labels);
        adapter.setDropDownViewResource(R.layout.item_spinner_option);
        binding.radiusSpinner.setAdapter(adapter);
        binding.radiusSpinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                viewModel.setDefaultRadiusKm(
                        getResources().getIntArray(R.array.radius_options_km)[position]);
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });
    }

    private void changeReminders(boolean enabled) {
        if (enabled == viewModel.areRemindersEnabled()) {
            // Ο διακόπτης πήρε απλώς την αποθηκευμένη τιμή, δεν τον άγγιξε ο χρήστης.
            return;
        }
        viewModel.setRemindersEnabled(enabled);
        if (enabled && !BookingNotifications.checkPermission(this)) {
            BookingNotifications.askForPermission(permissionLauncher);
        }
    }

    /** Αν το Android εμποδίζει τις ειδοποιήσεις, ο διακόπτης μόνος του δεν αρκεί. */
    private void showReminderDetail() {
        boolean blocked = viewModel.areRemindersEnabled()
                && !BookingNotifications.checkPermission(this);
        binding.remindersDetail.setText(blocked ? getString(R.string.settings_reminders_blocked)
                : getString(R.string.settings_reminders_detail, ReminderRules.HOURS_BEFORE));
        binding.notificationSettingsButton.setVisibility(blocked ? View.VISIBLE : View.GONE);
    }

    private void openNotificationSettings() {
        startActivity(new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                .putExtra(Settings.EXTRA_APP_PACKAGE, getPackageName()));
    }

    /** Αποθηκεύεται για τις επόμενες εκκινήσεις και εφαρμόζεται αμέσως. */
    private void chooseTheme(AppTheme theme) {
        viewModel.setTheme(theme);
        ThemeMode.apply(theme);
    }

    private void showTheme(AppTheme theme) {
        switch (theme) {
            case LIGHT:
                binding.themeGroup.check(R.id.themeLight);
                break;
            case DARK:
                binding.themeGroup.check(R.id.themeDark);
                break;
            case SYSTEM:
            default:
                binding.themeGroup.check(R.id.themeSystem);
                break;
        }
    }

    private void showDefaultRadius(int kilometers) {
        int[] options = getResources().getIntArray(R.array.radius_options_km);
        for (int position = 0; position < options.length; position++) {
            if (options[position] == kilometers) {
                binding.radiusSpinner.setSelection(position);
            }
        }
    }

    /** Στην έκδοση online ο κατάλογος έρχεται από τον server, άρα δεν υπάρχει τίποτα να αλλάξει. */
    private void setUpCatalog() {
        if (!RepositoryProvider.isDemo()) {
            return;
        }
        binding.catalogSection.setVisibility(View.VISIBLE);
        binding.catalogPatras.setOnClickListener(
                view -> viewModel.setCatalogChoice(CatalogChoice.PATRAS));
        binding.catalogBasic.setOnClickListener(
                view -> viewModel.setCatalogChoice(CatalogChoice.BASIC));
        viewModel.getCatalogChoice().observe(this, choice -> binding.catalogGroup.check(
                choice == CatalogChoice.PATRAS ? R.id.catalogPatras : R.id.catalogBasic));
    }

    // ----- Λογαριασμός -----

    private void setUpAccount() {
        binding.signInButton.setOnClickListener(
                view -> startActivity(SignInActivity.createIntent(this)));
        binding.editButton.setOnClickListener(
                view -> startActivity(new Intent(this, EditProfileActivity.class)));
        binding.offersSwitch.setOnCheckedChangeListener(
                (button, checked) -> changeOffers(checked));
        // Στην επίδειξη δεν υπάρχουν κωδικοί.
        binding.changePasswordButton.setVisibility(
                RepositoryProvider.isDemo() ? View.GONE : View.VISIBLE);
        binding.changePasswordButton.setOnClickListener(
                view -> startActivity(new Intent(this, ChangePasswordActivity.class)));
        binding.signOutButton.setOnClickListener(view -> signOut());

        viewModel.getUser().observe(this, this::showUser);
        viewModel.isSavingOffers().observe(this,
                saving -> binding.offersSwitch.setEnabled(!saving));
        viewModel.getOffersError().observe(this, this::showOffersError);
    }

    private void showUser(User user) {
        boolean guest = user == null;
        String name = guest ? getString(R.string.profile_guest) : user.getName();
        binding.initialsText.setText(Formatters.initials(name));
        binding.userName.setText(name);
        binding.userEmail.setText(guest
                ? getString(R.string.profile_guest_detail) : user.getEmail());
        binding.signInButton.setVisibility(guest ? View.VISIBLE : View.GONE);
        binding.editButton.setVisibility(guest ? View.GONE : View.VISIBLE);
        binding.accountSection.setVisibility(guest ? View.GONE : View.VISIBLE);
        binding.offersRow.setVisibility(guest ? View.GONE : View.VISIBLE);
        binding.offersSwitch.setChecked(!guest && user.hasAcceptedOffers());
    }

    private void changeOffers(boolean accepted) {
        User user = viewModel.getUser().getValue();
        // Ο διακόπτης ειδοποιεί και όταν πήρε απλώς την αποθηκευμένη τιμή.
        if (user != null && user.hasAcceptedOffers() != accepted) {
            viewModel.setOffersAccepted(accepted);
        }
    }

    /** Αν η αλλαγή δεν αποθηκεύτηκε, ο διακόπτης γυρίζει σε αυτό που πράγματι ισχύει. */
    private void showOffersError(AccountError error) {
        if (error == null) {
            return;
        }
        viewModel.clearOffersError();
        User user = viewModel.getUser().getValue();
        showUser(user);
        if (user == null) {
            // Έληξε η σύνδεση. Το λέει ήδη η εφαρμογή με Toast.
            return;
        }
        Snackbar.make(binding.getRoot(), AccountTexts.error(error), Snackbar.LENGTH_LONG)
                .setAnchorView(binding.bottomNavigation)
                .show();
    }

    /** Ο επόμενος χρήστης δεν πρέπει να βρει με το Back οθόνες του προηγούμενου. */
    private void signOut() {
        viewModel.signOut();
        startActivity(HomeActivity.createFreshIntent(this));
    }
}
