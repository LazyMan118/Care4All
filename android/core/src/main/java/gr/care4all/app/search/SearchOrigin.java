package gr.care4all.app.search;

import java.io.Serializable;
import java.util.Objects;

import gr.care4all.app.data.model.GeoPoint;

/**
 * Το σημείο από το οποίο μετρά η απόσταση κάθε καταστήματος, μαζί με το πώς προέκυψε.
 * Το «πώς» χρειάζεται για να μη γράψει ποτέ η οθόνη «η θέση σου» για σημείο που δεν έδωσε το κινητό.
 */
public class SearchOrigin implements Serializable {

    public enum Source {
        /** Πλατεία Γεωργίου, όσο ο χρήστης δεν έχει ορίσει κάτι άλλο. */
        DEFAULT,
        /** Η θέση που έδωσε το κινητό με άδεια του χρήστη. */
        CURRENT_LOCATION,
        /** Διεύθυνση που βρήκε και διάλεξε ο χρήστης. */
        ADDRESS
    }

    private static final long serialVersionUID = 1L;

    public static final SearchOrigin DEFAULT = new SearchOrigin(
            Source.DEFAULT, "", new GeoPoint(38.24630, 21.73510));

    private final Source source;
    private final String address;
    private final GeoPoint point;

    private SearchOrigin(Source source, String address, GeoPoint point) {
        this.source = source;
        this.address = address;
        this.point = point;
    }

    public static SearchOrigin currentLocation(GeoPoint point) {
        return new SearchOrigin(Source.CURRENT_LOCATION, "", point);
    }

    public static SearchOrigin address(String address, GeoPoint point) {
        return new SearchOrigin(Source.ADDRESS, address, point);
    }

    public Source getSource() {
        return source;
    }

    /** Το όνομα της διεύθυνσης. Κενό για τις άλλες δύο περιπτώσεις. */
    public String getAddress() {
        return address;
    }

    public GeoPoint getPoint() {
        return point;
    }

    public int distanceInMetersTo(GeoPoint other) {
        return point.distanceInMetersTo(other);
    }

    /**
     * Ένα Intent μεταφέρει αντίγραφο του αντικειμένου. Χωρίς την equals ο χάρτης θα νόμιζε ότι
     * άλλαξε το σημείο κάθε φορά που ο χρήστης γυρίζει από τη λίστα.
     */
    @Override
    public boolean equals(Object other) {
        if (!(other instanceof SearchOrigin)) {
            return false;
        }
        SearchOrigin origin = (SearchOrigin) other;
        return source == origin.source && address.equals(origin.address)
                && point.equals(origin.point);
    }

    @Override
    public int hashCode() {
        return Objects.hash(source, address, point);
    }
}
