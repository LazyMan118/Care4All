package gr.care4all.app.booking;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;
import static gr.care4all.app.testing.TestBranches.SUNDAY_MORNING;
import static gr.care4all.app.testing.TestBranches.TUESDAY;
import static gr.care4all.app.testing.TestPlans.ANDREAS;
import static gr.care4all.app.testing.TestPlans.stoaAt;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import org.junit.Test;

import java.time.LocalTime;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;

import gr.care4all.app.data.model.BookingStatus;
import gr.care4all.app.review.ReviewRecord;
import gr.care4all.app.search.BusyDayJson;
import gr.care4all.app.search.BusyTime;
import gr.care4all.app.search.PlannedService;
import gr.care4all.app.search.VisitPlan;

/** Ό,τι γράφει η μία πλευρά το διαβάζει ίδιο η άλλη. */
public class BookingJsonTest {

    @Test
    public void newBooking_survivesTheTrip() {
        BookingRecord booking = createBooking();
        BookingRecord copy = sendAndReceive(booking);

        assertEquals(2907, copy.id);
        assertEquals(3, copy.version);
        assertEquals("request", copy.requestId);
        assertEquals("Άρης Μάρκου", copy.customerName);
        assertEquals(BookingStatus.CONFIRMED, copy.status);
        assertEquals(2100, copy.totalCents);
        assertEquals(500, copy.paidCents);
        assertEquals("όροι", copy.terms);
        assertEquals(SUNDAY_MORNING, copy.createdAt);
        assertNull(copy.changedAt);
        assertNull(copy.cancelledBy);
        assertNull(copy.review);
        assertEquals(booking.getBusyTimes(), copy.getBusyTimes());
        assertEquals("Κούρεμα", copy.lines.get(0).serviceName);
        assertEquals(1400, copy.lines.get(0).agreedPriceCents);
    }

    @Test
    public void finishedBooking_keepsItsHistory() {
        BookingRecord booking = createBooking();
        booking.status = BookingStatus.CANCELLED;
        booking.refundedCents = 290;
        booking.changedAt = SUNDAY_MORNING.plusSeconds(5);
        booking.cancelledAt = TUESDAY.atTime(16, 0, 1);
        booking.cancelledBy = Actor.CUSTOMER;
        booking.review = new ReviewRecord(4, "Ωραία", TUESDAY.atTime(20, 0));
        BookingRecord copy = sendAndReceive(booking);

        assertEquals(290, copy.refundedCents);
        assertEquals(booking.changedAt, copy.changedAt);
        assertEquals(booking.cancelledAt, copy.cancelledAt);
        assertEquals(Actor.CUSTOMER, copy.cancelledBy);
        assertTrue(copy.getBusyTimes().isEmpty());
        assertEquals(4, copy.review.rating);
        assertEquals("Ωραία", copy.review.comment);
    }

    @Test
    public void plan_survivesTheTripAndNeedsAtLeastOneService() {
        VisitPlan plan = new VisitPlan(1, TUESDAY, Collections.singletonList(new PlannedService(
                1, 7, "Ανδρέας Λ.", LocalTime.of(18, 0), LocalTime.of(18, 25), 1400)));
        JSONObject json = new JSONObject(BookingJson.writePlan(plan).toString());
        VisitPlan copy = BookingJson.readPlan(json);
        assertEquals(1, copy.getBranchId());
        assertEquals(plan.getBusyTimes(), copy.getBusyTimes());
        assertEquals(1400, copy.getTotalPriceCents());

        json.put("services", new JSONArray());
        assertThrows(JSONException.class, () -> BookingJson.readPlan(json));
    }

    @Test
    public void busyDay_saysOnlyWhenTheEmployeeIsBusy() {
        List<BusyTime> times = stoaAt("18:00").getBusyTimes();
        JSONObject json = new JSONObject(
                BusyDayJson.write(ANDREAS, TUESDAY, times).toString());
        assertEquals(times, BusyDayJson.read(json));

        // Το έγγραφο είναι δημόσιο. Ένα νέο πεδίο εδώ πρέπει να το σκεφτούμε δύο φορές.
        assertEquals(new HashSet<>(Arrays.asList("employee_id", "date", "busy_times")),
                json.keySet());
        assertEquals(new HashSet<>(Arrays.asList("starts_at", "ends_at")),
                json.getJSONArray("busy_times").getJSONObject(0).keySet());
    }

    private static BookingRecord createBooking() {
        BookingRecord booking = new BookingRecord();
        booking.id = 2907;
        booking.version = 3;
        booking.requestId = "request";
        booking.customerId = 101;
        booking.customerName = "Άρης Μάρκου";
        booking.branchId = 1;
        booking.businessId = 1;
        booking.totalCents = 2100;
        booking.paidCents = 500;
        booking.lateFeeCents = 210;
        booking.terms = "όροι";
        booking.createdAt = SUNDAY_MORNING;
        booking.lines.add(new BookingLine(1, "Κούρεμα", 1, "Ανδρέας Λ.",
                TUESDAY.atTime(18, 0), TUESDAY.atTime(18, 25), 1400));
        booking.lines.add(new BookingLine(2, "Γένια", 1, "Ανδρέας Λ.",
                TUESDAY.atTime(18, 25), TUESDAY.atTime(18, 40), 700));
        return booking;
    }

    private static BookingRecord sendAndReceive(BookingRecord booking) {
        return BookingJson.read(new JSONObject(BookingJson.write(booking).toString()));
    }
}
