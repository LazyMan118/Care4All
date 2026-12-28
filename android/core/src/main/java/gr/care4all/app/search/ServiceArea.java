package gr.care4all.app.search;

import gr.care4all.app.data.model.GeoPoint;

/** Τα όρια της περιοχής που καλύπτει η εφαρμογή: η Πάτρα μαζί με τα προάστιά της. */
public final class ServiceArea {

    public static final double NORTH = 38.35;
    public static final double SOUTH = 38.13;
    public static final double EAST = 21.88;
    public static final double WEST = 21.62;

    private ServiceArea() {
    }

    public static boolean contains(GeoPoint point) {
        return point.getLatitude() >= SOUTH && point.getLatitude() <= NORTH
                && point.getLongitude() >= WEST && point.getLongitude() <= EAST;
    }
}
