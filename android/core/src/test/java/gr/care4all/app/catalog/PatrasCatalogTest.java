package gr.care4all.app.catalog;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import org.json.JSONObject;
import org.junit.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import gr.care4all.app.booking.BookingLine;
import gr.care4all.app.booking.BookingRecord;
import gr.care4all.app.data.model.ApprovalStatus;
import gr.care4all.app.data.model.BookingStatus;
import gr.care4all.app.data.model.Branch;
import gr.care4all.app.data.model.BranchReview;
import gr.care4all.app.data.model.BranchService;
import gr.care4all.app.data.model.Business;
import gr.care4all.app.data.model.Employee;
import gr.care4all.app.data.model.GeoPoint;
import gr.care4all.app.data.model.Service;
import gr.care4all.app.data.model.ServiceCategory;
import gr.care4all.app.data.model.TimeRange;
import gr.care4all.app.search.ServiceArea;

/** Ελέγχει ότι ο εμπλουτισμένος κατάλογος είναι πλήρης και συνεπής, γραμμή προς γραμμή. */
public class PatrasCatalogTest {

    /** Η πρώτη κράτηση ενός πραγματικού χρήστη είναι η CA-2907 και η 2906 είναι του Άρη. */
    private static final int FIRST_USER_BOOKING = 2906;
    private static final int SPA = 41;
    private static final int PENDING_BRANCH = 45;

    private final CatalogData basic = CatalogData.load(CatalogChoice.BASIC);
    private final CatalogData patras = CatalogData.load(CatalogChoice.PATRAS);

    // ----- Μέγεθος -----

    @Test
    public void patras_hasTheSizeWrittenInTheReadme() {
        assertEquals(37, patras.getBusinesses().size());
        assertEquals(45, patras.getBranches().size());
        assertEquals(44, patras.getPublishedBranches().size());
        assertEquals(56, patras.getServices().size());
        assertEquals(275, patras.getVisits().size());
        int employees = 0;
        for (Branch branch : patras.getPublishedBranches()) {
            employees += branch.getEmployees().size();
        }
        assertEquals(90, employees);
    }

    @Test
    public void basic_staysWithTheElevenBranches() {
        assertEquals(11, basic.getPublishedBranches().size());
        assertTrue(basic.getVisits().isEmpty());
        assertTrue(basic.createPhoneAppointments(LocalDate.of(2026, 12, 27)).isEmpty());
    }

    /** Τα 11 αρχικά διαφέρουν μόνο στις αργίες και στο ότι η βαθμολογία έχει πια αξιολογήσεις. */
    @Test
    public void basicBranches_areTheSameInBothCatalogues() {
        for (Branch original : basic.getBranches()) {
            Branch copy = branch(original.getId());
            assertTrue(original.getName(), withoutHolidaysAndRating(original)
                    .similar(withoutHolidaysAndRating(copy)));
            assertEquals("Ίδια βαθμολογία με τα σχέδια: " + original.getName(),
                    original.getRating().getAverage(),
                    Math.round(copy.getRating().getAverage() * 10) / 10.0, 0.0001);
        }
    }

    // ----- Καταστήματα και επαγγελματίες -----

    @Test
    public void everyBranch_isConnectedToTheRestOfTheCatalogue() {
        Set<Integer> branchIds = new HashSet<>();
        Set<Integer> employeeIds = new HashSet<>();
        Set<String> places = new HashSet<>();
        for (Branch branch : patras.getBranches()) {
            String name = branch.getName();
            assertTrue(name, branchIds.add(branch.getId()));
            assertNotNull(name, business(branch.getBusinessId()));
            GeoPoint location = branch.getLocation();
            assertTrue(name, ServiceArea.contains(location));
            assertTrue("Ίδιο σημείο με άλλο: " + name,
                    places.add(location.getLatitude() + "," + location.getLongitude()));
            for (Employee employee : branch.getEmployees()) {
                assertTrue(name, employeeIds.add(employee.getId()));
                for (int serviceId : employee.getServiceIds()) {
                    assertNotNull(name + " " + serviceId, branch.findService(serviceId));
                }
            }
            for (BranchService service : branch.getServices()) {
                assertNotNull(name, serviceName(service.getServiceId()));
                assertTrue(name, isOfferedBySomeone(branch, service.getServiceId()));
                assertTrue(name, service.getPriceCents() >= 300);
                assertEquals(name, 0, service.getPriceCents() % 50);
                assertEquals(name, 0, service.getDurationMinutes() % 5);
                assertTrue(name, service.getDurationMinutes() <= 120);
            }
        }
    }

