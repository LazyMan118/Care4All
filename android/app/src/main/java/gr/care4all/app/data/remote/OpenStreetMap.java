package gr.care4all.app.data.remote;

import gr.care4all.app.BuildConfig;

/** Κοινά στοιχεία για όσα παίρνουμε από το OpenStreetMap: εικόνες χάρτη και διευθύνσεις. */
public final class OpenStreetMap {

    /**
     * Οι όροι χρήσης ζητούν από κάθε εφαρμογή να δηλώνει ποια είναι.
     * Περιέχει μόνο το όνομα και την έκδοση της εφαρμογής, κανένα στοιχείο του χρήστη.
     */
    public static final String USER_AGENT = "Care4All/" + BuildConfig.VERSION_NAME
            + " (" + BuildConfig.APPLICATION_ID + ")";

    /** Η αναφορά στους δημιουργούς του χάρτη πρέπει να φαίνεται και να οδηγεί εδώ. */
    public static final String COPYRIGHT_PAGE = "https://www.openstreetmap.org/copyright";

    private OpenStreetMap() {
    }
}
