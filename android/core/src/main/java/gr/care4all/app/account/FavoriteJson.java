package gr.care4all.app.account;

import org.json.JSONException;
import org.json.JSONObject;

/** Ένα αγαπημένο κατάστημα σε μορφή JSON, με τα ονόματα πεδίων του πίνακα FAVORITES. */
public final class FavoriteJson {

    public static final String BRANCH_ID = "branch_id";
    public static final String SAVED_AT = "saved_at";
    /** Μόνο στο αίτημα: true για προσθήκη, false για αφαίρεση. */
    public static final String SAVED = "saved";

    private FavoriteJson() {
    }

    public static JSONObject writeChange(int branchId, boolean saved) throws JSONException {
        return new JSONObject().put(BRANCH_ID, branchId).put(SAVED, saved);
    }
}