    @Test
    public void nobodyWorks_whileTheBranchIsClosed() {
        LocalDate first = LocalDate.of(2026, 9, 14);
        for (Branch branch : patras.getBranches()) {
            for (int day = 0; day < 240; day++) {
                LocalDate date = first.plusDays(day);
                for (Employee employee : branch.getEmployees()) {
                    for (TimeRange shift : employee.getSchedule().on(date)) {
                        assertTrue(branch.getName() + " " + date,
                                branch.isOpenDuring(date, shift.getStart(), shift.getEnd()));
                    }
                }
            }
        }
    }

    @Test
    public void everyCategoryAndService_isOfferedSomewhere() {
        Set<ServiceCategory> found = EnumSet.noneOf(ServiceCategory.class);
        for (Service service : patras.getServices()) {
            boolean offered = false;
            for (Branch branch : patras.getPublishedBranches()) {
                offered |= branch.findService(service.getId()) != null;
            }
            assertTrue(service.getName(), offered);
            found.addAll(service.getCategories());
        }
        assertEquals(EnumSet.allOf(ServiceCategory.class), found);
    }

    /** Ίδια φωτογραφία σε δύο κάρτες θα έδειχνε δύο καταστήματα σαν ένα. */
    @Test
    public void noPhoto_isUsedTwice() {
        Set<String> photos = new HashSet<>();
        for (Branch branch : patras.getBranches()) {
            assertFalse(branch.getName(), branch.getPhotos().isEmpty());
            for (String photo : branch.getPhotos()) {
                assertTrue(photo, photos.add(photo));
            }
        }
        assertEquals(76, photos.size());
    }

    // ----- Δημοσίευση -----

    @Test
    public void businessWithoutApproval_isHidden() {
        Branch pending = branch(PENDING_BRANCH);
        assertEquals(ApprovalStatus.PENDING, business(pending.getBusinessId()).getApproval());
        assertFalse(patras.getPublishedBranches().contains(pending));
        assertTrue("Λείπει μόνο η έγκριση",
                PublishRules.canBePublished(ApprovalStatus.APPROVED, pending));
        assertFalse(PublishRules.canBePublished(ApprovalStatus.REJECTED, pending));
    }

    @Test
    public void branchWithoutPhotoOrServices_isHidden() throws Exception {
        for (String field : new String[]{"photos", "services"}) {
            JSONObject json = CatalogJson.writeBranch(branch(1));
            json.getJSONArray(field).clear();
            assertFalse(field, PublishRules.canBePublished(
                    ApprovalStatus.APPROVED, CatalogJson.readBranch(json)));
        }
    }

    // ----- Αργίες -----

    @Test
    public void holidays_applyToAllUnlessTheBranchDecidedOtherwise() {
        LocalDate epiphany = LocalDate.of(2027, 1, 6);
        LocalDate newYearsEve = LocalDate.of(2026, 12, 31);
        Branch stoa = branch(1);
        assertTrue(stoa.getOpeningHours(epiphany).isEmpty());
        assertFalse("Το spa ανοίγει", branch(SPA).getOpeningHours(epiphany).isEmpty());

        // Την παραμονή η Στοά δουλεύει συνεχόμενα και μαζί της ο μοναδικός επαγγελματίας.
        LocalTime two = LocalTime.of(14, 0);
        assertTrue(stoa.isOpenDuring(newYearsEve, two, two.plusHours(2)));
        assertTrue(stoa.getEmployees().get(0).worksDuring(newYearsEve, two, two.plusHours(2)));
        assertFalse(stoa.isOpenDuring(newYearsEve, LocalTime.of(17, 0), LocalTime.of(18, 0)));
    }

    // ----- Επισκέψεις και αξιολογήσεις -----

