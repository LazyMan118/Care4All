package gr.care4all.app.catalog;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import gr.care4all.app.data.model.ApprovalStatus;
import gr.care4all.app.data.model.Branch;
import gr.care4all.app.data.model.BranchRating;
import gr.care4all.app.data.model.BranchReview;
import gr.care4all.app.data.model.BranchService;
import gr.care4all.app.data.model.Business;
import gr.care4all.app.data.model.Employee;
import gr.care4all.app.data.model.GeoPoint;
import gr.care4all.app.data.model.PaymentPolicy;
import gr.care4all.app.data.model.Service;
import gr.care4all.app.data.model.ServiceCategory;
import gr.care4all.app.data.model.TimeRange;
import gr.care4all.app.data.model.WorkingHours;

/**
 * Οι υπηρεσίες και τα καταστήματα σε μορφή JSON. Κάθε κατάστημα είναι ένα έγγραφο που έχει μέσα του
 * τις τιμές, τους επαγγελματίες, τα ωράρια και τις φωτογραφίες του. Στη σχεσιακή βάση αυτά είναι οι
 * πίνακες BRANCHES, BRANCH_IMAGES, BRANCH_SERVICES, WORKING_HOURS, BRANCH_SPECIAL_HOURS, EMPLOYEES,
 * EMPLOYEE_SERVICES, EMPLOYEE_SCHEDULES και TIME_OFF.
 *
 * Με την ίδια μορφή είναι γραμμένο το αρχείο patras.json, αποθηκεύονται τα έγγραφα της Firestore
 * και κρατά το αντίγραφό του το κινητό.
 */
public final class CatalogJson {

    public static final String BUSINESS_ID = "business_id";
    public static final String NAME = "name";
    /** Από τον πίνακα BUSINESSES. */
    public static final String APPROVAL_STATUS = "approval_status";
    /** Αν φαίνεται στους πελάτες. Το γράφει μόνο ο server, αφού ελέγξει την έγκριση. */
    public static final String IS_PUBLISHED = "is_published";

    private static final String SERVICE_ID = "service_id";
    private static final String SHORT_NAME = "short_name";
    private static final String DESCRIPTION = "description";
    private static final String CATEGORIES = "categories";
    public static final String BRANCH_ID = "branch_id";
    private static final String CATEGORY = "category";
    private static final String AREA = "area";
    public static final String ADDRESS = "address";
    public static final String LATITUDE = "latitude";
    public static final String LONGITUDE = "longitude";
    private static final String PHOTOS = "photos";
    /** Η πρώτη φωτογραφία. Υπάρχει μόνο στα στοιχεία που αντιγράφονται σε μια κράτηση. */
    public static final String PHOTO = "photo";
    private static final String RATING = "rating";
    private static final String REVIEW_COUNT = "review_count";
    private static final String LATEST_REVIEWS = "latest_reviews";
    private static final String AUTHOR = "author";
    private static final String COMMENT = "comment";
    private static final String CREATED_AT = "created_at";
    private static final String PAYMENT_POLICY = "payment_policy";
    private static final String SERVICES = "services";
    private static final String PRICE = "price_cents";
    private static final String DURATION = "duration_min";
    private static final String EMPLOYEES = "employees";
    private static final String EMPLOYEE_ID = "employee_id";
    private static final String EMPLOYEE_NAME = "display_name";
    private static final String SERVICE_IDS = "service_ids";
    private static final String WORKING_HOURS = "working_hours";
    private static final String WEEKDAYS = "weekdays";
    private static final String SPECIAL_HOURS = "special_hours";
    private static final String DATE = "special_date";
    private static final String IS_CLOSED = "is_closed";
    private static final String OPENS_AT = "opens_at";
    private static final String CLOSES_AT = "closes_at";

    private CatalogJson() {
    }

    // ----- Υπηρεσία -----

