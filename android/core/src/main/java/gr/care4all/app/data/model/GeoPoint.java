package gr.care4all.app.data.model;

import java.io.Serializable;
import java.util.Objects;

/** Ένα σημείο στον χάρτη. */
public class GeoPoint implements Serializable {

    private static final long serialVersionUID = 1L;
    private static final double EARTH_RADIUS_METERS = 6_371_000;

    private final double latitude;
    private final double longitude;

    public GeoPoint(double latitude, double longitude) {
        this.latitude = latitude;
        this.longitude = longitude;
    }

    public double getLatitude() {
        return latitude;
    }

    public double getLongitude() {
        return longitude;
    }

    /** Απόσταση σε ευθεία γραμμή πάνω στη σφαίρα της Γης (τύπος haversine). */
    public int distanceInMetersTo(GeoPoint other) {
        double latitudeDifference = Math.toRadians(other.latitude - latitude);
        double longitudeDifference = Math.toRadians(other.longitude - longitude);
        double a = Math.pow(Math.sin(latitudeDifference / 2), 2)
                + Math.cos(Math.toRadians(latitude)) * Math.cos(Math.toRadians(other.latitude))
                * Math.pow(Math.sin(longitudeDifference / 2), 2);
        return (int) Math.round(2 * EARTH_RADIUS_METERS * Math.asin(Math.sqrt(a)));
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof GeoPoint
                && Double.compare(latitude, ((GeoPoint) other).latitude) == 0
                && Double.compare(longitude, ((GeoPoint) other).longitude) == 0;
    }

    @Override
    public int hashCode() {
        return Objects.hash(latitude, longitude);
    }
}
