package gr.care4all.app.data.repository;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

/** Τα repositories της επίδειξης. Κανένα δεν χρησιμοποιεί το δίκτυο. */
final class DemoBackend implements Backend {

    private final DemoAccountRepository accounts;
    private final LocalBranchRepository branches;
    private final LocalBookingRepository bookings;
    private final FavoriteRepository favorites;
    private final ReviewRepository reviews;

    DemoBackend(Device device, SettingsRepository settings) {
        accounts = new DemoAccountRepository(device.database.userDao(), device.session,
                device.clock, device.diskExecutor, device.mainExecutor);
        branches = new LocalBranchRepository(device.database,
                device.clock, device.diskExecutor, device.mainExecutor);
        bookings = new LocalBookingRepository(device.database, branches,
                device.clock, device.diskExecutor, device.mainExecutor);
        favorites = new FavoriteRepository(device.database.favoriteDao(), device.session,
                device.clock, device.diskExecutor);
        reviews = new LocalReviewRepository(device.database, device.photoStore, device.session,
                device.clock, device.diskExecutor, device.mainExecutor);
        accounts.prepareUsers();
        // Ανοίγει τον κατάλογο τώρα και ξανά κάθε φορά που ο χρήστης διαλέγει άλλον στο προφίλ.
        settings.getCatalogChoice().observeForever(branches::open);
    }

    @Override
    public boolean isDemo() {
        return true;
    }

    @Override
    public AccountRepository getAccountRepository() {
        return accounts;
    }

    @Override
    public BranchRepository getBranchRepository() {
        return branches;
    }

    @Override
    public BookingRepository getBookingRepository() {
        return bookings;
    }

    @Override
    public FavoriteRepository getFavoriteRepository() {
        return favorites;
    }

    @Override
    public ReviewRepository getReviewRepository() {
        return reviews;
    }

    /** Δεν υπάρχει άλλη βάση για να διαφέρει η τοπική από αυτήν. */
    @Override
    public LiveData<SyncStatus> getSyncStatus() {
        return new MutableLiveData<>(new SyncStatus(SyncStatus.State.UP_TO_DATE, null));
    }
}
