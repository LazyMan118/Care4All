package gr.care4all.app.catalog;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static gr.care4all.app.testing.TestBranches.HAIRCUT;
import static gr.care4all.app.testing.TestBranches.range;

import org.json.JSONObject;
import org.junit.Test;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import gr.care4all.app.data.model.Branch;
import gr.care4all.app.data.model.BranchRating;
import gr.care4all.app.data.model.BranchReview;
import gr.care4all.app.data.model.Employee;
import gr.care4all.app.data.model.Service;
import gr.care4all.app.data.model.ServiceCategory;
import gr.care4all.app.data.model.WorkingHours;
import gr.care4all.app.search.SearchEngine;
import gr.care4all.app.search.SearchResult;
import gr.care4all.app.testing.TestBranches;

/** Ο κατάλογος μένει ίδιος όταν γίνει JSON και ξαναδιαβαστεί. */
public class CatalogJsonTest {

    @Test
    public void everyBranch_survivesTheTrip() {
        for (Branch branch : SampleData.createBranches()) {
            JSONObject json = CatalogJson.writeBranch(branch);
            Branch copy = read(branch);
            assertEquals(branch.getName(), json.similar(CatalogJson.writeBranch(copy)), true);
            assertEquals(branch.getPaymentPolicy().getValue(), copy.getPaymentPolicy().getValue());
            Employee first = copy.getEmployees().get(0);
            assertEquals(branch.getEmployees().get(0).getServiceIds(), first.getServiceIds());
        }
    }

    /** Αργίες, άδειες και αξιολογήσεις, που δεν υπάρχουν στον βασικό κατάλογο. */
    @Test
    public void specialHoursAndReviews_surviveTheTrip() {
        LocalDate christmas = LocalDate.of(2026, 12, 25);
        LocalDate newYearsEve = LocalDate.of(2026, 12, 31);
        BranchReview review = new BranchReview("Άρης Μ.", 4, "Ωραία",
                LocalDateTime.of(2026, 12, 1, 10, 30));
        Employee onLeave = new Employee(1, "Ανδρέας Λ.", Collections.singleton(HAIRCUT),
                WorkingHours.empty().withDate(newYearsEve));
        Branch copy = read(TestBranches.branch(1, 1, WorkingHours.empty()
                        .withDay(DayOfWeek.FRIDAY, range("09:00", "13:00"), range("17:00", "20:00"))
                        .withDate(christmas)
                        .withDate(newYearsEve, range("09:00", "12:00"), range("13:00", "16:00")),
                TestBranches.bothServices(), onLeave)
                .withRating(BranchRating.none().with(review)));

        assertTrue(copy.getOpeningHours(christmas).isEmpty());
        assertEquals(2, copy.getOpeningHours(christmas.plusWeeks(1)).size());
        assertEquals(LocalTime.of(13, 0), copy.getOpeningHours(newYearsEve).get(1).getStart());
        assertTrue(copy.getEmployees().get(0).getSchedule().isException(newYearsEve));
        BranchReview copiedReview = copy.getRating().getLatest().get(0);
        assertEquals(review.getAuthor(), copiedReview.getAuthor());
        assertEquals(review.getCreatedAt(), copiedReview.getCreatedAt());
        assertEquals(1, copy.getRating().getCount());
    }

    @Test
    public void everyService_survivesTheTrip() {
        for (Service service : SampleData.createServices()) {
            Service copy = CatalogJson.readService(
                    new JSONObject(CatalogJson.writeService(service).toString()));
            assertEquals(service.getShortName(), copy.getShortName());
            assertEquals(service.getDescription(), copy.getDescription());
            for (ServiceCategory category : ServiceCategory.values()) {
                assertEquals(service.belongsTo(category), copy.belongsTo(category));
            }
        }
    }

    /** Το σενάριο της αναφοράς πάνω σε καταστήματα που ήρθαν ως JSON. */
    @Test
    public void patrasSearch_findsTheSameResults() {
        List<Branch> copies = new ArrayList<>();
        for (Branch branch : SampleData.createBranches()) {
            copies.add(read(branch));
        }
        List<SearchResult> results = new SearchEngine().search(
                copies, TestBranches.patrasSearch(), TestBranches.noBookings()).getResults();
        assertEquals(2, results.size());
        assertEquals("Στοά Barber", results.get(0).getBranch().getName());
        assertEquals(LocalTime.of(18, 0), results.get(0).getStartTime());
        assertEquals("Σκάλα Barber", results.get(1).getBranch().getName());
        assertEquals(LocalTime.of(17, 30), results.get(1).getStartTime());
    }

    private static Branch read(Branch branch) {
        return CatalogJson.readBranch(
                new JSONObject(CatalogJson.writeBranch(branch).toString()));
    }
}
