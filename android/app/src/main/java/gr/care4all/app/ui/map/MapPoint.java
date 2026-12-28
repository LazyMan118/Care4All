package gr.care4all.app.ui.map;

import gr.care4all.app.data.model.Branch;
import gr.care4all.app.search.SearchResult;

/** Ένα κατάστημα πάνω στον χάρτη. */
class MapPoint {

    final Branch branch;
    final int distanceMeters;
    /** Τιμή και πρώτη ώρα. Είναι null όταν ο χάρτης δείχνει όλα τα καταστήματα χωρίς αναζήτηση. */
    final SearchResult result;

    MapPoint(Branch branch, int distanceMeters, SearchResult result) {
        this.branch = branch;
        this.distanceMeters = distanceMeters;
        this.result = result;
    }
}