    @Test
    public void everyVisit_couldHaveHappened() {
        Set<Integer> ids = new HashSet<>();
        Map<Integer, String> customers = new HashMap<>();
        Map<String, List<BookingLine>> daysOfPeople = new HashMap<>();
        for (BookingRecord visit : patras.getVisits()) {
            String label = "Επίσκεψη " + visit.id;
            assertTrue(label, ids.add(visit.id));
            assertTrue(label, visit.id < FIRST_USER_BOOKING);
            assertEquals(label, BookingStatus.COMPLETED, visit.status);
            assertTrue("Όχι δικός μας χρήστης: " + label, visit.customerId > 100);
            String known = customers.putIfAbsent(visit.customerId, visit.customerName);
            assertTrue(label, known == null || known.equals(visit.customerName));

            Branch branch = branch(visit.branchId);
            LocalDate date = visit.getStart().toLocalDate();
            LocalDateTime end = visit.lines.get(visit.lines.size() - 1).endsAt;
            assertTrue(label, visit.createdAt.isBefore(visit.getStart()));
            assertTrue(label, visit.review.createdAt.isAfter(end));
            assertTrue(label, visit.paidCents > 0 && visit.paidCents <= visit.totalCents);
            for (BookingLine line : visit.lines) {
                Employee employee = branch.findEmployee(line.employeeId);
                LocalTime start = line.startsAt.toLocalTime();
                LocalTime finish = line.endsAt.toLocalTime();
                assertTrue(label, employee.canPerform(line.serviceId));
                assertTrue(label, branch.isOpenDuring(date, start, finish));
                assertTrue(label, employee.worksDuring(date, start, finish));
                assertNoOverlap(label, daysOfPeople, "employee " + line.employeeId, line);
                assertNoOverlap(label, daysOfPeople, "customer " + visit.customerId, line);
            }
        }
    }

    /** Ο μέσος όρος και το πλήθος που βλέπει ο χρήστης προκύπτουν από επισκέψεις που υπάρχουν. */
    @Test
    public void ratings_comeFromTheVisits() {
        // Κανένα κείμενο δεν επαναλαμβάνεται, ούτε σε άλλο κατάστημα.
        Set<String> comments = new HashSet<>();
        for (Branch branch : patras.getPublishedBranches()) {
            int count = 0;
            int stars = 0;
            for (BookingRecord visit : patras.getVisits()) {
                if (visit.branchId == branch.getId()) {
                    count++;
                    stars += visit.review.rating;
                    assertTrue("Ίδιο κείμενο δύο φορές: " + visit.review.comment,
                            visit.review.comment.isEmpty() || comments.add(visit.review.comment));
                }
            }
            assertTrue(branch.getName(), count >= 4);
            assertEquals(branch.getName(), count, branch.getRating().getCount());
            assertEquals((double) stars / count, branch.getRating().getAverage(), 0.0001);
            LocalDateTime previous = LocalDateTime.MAX;
            for (BranchReview review : branch.getRating().getLatest()) {
                assertFalse("Πρώτα η πιο πρόσφατη", review.getCreatedAt().isAfter(previous));
                assertTrue(review.getAuthor(), review.getAuthor().endsWith("."));
                previous = review.getCreatedAt();
            }
        }
    }

    // ----- Βοηθητικές μέθοδοι -----

    private static void assertNoOverlap(String label, Map<String, List<BookingLine>> days,
                                        String person, BookingLine line) {
        List<BookingLine> sameDay = days.computeIfAbsent(
                person + " " + line.startsAt.toLocalDate(), key -> new ArrayList<>());
        for (BookingLine other : sameDay) {
            assertFalse(label, line.startsAt.isBefore(other.endsAt)
                    && other.startsAt.isBefore(line.endsAt));
        }
        sameDay.add(line);
    }

    private static JSONObject withoutHolidaysAndRating(Branch branch) {
        JSONObject json = CatalogJson.writeBranch(branch);
        for (String field : new String[]{"rating", "review_count", "latest_reviews",
                "special_hours"}) {
            json.remove(field);
        }
        for (Object employee : json.getJSONArray("employees")) {
            ((JSONObject) employee).remove("special_hours");
        }
        return json;
    }

    private static boolean isOfferedBySomeone(Branch branch, int serviceId) {
        for (Employee employee : branch.getEmployees()) {
            if (employee.canPerform(serviceId)) {
                return true;
            }
        }
        return false;
    }

    private String serviceName(int serviceId) {
        for (Service service : patras.getServices()) {
            if (service.getId() == serviceId) {
                return service.getName();
            }
        }
        return null;
    }

    private Branch branch(int id) {
        for (Branch branch : patras.getBranches()) {
            if (branch.getId() == id) {
                return branch;
            }
        }
        return null;
    }

    private Business business(int id) {
        for (Business business : patras.getBusinesses()) {
            if (business.getId() == id) {
                return business;
            }
        }
        return null;
    }
}
