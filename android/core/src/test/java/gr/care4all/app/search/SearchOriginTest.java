package gr.care4all.app.search;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;

import org.junit.Test;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;

import gr.care4all.app.data.model.GeoPoint;

/** Το ίδιο σημείο μένει ίδιο και αφού ταξιδέψει μέσα σε ένα Intent. */
public class SearchOriginTest {

    private static final GeoPoint RIO = new GeoPoint(38.3000, 21.7800);

    @Test
    public void copyOfIntent_isEqualToTheOriginal() throws Exception {
        SearchOrigin origin = SearchOrigin.address("Ρίο", RIO);
        SearchOrigin copy = copyLikeIntent(origin);
        assertEquals(origin, copy);
        assertEquals(origin.hashCode(), copy.hashCode());
        assertEquals(SearchOrigin.DEFAULT, copyLikeIntent(SearchOrigin.DEFAULT));
    }

    @Test
    public void otherPointNameOrSource_isDifferent() {
        SearchOrigin origin = SearchOrigin.address("Ρίο", RIO);
        assertNotEquals(origin, SearchOrigin.address("Ρίο", new GeoPoint(38.3001, 21.7800)));
        assertNotEquals(origin, SearchOrigin.address("Αγυιά", RIO));
        assertNotEquals(SearchOrigin.address("", RIO), SearchOrigin.currentLocation(RIO));
    }

    /** Ό,τι κάνει και το Android σε ένα Serializable extra: το γράφει και το διαβάζει ξανά. */
    private static SearchOrigin copyLikeIntent(SearchOrigin origin) throws Exception {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (ObjectOutputStream output = new ObjectOutputStream(bytes)) {
            output.writeObject(origin);
        }
        try (ObjectInputStream input = new ObjectInputStream(
                new ByteArrayInputStream(bytes.toByteArray()))) {
            return (SearchOrigin) input.readObject();
        }
    }
}
