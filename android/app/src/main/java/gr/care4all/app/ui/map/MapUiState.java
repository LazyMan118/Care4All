package gr.care4all.app.ui.map;

import java.util.List;

import gr.care4all.app.data.model.ServiceCategory;
import gr.care4all.app.search.SearchCriteria;

/** Όλα όσα δείχνει η C07 μία δεδομένη στιγμή. */
class MapUiState {

    final SearchCriteria criteria;
    final List<MapPoint> points;
    /** Το κατάστημα της κάρτας ή null αν δεν υπάρχει κανένα στον χάρτη. */
    final MapPoint selected;
    /** Οι κατηγορίες των κουμπιών. Χρησιμοποιούνται μόνο στον χάρτη όλων των καταστημάτων. */
    final List<ServiceCategory> categories;
    /** Η επιλεγμένη κατηγορία ή null για όλες. */
    final ServiceCategory category;

    MapUiState(SearchCriteria criteria, List<MapPoint> points, MapPoint selected,
               List<ServiceCategory> categories, ServiceCategory category) {
        this.criteria = criteria;
        this.points = points;
        this.selected = selected;
        this.categories = categories;
        this.category = category;
    }
}
