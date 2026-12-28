package gr.care4all.app.search;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Οι δεσμευμένες ώρες ενός επαγγελματία για μία ημέρα, ως ένα έγγραφο JSON.
 *
 * Το έγγραφο το διαβάζουν όλοι, ακόμη και ο επισκέπτης. Γι' αυτό έχει μόνο ώρες: ούτε πελάτη, ούτε
 * υπηρεσία, ούτε κωδικό κράτησης.
 */
public final class BusyDayJson {

    public static final String DATE = "date";
    private static final String EMPLOYEE_ID = "employee_id";
    private static final String BUSY_TIMES = "busy_times";
    private static final String STARTS_AT = "starts_at";
    private static final String ENDS_AT = "ends_at";

    private BusyDayJson() {
    }

    public static JSONObject write(int employeeId, LocalDate date, List<BusyTime> times)
            throws JSONException {
        JSONArray rows = new JSONArray();
        for (BusyTime time : times) {
            rows.put(new JSONObject()
                    .put(STARTS_AT, time.getStart().toString())
                    .put(ENDS_AT, time.getEnd().toString()));
        }
        return new JSONObject()
                .put(EMPLOYEE_ID, employeeId)
                .put(DATE, date.toString())
                .put(BUSY_TIMES, rows);
    }

    public static List<BusyTime> read(JSONObject json) throws JSONException {
        List<BusyTime> times = new ArrayList<>();
        JSONArray rows = json.getJSONArray(BUSY_TIMES);
        for (int i = 0; i < rows.length(); i++) {
            JSONObject row = rows.getJSONObject(i);
            times.add(new BusyTime(json.getInt(EMPLOYEE_ID),
                    LocalDateTime.parse(row.getString(STARTS_AT)),
                    LocalDateTime.parse(row.getString(ENDS_AT))));
        }
        return times;
    }
}