    public static JSONObject writeService(Service service) throws JSONException {
        JSONArray categories = new JSONArray();
        for (ServiceCategory category : service.getCategories()) {
            categories.put(category.name());
        }
        return new JSONObject()
                .put(SERVICE_ID, service.getId())
                .put(NAME, service.getName())
                .put(SHORT_NAME, service.getShortName())
                .put(DESCRIPTION, service.getDescription())
                .put(CATEGORIES, categories);
    }

    public static Service readService(JSONObject json) throws JSONException {
        Set<ServiceCategory> categories = EnumSet.noneOf(ServiceCategory.class);
        JSONArray names = json.getJSONArray(CATEGORIES);
        for (int i = 0; i < names.length(); i++) {
            categories.add(ServiceCategory.valueOf(names.getString(i)));
        }
        return new Service(json.getInt(SERVICE_ID), json.getString(NAME),
                json.getString(SHORT_NAME), json.getString(DESCRIPTION), categories);
    }

    // ----- Επιχείρηση -----

    public static JSONObject writeBusiness(Business business) throws JSONException {
        return new JSONObject()
                .put(BUSINESS_ID, business.getId())
                .put(NAME, business.getName())
                .put(APPROVAL_STATUS, business.getApproval().name());
    }

    public static Business readBusiness(JSONObject json) throws JSONException {
        return new Business(json.getInt(BUSINESS_ID), json.getString(NAME),
                ApprovalStatus.valueOf(json.getString(APPROVAL_STATUS)));
    }

    // ----- Κατάστημα -----

    public static JSONObject writeBranch(Branch branch) throws JSONException {
        JSONArray services = new JSONArray();
        for (BranchService service : branch.getServices()) {
            services.put(new JSONObject()
                    .put(SERVICE_ID, service.getServiceId())
                    .put(PRICE, service.getPriceCents())
                    .put(DURATION, service.getDurationMinutes()));
        }
        JSONArray employees = new JSONArray();
        for (Employee employee : branch.getEmployees()) {
            employees.put(new JSONObject()
                    .put(EMPLOYEE_ID, employee.getId())
                    .put(EMPLOYEE_NAME, employee.getName())
                    .put(SERVICE_IDS, new JSONArray(employee.getServiceIds()))
                    .put(WORKING_HOURS, writeWeek(employee.getSchedule()))
                    .put(SPECIAL_HOURS, writeExceptions(employee.getSchedule())));
        }
        PaymentPolicy policy = branch.getPaymentPolicy();
        JSONObject json = writePlace(branch)
                .put(BUSINESS_ID, branch.getBusinessId())
                .put(CATEGORY, branch.getCategory().name())
                .put(AREA, branch.getArea())
                .put(PHOTOS, new JSONArray(branch.getPhotos()))
                .put(PAYMENT_POLICY, policy.getType().name())
                .put(depositField(policy.getType()), policy.getValue())
                .put(WORKING_HOURS, writeWeek(branch.getOpeningHours()))
                .put(SPECIAL_HOURS, writeExceptions(branch.getOpeningHours()))
                .put(SERVICES, services)
                .put(EMPLOYEES, employees);
        JSONObject rating = writeRating(branch.getRating());
        for (String field : new String[]{RATING, REVIEW_COUNT, LATEST_REVIEWS}) {
            json.put(field, rating.get(field));
        }
        return json;
    }

    /** Μόνο τα πεδία που αλλάζουν στο κατάστημα όταν γράφεται μια νέα αξιολόγηση. */
    public static JSONObject writeRating(BranchRating rating) throws JSONException {
        JSONArray latest = new JSONArray();
        for (BranchReview review : rating.getLatest()) {
            latest.put(new JSONObject()
                    .put(AUTHOR, review.getAuthor())
                    .put(RATING, review.getRating())
                    .put(COMMENT, review.getComment())
                    .put(CREATED_AT, review.getCreatedAt().toString()));
        }
        return new JSONObject()
                .put(RATING, rating.getAverage())
                .put(REVIEW_COUNT, rating.getCount())
                .put(LATEST_REVIEWS, latest);
    }

