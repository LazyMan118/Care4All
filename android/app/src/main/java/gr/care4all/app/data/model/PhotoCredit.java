package gr.care4all.app.data.model;

import org.json.JSONException;
import org.json.JSONObject;

/** Ποιος τράβηξε μια φωτογραφία της εφαρμογής, πού τη δημοσίευσε και με ποια άδεια. */
public class PhotoCredit {

    /** Το όνομα του αρχείου της στον φάκελο assets/photos, χωρίς κατάληξη. */
    public final String photo;
    public final String title;
    public final String author;
    public final String sourceUrl;
    /** Π.χ. «CC BY 2.0». */
    public final String license;
    public final String licenseUrl;

    public PhotoCredit(JSONObject json) throws JSONException {
        photo = json.getString("photo");
        title = json.getString("title");
        author = json.getString("author");
        sourceUrl = json.getString("source_url");
        license = json.getString("license");
        licenseUrl = json.getString("license_url");
    }
}
