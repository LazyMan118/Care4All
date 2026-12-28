package gr.care4all.app.catalog;

import gr.care4all.app.data.model.ApprovalStatus;
import gr.care4all.app.data.model.Branch;
import gr.care4all.app.data.model.BranchService;

/** Τι χρειάζεται ένα κατάστημα για να φανεί στους πελάτες, όπως το ορίζει η αναφορά. */
public final class PublishRules {

    private PublishRules() {
    }

    /** Έγκριση της επιχείρησης, μία φωτογραφία και μία υπηρεσία με τιμή και διάρκεια. */
    public static boolean canBePublished(ApprovalStatus approval, Branch branch) {
        if (approval != ApprovalStatus.APPROVED || branch.getPhotos().isEmpty()) {
            return false;
        }
        for (BranchService service : branch.getServices()) {
            if (service.getPriceCents() > 0 && service.getDurationMinutes() > 0) {
                return true;
            }
        }
        return false;
    }
}