    /** Μόνο όσα χρειάζεται μια κράτηση για να δείξει πού είναι το ραντεβού. */
    public static JSONObject writeSummary(Branch branch) throws JSONException {
        return writePlace(branch).put(PHOTO, branch.getCoverPhoto());
    }

    private static JSONObject writePlace(Branch branch) throws JSONException {
        return new JSONObject()
                .put(BRANCH_ID, branch.getId())
                .put(NAME, branch.getName())
                .put(ADDRESS, branch.getAddress())
                .put(LATITUDE, branch.getLocation().getLatitude())
                .put(LONGITUDE, branch.getLocation().getLongitude());
    }

    public static Branch readBranch(JSONObject json) throws JSONException {
        List<BranchService> services = new ArrayList<>();
        JSONArray serviceList = json.getJSONArray(SERVICES);
        for (int i = 0; i < serviceList.length(); i++) {
            JSONObject service = serviceList.getJSONObject(i);
            services.add(new BranchService(service.getInt(SERVICE_ID),
                    service.getInt(PRICE), service.getInt(DURATION)));
        }
        List<Employee> employees = new ArrayList<>();
        JSONArray employeeList = json.getJSONArray(EMPLOYEES);
        for (int i = 0; i < employeeList.length(); i++) {
            JSONObject employee = employeeList.getJSONObject(i);
            employees.add(new Employee(employee.getInt(EMPLOYEE_ID),
                    employee.getString(EMPLOYEE_NAME),
                    readIds(employee.getJSONArray(SERVICE_IDS)), readHours(employee)));
        }
        List<String> photos = new ArrayList<>();
        JSONArray photoList = json.getJSONArray(PHOTOS);
        for (int i = 0; i < photoList.length(); i++) {
            photos.add(photoList.getString(i));
        }
        PaymentPolicy.Type policy = PaymentPolicy.Type.valueOf(json.getString(PAYMENT_POLICY));
        return new Branch(json.getInt(BRANCH_ID), json.getInt(BUSINESS_ID),
                ServiceCategory.valueOf(json.getString(CATEGORY)), json.getString(NAME),
                json.getString(AREA), json.getString(ADDRESS),
                new GeoPoint(json.getDouble(LATITUDE), json.getDouble(LONGITUDE)),
                photos, readRating(json),
                new PaymentPolicy(policy, json.getInt(depositField(policy))),
                readHours(json), services, employees);
    }

    /** Στο patras.json λείπει, γιατί εκεί η βαθμολογία προκύπτει από τις επισκέψεις. */
    private static BranchRating readRating(JSONObject json) throws JSONException {
        if (!json.has(RATING)) {
            return BranchRating.none();
        }
        List<BranchReview> latest = new ArrayList<>();
        JSONArray reviews = json.getJSONArray(LATEST_REVIEWS);
        for (int i = 0; i < reviews.length(); i++) {
            JSONObject review = reviews.getJSONObject(i);
            latest.add(new BranchReview(review.getString(AUTHOR), review.getInt(RATING),
                    review.getString(COMMENT),
                    LocalDateTime.parse(review.getString(CREATED_AT))));
        }
        return new BranchRating(json.getDouble(RATING), json.getInt(REVIEW_COUNT), latest);
    }

    // ----- Ωράρια -----

    /**
     * Μία γραμμή για κάθε διάστημα, με όσες ημέρες το έχουν. Η Δευτέρα είναι η ημέρα 1. Στον πίνακα
     * WORKING_HOURS θα ήταν μία γραμμή ανά ημέρα, αλλά οι περισσότερες ημέρες είναι ίδιες.
     */
    private static JSONArray writeWeek(WorkingHours hours) throws JSONException {
        Map<String, JSONObject> rows = new LinkedHashMap<>();
        for (DayOfWeek day : DayOfWeek.values()) {
            for (TimeRange range : hours.on(day)) {
                String key = range.getStart() + "-" + range.getEnd();
                if (!rows.containsKey(key)) {
                    rows.put(key, writeRange(range).put(WEEKDAYS, new JSONArray()));
                }
                rows.get(key).getJSONArray(WEEKDAYS).put(day.getValue());
            }
        }
        return new JSONArray(rows.values());
    }

