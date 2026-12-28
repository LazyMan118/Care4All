package gr.care4all.app.data.model;

/** Μία διεύθυνση ή περιοχή που βρήκε η αναζήτηση. */
public class Place {

    private final String name;
    private final String details;
    private final GeoPoint location;

    /**
     * @param name    π.χ. «Μαιζώνος 87»
     * @param details συνοικία, πόλη και ταχυδρομικός κώδικας, για να ξεχωρίζουν ίδια ονόματα
     */
    public Place(String name, String details, GeoPoint location) {
        this.name = name;
        this.details = details;
        this.location = location;
    }

    public String getName() {
        return name;
    }

    public String getDetails() {
        return details;
    }

    public GeoPoint getLocation() {
        return location;
    }
}
