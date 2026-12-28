package gr.care4all.app.catalog;

import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.EnumSet;
import java.util.List;

import gr.care4all.app.data.model.Branch;
import gr.care4all.app.data.model.Service;
import gr.care4all.app.data.model.ServiceCategory;

/** Ελέγχει ότι τα υποθετικά δεδομένα είναι συνεπή μεταξύ τους. */
public class SampleDataTest {

    private final List<Service> services = SampleData.createServices();
    private final List<Branch> branches = SampleData.createBranches();

    /** Οι τέσσερις κατηγορίες του βασικού καταλόγου. Οι άλλες υπάρχουν μόνο στον μεγάλο. */
    @Test
    public void fourCategories_haveServicesThatSomeBranchOffers() {
        for (ServiceCategory category : EnumSet.range(
                ServiceCategory.BARBER, ServiceCategory.FACE)) {
            boolean found = false;
            for (Service service : services) {
                found |= service.belongsTo(category) && isOffered(service.getId());
            }
            assertTrue("Κατηγορία χωρίς διαθέσιμες υπηρεσίες: " + category, found);
        }
    }

    @Test
    public void everyServiceOfTheCatalog_isOfferedByAtLeastOneBranch() {
        for (Service service : services) {
            assertTrue(service.getName(), isOffered(service.getId()));
        }
    }

    private boolean isOffered(int serviceId) {
        for (Branch branch : branches) {
            if (branch.findService(serviceId) != null) {
                assertNotNull(branch.getName());
                return true;
            }
        }
        return false;
    }
}