    /** Όσες ημερομηνίες διαφέρουν από την εβδομάδα. Μια κλειστή έχει μία γραμμή χωρίς ώρες. */
    private static JSONArray writeExceptions(WorkingHours hours) throws JSONException {
        JSONArray rows = new JSONArray();
        for (Map.Entry<LocalDate, List<TimeRange>> exception : hours.getExceptions().entrySet()) {
            String date = exception.getKey().toString();
            if (exception.getValue().isEmpty()) {
                rows.put(new JSONObject().put(DATE, date).put(IS_CLOSED, true));
            }
            for (TimeRange range : exception.getValue()) {
                rows.put(writeRange(range).put(DATE, date).put(IS_CLOSED, false));
            }
        }
        return rows;
    }

    private static JSONObject writeRange(TimeRange range) throws JSONException {
        return new JSONObject()
                .put(OPENS_AT, range.getStart().toString())
                .put(CLOSES_AT, range.getEnd().toString());
    }

    /** Το εβδομαδιαίο ωράριο μαζί με τις εξαιρέσεις του. */
    private static WorkingHours readHours(JSONObject json) throws JSONException {
        WorkingHours hours = readHolidays(json.getJSONArray(SPECIAL_HOURS));
        JSONArray week = json.getJSONArray(WORKING_HOURS);
        for (int i = 0; i < week.length(); i++) {
            JSONObject row = week.getJSONObject(i);
            for (int number : readIds(row.getJSONArray(WEEKDAYS))) {
                DayOfWeek day = DayOfWeek.of(number);
                hours = hours.withDay(day, append(hours.on(day), readRange(row)));
            }
        }
        return hours;
    }

    /** Μόνο οι ημερομηνίες που διαφέρουν, χωρίς καμία ώρα στην υπόλοιπη εβδομάδα. */
    static WorkingHours readHolidays(JSONArray exceptions) throws JSONException {
        WorkingHours hours = WorkingHours.empty();
        for (int i = 0; i < exceptions.length(); i++) {
            JSONObject row = exceptions.getJSONObject(i);
            LocalDate date = LocalDate.parse(row.getString(DATE));
            if (row.getBoolean(IS_CLOSED)) {
                hours = hours.withDate(date);
            } else {
                List<TimeRange> earlier = hours.isException(date)
                        ? hours.on(date) : new ArrayList<>();
                hours = hours.withDate(date, append(earlier, readRange(row)));
            }
        }
        return hours;
    }

    private static TimeRange readRange(JSONObject row) throws JSONException {
        return new TimeRange(LocalTime.parse(row.getString(OPENS_AT)),
                LocalTime.parse(row.getString(CLOSES_AT)));
    }

    private static TimeRange[] append(List<TimeRange> ranges, TimeRange range) {
        List<TimeRange> all = new ArrayList<>(ranges);
        all.add(range);
        return all.toArray(new TimeRange[0]);
    }

    // ----- Βοηθητικές μέθοδοι -----

    /** Ο πίνακας BRANCHES έχει άλλη στήλη για το ποσοστό και άλλη για το ποσό της προκαταβολής. */
    private static String depositField(PaymentPolicy.Type type) {
        return type == PaymentPolicy.Type.PERCENT ? "deposit_pct" : "deposit_cents";
    }

    private static Set<Integer> readIds(JSONArray json) throws JSONException {
        Set<Integer> ids = new HashSet<>();
        for (int i = 0; i < json.length(); i++) {
            ids.add(json.getInt(i));
        }
        return ids;
    }
}
