package gr.care4all.app.data.repository;

import java.util.Collections;
import java.util.List;

import gr.care4all.app.data.model.Place;

/** Σε ποιο σημείο βρίσκεται μια αναζήτηση διεύθυνσης και τι βρήκε. */
public class PlaceSearch {

    public enum Status {
        LOADING,
        FOUND,
        NO_RESULTS,
        /** Δεν υπάρχει σύνδεση στο διαδίκτυο. */
        OFFLINE,
        /** Υπάρχει σύνδεση, αλλά η υπηρεσία άργησε να απαντήσει. */
        TIMEOUT,
        /** Η υπηρεσία απάντησε με λάθος. */
        SERVICE_ERROR
    }

    private final Status status;
    private final List<Place> places;

    private PlaceSearch(Status status, List<Place> places) {
        this.status = status;
        this.places = places;
    }

    static PlaceSearch loading() {
        return new PlaceSearch(Status.LOADING, Collections.emptyList());
    }

    static PlaceSearch finished(List<Place> places) {
        return new PlaceSearch(places.isEmpty() ? Status.NO_RESULTS : Status.FOUND, places);
    }

    static PlaceSearch failed(Status reason) {
        return new PlaceSearch(reason, Collections.emptyList());
    }

    public Status getStatus() {
        return status;
    }

    public List<Place> getPlaces() {
        return places;
    }
}
