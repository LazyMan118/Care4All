package gr.care4all.app.data.repository;

import gr.care4all.app.account.AccountError;
import gr.care4all.app.account.FavoriteJson;

/**
 * Τα αγαπημένα της έκδοσης online. Η αλλαγή στέλνεται μόνο στον server. Στη Room, άρα και στην
 * καρδιά της οθόνης, επιστρέφει μέσω του {@link FirestoreSync}, σε όλα τα κινητά του χρήστη.
 */
class OnlineFavoriteRepository extends FavoriteRepository {

    private final ServerActions actions;

    OnlineFavoriteRepository(Device device, ServerActions actions) {
        super(device.database.favoriteDao(), device.session, device.clock, device.diskExecutor);
        this.actions = actions;
    }

    @Override
    protected void change(int userId, int branchId, boolean favorite) {
        actions.run(server -> server.post(
                "/favorites", FavoriteJson.writeChange(branchId, favorite)),
                answer -> { },
                e -> {
                    // Για τη λήξη της σύνδεσης ειδοποιεί ήδη το SessionRepository.
                    if (AccountErrors.from(e) != AccountError.SESSION_EXPIRED) {
                        reportFailure();
                    }
                });
    }
}
