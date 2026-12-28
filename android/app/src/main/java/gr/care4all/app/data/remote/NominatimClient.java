package gr.care4all.app.data.remote;

import android.net.Uri;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import gr.care4all.app.data.model.GeoPoint;
import gr.care4all.app.data.model.Place;
import gr.care4all.app.search.ServiceArea;

/**
 * Βρίσκει διευθύνσεις μέσω του Nominatim, του δημόσιου Web Service του OpenStreetMap.
 *
 * Στέλνουμε ένα αίτημα HTTP GET με το κείμενο του χρήστη και παίρνουμε πίσω JSON.
 * Οδηγίες: https://nominatim.org/release-docs/latest/api/Search/
 * Όροι χρήσης: https://operations.osmfoundation.org/policies/nominatim/
 */
public class NominatimClient {

    public static final String PUBLIC_SERVER = "https://nominatim.openstreetmap.org";

    private static final int MAX_RESULTS = 5;

    private final String server;
    private final int timeoutMillis;

    public NominatimClient(String server, int timeoutMillis) {
        this.server = server;
        this.timeoutMillis = timeoutMillis;
    }

    /**
     * Περιμένει την απάντηση του server, άρα καλείται μόνο από νήμα παρασκηνίου.
     *
     * @throws ServiceException αν ο server απάντησε με λάθος
     * @throws IOException      αν δεν υπήρξε απάντηση, π.χ. χωρίς σύνδεση
     */
    public List<Place> search(String text) throws IOException {
        HttpURLConnection connection =
                (HttpURLConnection) new URL(addressFor(text)).openConnection();
        try {
            connection.setConnectTimeout(timeoutMillis);
            connection.setReadTimeout(timeoutMillis);
            connection.setRequestProperty("User-Agent", OpenStreetMap.USER_AGENT);
            connection.setRequestProperty("Accept-Language", "el");
            int code = connection.getResponseCode();
            if (code != HttpURLConnection.HTTP_OK) {
                throw new ServiceException("Κωδικός απάντησης " + code);
            }
            return readPlaces(readText(connection.getInputStream()));
        } catch (JSONException e) {
            throw new ServiceException("Η απάντηση δεν είναι το JSON που περιμέναμε");
        } finally {
            connection.disconnect();
        }
    }

    /** Ζητάμε μόνο αποτελέσματα μέσα στα όρια της Πάτρας (viewbox μαζί με bounded). */
    private String addressFor(String text) {
        String patras = String.format(Locale.ROOT, "%s,%s,%s,%s",
                ServiceArea.WEST, ServiceArea.NORTH, ServiceArea.EAST, ServiceArea.SOUTH);
        return Uri.parse(server).buildUpon()
                .appendPath("search")
                .appendQueryParameter("q", text)
                .appendQueryParameter("format", "jsonv2")
                .appendQueryParameter("addressdetails", "1")
                .appendQueryParameter("countrycodes", "gr")
                .appendQueryParameter("viewbox", patras)
                .appendQueryParameter("bounded", "1")
                .appendQueryParameter("limit", String.valueOf(MAX_RESULTS))
                .build().toString();
    }

    private static String readText(InputStream stream) throws IOException {
        StringBuilder text = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(stream, StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                text.append(line);
            }
        }
        return text.toString();
    }

    private static List<Place> readPlaces(String json) throws JSONException {
        JSONArray items = new JSONArray(json);
        List<Place> places = new ArrayList<>();
        for (int i = 0; i < items.length(); i++) {
            JSONObject item = items.getJSONObject(i);
            JSONObject address = item.getJSONObject("address");
            // Οι συντεταγμένες έρχονται ως κείμενο. Η getDouble τις μετατρέπει σε αριθμούς.
            GeoPoint location = new GeoPoint(item.getDouble("lat"), item.getDouble("lon"));
            places.add(new Place(nameOf(item, address), detailsOf(address), location));
        }
        return places;
    }

    /** Για αριθμό δρόμου «Μαιζώνος 87», αλλιώς το όνομα του σημείου. */
    private static String nameOf(JSONObject item, JSONObject address) {
        String road = address.optString("road");
        String number = address.optString("house_number");
        String name = item.optString("name");
        if (!name.isEmpty()) {
            return name;
        }
        if (!road.isEmpty()) {
            return (road + " " + number).trim();
        }
        return item.optString("display_name").split(",")[0];
    }

    private static String detailsOf(JSONObject address) {
        Set<String> parts = new LinkedHashSet<>();
        parts.add(firstOf(address, "neighbourhood", "quarter", "suburb"));
        parts.add(firstOf(address, "city", "town", "village", "municipality"));
        parts.add(address.optString("postcode"));
        parts.remove("");
        return String.join(", ", parts);
    }

    private static String firstOf(JSONObject address, String... names) {
        for (String name : names) {
            String value = address.optString(name);
            if (!value.isEmpty()) {
                return value;
            }
        }
        return "";
    }
}
