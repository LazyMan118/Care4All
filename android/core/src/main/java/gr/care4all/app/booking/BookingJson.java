package gr.care4all.app.booking;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

import gr.care4all.app.data.model.BookingStatus;
import gr.care4all.app.review.ReviewDraft;
import gr.care4all.app.review.ReviewRecord;
import gr.care4all.app.search.PlannedService;
import gr.care4all.app.search.VisitPlan;

/**
 * Οι κρατήσεις σε μορφή JSON, με τα ονόματα πεδίων των πινάκων BOOKINGS και BOOKING_ITEMS.
 *
 * Με την ίδια μορφή ταξιδεύουν ανάμεσα στο κινητό και στον server και αποθηκεύονται στη Firestore.
 * Οι ώρες γράφονται ως κείμενο σε ώρα Ελλάδας, π.χ. «2026-12-29T17:30».
 */
public final class BookingJson {

    public static final String BOOKING_ID = "booking_id";
    public static final String BUSINESS_ID = "business_id";
    public static final String STATUS = "status";
    /** Μόνο στο έγγραφο της Firestore: όνομα και θέση του καταστήματος τη στιγμή της κράτησης. */
    public static final String BRANCH = "branch";
    public static final String RATING = "rating";
    public static final String COMMENT = "comment";
    /** Μόνο στα αιτήματα: με ποια ιδιότητα ζητά κάποιος την αλλαγή. */
    public static final String ACTOR = "actor";
    public static final String PLAN = "plan";
    public static final String REQUEST_ID = "request_id";
    public static final String PAY_IN_FULL = "pay_in_full";
    public static final String TERMS = "cancellation_terms";

    private static final String VERSION = "version";
    private static final String BRANCH_ID = "branch_id";
    private static final String CUSTOMER_ID = "customer_id";
    private static final String CUSTOMER_NAME = "customer_name";
    private static final String TOTAL = "final_total_cents";
    private static final String PAID = "paid_cents";
    private static final String REFUNDED = "refunded_cents";
    private static final String LATE_FEE = "late_fee_cents";
    private static final String CREATED_AT = "created_at";
    private static final String CHANGED_AT = "changed_at";
    private static final String CANCELLED_AT = "cancelled_at";
    private static final String CANCELLED_BY = "cancelled_by";
    private static final String REVIEW = "review";
    private static final String ITEMS = "items";
    private static final String SERVICE_ID = "service_id";
    private static final String SERVICE_NAME = "service_name";
    private static final String EMPLOYEE_ID = "employee_id";
    private static final String EMPLOYEE_NAME = "employee_name";
    private static final String STARTS_AT = "starts_at";
    private static final String ENDS_AT = "ends_at";
    private static final String AGREED_PRICE = "agreed_price_cents";
    private static final String DATE = "date";
    private static final String SERVICES = "services";
    private static final String PRICE = "price_cents";

    private BookingJson() {
    }

    // ----- Κράτηση -----

    public static JSONObject write(BookingRecord booking) throws JSONException {
        JSONArray items = new JSONArray();
        for (BookingLine line : booking.lines) {
            items.put(new JSONObject()
                    .put(SERVICE_ID, line.serviceId)
                    .put(SERVICE_NAME, line.serviceName)
                    .put(EMPLOYEE_ID, line.employeeId)
                    .put(EMPLOYEE_NAME, line.employeeName)
                    .put(STARTS_AT, line.startsAt.toString())
                    .put(ENDS_AT, line.endsAt.toString())
                    .put(AGREED_PRICE, line.agreedPriceCents));
        }
        return new JSONObject()
                .put(BOOKING_ID, booking.id)
                .put(VERSION, booking.version)
                .put(REQUEST_ID, booking.requestId)
                .put(CUSTOMER_ID, booking.customerId)
                .put(CUSTOMER_NAME, booking.customerName)
                .put(BRANCH_ID, booking.branchId)
                .put(BUSINESS_ID, booking.businessId)
                .put(STATUS, booking.status.name())
                .put(TOTAL, booking.totalCents)
                .put(PAID, booking.paidCents)
                .put(REFUNDED, booking.refundedCents)
                .put(LATE_FEE, booking.lateFeeCents)
                .put(TERMS, booking.terms)
                .put(CREATED_AT, booking.createdAt.toString())
                .put(CHANGED_AT, orNull(booking.changedAt))
                .put(CANCELLED_AT, orNull(booking.cancelledAt))
                .put(CANCELLED_BY, orNull(booking.cancelledBy))
                .put(ITEMS, items)
                .put(REVIEW, booking.review == null
                        ? JSONObject.NULL : writeReview(booking.review));
    }

