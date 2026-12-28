package gr.care4all.app.data.model;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

/**
 * Ένα κατάστημα, δηλαδή ένα υποκατάστημα επιχείρησης (πίνακας BRANCHES).
 * Δύο υποκαταστήματα της ίδιας επιχείρησης έχουν ίδιο businessId αλλά διαφορετικό id.
 */
public class Branch {

    private final int id;
    private final int businessId;
    private final ServiceCategory category;
    private final String name;
    private final String area;
    private final String address;
    private final GeoPoint location;
    private final List<String> photos;
    private final BranchRating rating;
    private final PaymentPolicy paymentPolicy;
    private final WorkingHours openingHours;
    private final List<BranchService> services;
    private final List<Employee> employees;

    public Branch(int id, int businessId, ServiceCategory category, String name, String area,
                  String address, GeoPoint location, List<String> photos, BranchRating rating,
                  PaymentPolicy paymentPolicy, WorkingHours openingHours,
                  List<BranchService> services, List<Employee> employees) {
        this.id = id;
        this.businessId = businessId;
        this.category = category;
        this.name = name;
        this.area = area;
        this.address = address;
        this.location = location;
        this.photos = photos;
        this.rating = rating;
        this.paymentPolicy = paymentPolicy;
        this.openingHours = openingHours;
        this.services = services;
        this.employees = employees;
    }

    public int getId() {
        return id;
    }

    public int getBusinessId() {
        return businessId;
    }

    /** Η κύρια κατηγορία του καταστήματος, π.χ. BARBER για ένα κουρείο. */
    public ServiceCategory getCategory() {
        return category;
    }

    public String getName() {
        return name;
    }

    /** Η σύντομη περιοχή για τις λίστες, π.χ. «Άνω Πόλη». */
    public String getArea() {
        return area;
    }

    public String getAddress() {
        return address;
    }

    public GeoPoint getLocation() {
        return location;
    }

    /** Τα ονόματα των φωτογραφιών του (πίνακας BRANCH_IMAGES), με τη σειρά που φαίνονται. */
    public List<String> getPhotos() {
        return photos;
    }

    /** Η πρώτη φωτογραφία, για τις κάρτες των λιστών, ή κενό κείμενο αν δεν υπάρχει καμία. */
    public String getCoverPhoto() {
        return photos.isEmpty() ? "" : photos.get(0);
    }

    public BranchRating getRating() {
        return rating;
    }

    /** Το ίδιο κατάστημα με άλλη βαθμολογία, π.χ. μετά από μια νέα αξιολόγηση. */
    public Branch withRating(BranchRating newRating) {
        return new Branch(id, businessId, category, name, area, address, location, photos,
                newRating, paymentPolicy, openingHours, services, employees);
    }

    /** Το ίδιο κατάστημα με άλλο ωράριο και άλλες βάρδιες. */
    public Branch withHours(WorkingHours newHours, List<Employee> newEmployees) {
        return new Branch(id, businessId, category, name, area, address, location, photos, rating,
                paymentPolicy, newHours, services, newEmployees);
    }

    public PaymentPolicy getPaymentPolicy() {
        return paymentPolicy;
    }

    /** Οι ώρες λειτουργίας της ημέρας. Κενή λίστα σημαίνει ότι είναι κλειστό. */
    public List<TimeRange> getOpeningHours(LocalDate date) {
        return openingHours.on(date);
    }

    public WorkingHours getOpeningHours() {
        return openingHours;
    }

    /** Αν είναι ανοιχτό σε ολόκληρο το διάστημα. */
    public boolean isOpenDuring(LocalDate date, LocalTime start, LocalTime end) {
        return openingHours.contains(date, start, end);
    }

    public List<BranchService> getServices() {
        return services;
    }

    public List<Employee> getEmployees() {
        return employees;
    }

    /** Επιστρέφει την τιμή και τη διάρκεια της υπηρεσίας εδώ ή null αν δεν προσφέρεται. */
    public BranchService findService(int serviceId) {
        for (BranchService service : services) {
            if (service.getServiceId() == serviceId) {
                return service;
            }
        }
        return null;
    }

    /** Οι ζητούμενες υπηρεσίες με τις τιμές του καταστήματος ή null αν λείπει έστω και μία. */
    public List<BranchService> findAllServices(Collection<Integer> serviceIds) {
        List<BranchService> found = new ArrayList<>();
        for (int serviceId : serviceIds) {
            BranchService service = findService(serviceId);
            if (service == null) {
                return null;
            }
            found.add(service);
        }
        return found;
    }

    public Employee findEmployee(int employeeId) {
        for (Employee employee : employees) {
            if (employee.getId() == employeeId) {
                return employee;
            }
        }
        return null;
    }
}
