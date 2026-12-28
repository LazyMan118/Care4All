package gr.care4all.app.account;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.HashSet;
import java.util.Set;

import gr.care4all.app.data.model.User;

/**
 * Το προφίλ σε μορφή JSON, με τα ονόματα πεδίων του πίνακα USERS. Τη χρησιμοποιούν και ο server και
 * το κινητό, άρα δεν μπορούν να διαφωνήσουν για το πώς λέγεται ένα πεδίο.
 *
 * Στο Android η JSONException είναι checked, γι' αυτό δηλώνεται σε κάθε μέθοδο.
 */
public final class UserJson {

    public static final String USER_ID = "user_id";
    public static final String FIRST_NAME = "first_name";
    public static final String LAST_NAME = "last_name";
    public static final String EMAIL = "email";
    public static final String PHONE = "phone";
    public static final String OFFERS = "marketing_opt_in";
    /** Από τον πίνακα BUSINESS_OWNERS. */
    public static final String BUSINESS_IDS = "business_ids";
    /** Μόνο στη φόρμα: όπως το έγραψε ο χρήστης, πριν χωριστεί σε όνομα και επώνυμο. */
    private static final String FULL_NAME = "full_name";

    private UserJson() {
    }

    public static JSONObject write(User user) throws JSONException {
        return new JSONObject()
                .put(USER_ID, user.getId())
                .put(FIRST_NAME, user.getFirstName())
                .put(LAST_NAME, user.getLastName())
                .put(EMAIL, user.getEmail())
                .put(PHONE, orNull(user.getPhone()))
                .put(OFFERS, user.hasAcceptedOffers())
                .put(BUSINESS_IDS, new JSONArray(user.getBusinessIds()));
    }

    public static User read(JSONObject json) throws JSONException {
        Set<Integer> businessIds = new HashSet<>();
        JSONArray ids = json.getJSONArray(BUSINESS_IDS);
        for (int i = 0; i < ids.length(); i++) {
            businessIds.add(ids.getInt(i));
        }
        return new User(json.getInt(USER_ID), json.getString(FIRST_NAME),
                json.getString(LAST_NAME), json.getString(EMAIL),
                json.isNull(PHONE) ? null : json.getString(PHONE),
                json.getBoolean(OFFERS), businessIds);
    }

    /** Όσα στέλνει το κινητό στην εγγραφή και στην επεξεργασία προφίλ. Ποτέ κωδικό ή ρόλο. */
    public static JSONObject writeForm(ProfileForm form) throws JSONException {
        return new JSONObject()
                .put(FULL_NAME, form.getFullName())
                .put(PHONE, orNull(form.getPhone()))
                .put(OFFERS, form.hasAcceptedOffers());
    }

    public static ProfileForm readForm(JSONObject json) throws JSONException {
        return new ProfileForm(json.getString(FULL_NAME),
                json.isNull(PHONE) ? "" : json.getString(PHONE), json.getBoolean(OFFERS));
    }

    /** Στο JSON το κενό πεδίο γράφεται ρητά. Με απλό null η put θα το παρέλειπε εντελώς. */
    private static Object orNull(String text) {
        return text == null ? JSONObject.NULL : text;
    }
}