    public static BookingRecord read(JSONObject json) throws JSONException {
        BookingRecord booking = new BookingRecord();
        booking.id = json.getInt(BOOKING_ID);
        booking.version = json.getInt(VERSION);
        booking.requestId = json.getString(REQUEST_ID);
        booking.customerId = json.getInt(CUSTOMER_ID);
        booking.customerName = json.getString(CUSTOMER_NAME);
        booking.branchId = json.getInt(BRANCH_ID);
        booking.businessId = json.getInt(BUSINESS_ID);
        booking.status = BookingStatus.valueOf(json.getString(STATUS));
        booking.totalCents = json.getInt(TOTAL);
        booking.paidCents = json.getInt(PAID);
        booking.refundedCents = json.getInt(REFUNDED);
        booking.lateFeeCents = json.getInt(LATE_FEE);
        booking.terms = json.getString(TERMS);
        booking.createdAt = readTime(json, CREATED_AT);
        booking.changedAt = readTime(json, CHANGED_AT);
        booking.cancelledAt = readTime(json, CANCELLED_AT);
        booking.cancelledBy = json.isNull(CANCELLED_BY)
                ? null : Actor.valueOf(json.getString(CANCELLED_BY));
        JSONArray items = json.getJSONArray(ITEMS);
        for (int i = 0; i < items.length(); i++) {
            JSONObject item = items.getJSONObject(i);
            booking.lines.add(new BookingLine(
                    item.getInt(SERVICE_ID), item.getString(SERVICE_NAME),
                    item.getInt(EMPLOYEE_ID), item.getString(EMPLOYEE_NAME),
                    readTime(item, STARTS_AT), readTime(item, ENDS_AT),
                    item.getInt(AGREED_PRICE)));
        }
        if (!json.isNull(REVIEW)) {
            JSONObject review = json.getJSONObject(REVIEW);
            booking.review = new ReviewRecord(review.getInt(RATING),
                    review.getString(COMMENT), readTime(review, CREATED_AT));
        }
        return booking;
    }

    private static JSONObject writeReview(ReviewRecord review) throws JSONException {
        return new JSONObject()
                .put(RATING, review.rating)
                .put(COMMENT, review.comment)
                .put(CREATED_AT, review.createdAt.toString());
    }

    // ----- Πρόγραμμα επίσκεψης -----

    /** Το πρόγραμμα που διάλεξε ο πελάτης, με τις τιμές που είδε. */
    public static JSONObject writePlan(VisitPlan plan) throws JSONException {
        JSONArray services = new JSONArray();
        for (PlannedService planned : plan.getServices()) {
            services.put(new JSONObject()
                    .put(SERVICE_ID, planned.getServiceId())
                    .put(EMPLOYEE_ID, planned.getEmployeeId())
                    .put(EMPLOYEE_NAME, planned.getEmployeeName())
                    .put(STARTS_AT, planned.getStart().toString())
                    .put(ENDS_AT, planned.getEnd().toString())
                    .put(PRICE, planned.getPriceCents()));
        }
        return new JSONObject()
                .put(BRANCH_ID, plan.getBranchId())
                .put(DATE, plan.getDate().toString())
                .put(SERVICES, services);
    }

    public static VisitPlan readPlan(JSONObject json) throws JSONException {
        List<PlannedService> planned = new ArrayList<>();
        JSONArray services = json.getJSONArray(SERVICES);
        for (int i = 0; i < services.length(); i++) {
            JSONObject service = services.getJSONObject(i);
            planned.add(new PlannedService(service.getInt(SERVICE_ID),
                    service.getInt(EMPLOYEE_ID), service.getString(EMPLOYEE_NAME),
                    LocalTime.parse(service.getString(STARTS_AT)),
                    LocalTime.parse(service.getString(ENDS_AT)), service.getInt(PRICE)));
        }
        if (planned.isEmpty()) {
            throw new JSONException("Το πρόγραμμα δεν έχει υπηρεσίες");
        }
        return new VisitPlan(json.getInt(BRANCH_ID),
                LocalDate.parse(json.getString(DATE)), planned);
    }

    // ----- Αιτήματα προς τον server -----

    /** Μόνο έλεγχος, χωρίς κράτηση. */
    public static JSONObject writeCheck(VisitPlan plan) throws JSONException {
        return new JSONObject().put(PLAN, writePlan(plan));
    }

    /** Ο πελάτης δεν γράφεται: ο server ξέρει από το token ποιος κάνει την κράτηση. */
    public static JSONObject writeRequest(BookingRequest request) throws JSONException {
        return writeCheck(request.getPlan())
                .put(REQUEST_ID, request.getRequestId())
                .put(PAY_IN_FULL, request.isPayInFull())
                .put(TERMS, request.getTerms());
    }

    public static JSONObject writeTimeChange(int bookingId, VisitPlan newPlan, Actor actor)
            throws JSONException {
        return writeCheck(newPlan).put(BOOKING_ID, bookingId).put(ACTOR, actor.name());
    }

    public static JSONObject writeCancellation(int bookingId, Actor actor) throws JSONException {
        return new JSONObject().put(BOOKING_ID, bookingId).put(ACTOR, actor.name());
    }

    public static JSONObject writeStatusChange(int bookingId, BookingStatus newStatus)
            throws JSONException {
        return new JSONObject().put(BOOKING_ID, bookingId).put(STATUS, newStatus.name());
    }

    /** Οι φωτογραφίες δεν στέλνονται: μένουν στο κινητό που τις διάλεξε. */
    public static JSONObject writeReviewDraft(ReviewDraft draft) throws JSONException {
        return new JSONObject()
                .put(BOOKING_ID, draft.getBookingId())
                .put(RATING, draft.getRating())
                .put(COMMENT, draft.getComment());
    }

    // ----- Βοηθητικές μέθοδοι -----

    private static LocalDateTime readTime(JSONObject json, String name) throws JSONException {
        return json.isNull(name) ? null : LocalDateTime.parse(json.getString(name));
    }

    /** Ώρα ή λέξη ως κείμενο. Το κενό γράφεται ρητά, αλλιώς η put θα παρέλειπε το πεδίο. */
    private static Object orNull(Object value) {
        return value == null ? JSONObject.NULL : value.toString();
    }
}
