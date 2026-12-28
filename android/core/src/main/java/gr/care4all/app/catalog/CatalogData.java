package gr.care4all.app.catalog;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

import gr.care4all.app.booking.BookingRecord;
import gr.care4all.app.data.model.ApprovalStatus;
import gr.care4all.app.data.model.Branch;
import gr.care4all.app.data.model.Business;
import gr.care4all.app.data.model.Service;
import gr.care4all.app.search.BusyTime;

/**
 * Ένας ολόκληρος δοκιμαστικός κατάλογος. Τον ίδιο φορτώνουν η έκδοση demo στο κινητό και ο server
 * στην κεντρική βάση, άρα τα ίδια ids σημαίνουν παντού το ίδιο κατάστημα.
 */
public final class CatalogData {

    /** Για πόσες ημέρες από σήμερα υπάρχουν τηλεφωνικά ραντεβού. */
    static final int PHONE_DAYS = 14;

    private final List<Service> services;
    private final List<Business> businesses;
    private final List<Branch> branches;
    private final List<BookingRecord> visits;
    private final Map<Integer, Integer> phonePercents;

    CatalogData(List<Service> services, List<Business> businesses, List<Branch> branches,
                List<BookingRecord> visits, Map<Integer, Integer> phonePercents) {
        this.services = services;
        this.businesses = businesses;
        this.branches = branches;
        this.visits = visits;
        this.phonePercents = phonePercents;
    }

    /** Ο μεγάλος κατάλογος διαβάζεται από αρχεία, άρα δεν καλείται από το κύριο νήμα. */
    public static CatalogData load(CatalogChoice choice) {
        return choice == CatalogChoice.PATRAS ? PatrasCatalog.load()
                : new CatalogData(SampleData.createServices(), SampleData.createBusinesses(),
                        SampleData.createBranches(), Collections.emptyList(),
                        Collections.emptyMap());
    }

    public List<Service> getServices() {
        return services;
    }

    public List<Business> getBusinesses() {
        return businesses;
    }

    /** Όλα τα καταστήματα, ακόμη κι αν η επιχείρησή τους περιμένει έγκριση. */
    public List<Branch> getBranches() {
        return branches;
    }

    /** Όσα επιτρέπεται να δουν οι πελάτες. */
    public List<Branch> getPublishedBranches() {
        List<Branch> published = new ArrayList<>();
        for (Branch branch : branches) {
            if (PublishRules.canBePublished(getApproval(branch.getBusinessId()), branch)) {
                published.add(branch);
            }
        }
        return published;
    }

    private ApprovalStatus getApproval(int businessId) {
        for (Business business : businesses) {
            if (business.getId() == businessId) {
                return business.getApproval();
            }
        }
        return ApprovalStatus.PENDING;
    }

    /** Ολοκληρωμένες επισκέψεις φανταστικών πελατών, η καθεμία με την αξιολόγησή της. */
    public List<BookingRecord> getVisits() {
        return visits;
    }

    /** Οι ώρες που έχουν ήδη κλείσει από το τηλέφωνο στις επόμενες δύο εβδομάδες. */
    public List<BusyTime> createPhoneAppointments(LocalDate today) {
        List<BusyTime> appointments = new ArrayList<>();
        for (Branch branch : getPublishedBranches()) {
            int percent = phonePercents.getOrDefault(branch.getId(), 0);
            for (int day = 0; day < PHONE_DAYS; day++) {
                appointments.addAll(PhoneAppointments.create(
                        branch, percent, today.plusDays(day)));
            }
        }
        return appointments;
    }
}
