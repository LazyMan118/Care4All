package gr.care4all.app.ui.profile;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import gr.care4all.app.account.AccountError;
import gr.care4all.app.account.ProfileForm;
import gr.care4all.app.catalog.CatalogChoice;
import gr.care4all.app.data.model.AppTheme;
import gr.care4all.app.data.model.User;
import gr.care4all.app.data.repository.AccountRepository;
import gr.care4all.app.data.repository.RepositoryProvider;
import gr.care4all.app.data.repository.SettingsRepository;

/** Ποιος χρησιμοποιεί την εφαρμογή και τι έχει ρυθμίσει. */
public class ProfileViewModel extends ViewModel {

    private final AccountRepository accounts = RepositoryProvider.getAccountRepository();
    private final SettingsRepository settings = RepositoryProvider.getSettingsRepository();
    private final LiveData<User> user = RepositoryProvider.getSessionRepository().getUser();
    private final MutableLiveData<Boolean> savingOffers = new MutableLiveData<>(false);
    private final MutableLiveData<AccountError> offersError = new MutableLiveData<>();

    LiveData<User> getUser() {
        return user;
    }

    void signOut() {
        accounts.signOut();
    }

    // ----- Συγκατάθεση για προσφορές: ανήκει στον λογαριασμό και όχι στο κινητό -----

    LiveData<Boolean> isSavingOffers() {
        return savingOffers;
    }

    /** Γιατί δεν αποθηκεύτηκε η τελευταία αλλαγή ή null. */
    LiveData<AccountError> getOffersError() {
        return offersError;
    }

    void clearOffersError() {
        offersError.setValue(null);
    }

    void setOffersAccepted(boolean accepted) {
        savingOffers.setValue(true);
        accounts.updateProfile(ProfileForm.of(user.getValue()).withOffersAccepted(accepted),
                error -> {
                    savingOffers.setValue(false);
                    offersError.setValue(error);
                });
    }

    // ----- Ρυθμίσεις του κινητού -----

    AppTheme getTheme() {
        return settings.getTheme();
    }

    void setTheme(AppTheme theme) {
        settings.setTheme(theme);
    }

    LiveData<Boolean> getRemindersEnabled() {
        return settings.getRemindersEnabled();
    }

    boolean areRemindersEnabled() {
        return settings.areRemindersEnabled();
    }

    void setRemindersEnabled(boolean enabled) {
        settings.setRemindersEnabled(enabled);
    }

    LiveData<Integer> getDefaultRadiusKm() {
        return settings.getDefaultRadiusKm();
    }

    void setDefaultRadiusKm(int kilometers) {
        settings.setDefaultRadiusKm(kilometers);
    }

    /** Μόνο για την έκδοση demo. */
    LiveData<CatalogChoice> getCatalogChoice() {
        return settings.getCatalogChoice();
    }

    void setCatalogChoice(CatalogChoice choice) {
        settings.setCatalogChoice(choice);
    }
}
