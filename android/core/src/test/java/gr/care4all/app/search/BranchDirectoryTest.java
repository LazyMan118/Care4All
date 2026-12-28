package gr.care4all.app.search;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;

import gr.care4all.app.catalog.CatalogChoice;
import gr.care4all.app.catalog.CatalogData;
import gr.care4all.app.data.model.Branch;
import gr.care4all.app.data.model.GeoPoint;
import gr.care4all.app.data.model.ServiceCategory;

/** Ο κατάλογος «Όλα τα καταστήματα»: ταξινόμηση και κατηγορίες. */
public class BranchDirectoryTest {

    private static final SearchOrigin SQUARE = SearchOrigin.DEFAULT;
    private static final SearchOrigin RIO =
            SearchOrigin.address("Ρίο", new GeoPoint(38.3000, 21.7800));

    private final List<Branch> basic = CatalogData.load(CatalogChoice.BASIC).getPublishedBranches();
    private final List<Branch> patras =
            CatalogData.load(CatalogChoice.PATRAS).getPublishedBranches();

    @Test
    public void noBranchIsLeftOut() {
        for (BranchSort sort : BranchSort.values()) {
            assertEquals(11, BranchDirectory.list(basic, null, sort, SQUARE).size());
            List<Branch> listed = BranchDirectory.list(patras, null, sort, SQUARE);
            assertEquals(44, listed.size());
            assertEquals(new HashSet<>(patras), new HashSet<>(listed));
        }
    }

    @Test
    public void distance_dependsOnTheOrigin() {
        List<String> fromSquare = names(BranchDirectory.list(
                basic, null, BranchSort.SHORTEST_DISTANCE, SQUARE));
        assertEquals("Άνθος Nails", fromSquare.get(0));
        assertEquals("Ρίο Barber", fromSquare.get(10));
        assertEquals("Ρίο Barber", names(BranchDirectory.list(
                basic, null, BranchSort.SHORTEST_DISTANCE, RIO)).get(0));
    }

    /** Τα 4,9 είναι δύο: προηγείται όποιο έχει τις περισσότερες αξιολογήσεις. */
    @Test
    public void rating_putsMoreReviewsFirstWhenEqual() {
        assertEquals(Arrays.asList("Σκάλα Barber", "Άνθος Nails", "Στοά Barber", "Μωβ Hair Studio",
                        "Μόλος Grooming", "Ρίο Barber", "Λωτός Skin Care", "Ψηλαλώνια Barber",
                        "Αγία Σοφία Cuts", "Φάρος Κέντρο", "Φάρος Αγυιά"),
                names(BranchDirectory.list(basic, null, BranchSort.BEST_RATING, SQUARE)));

        List<Branch> rated = BranchDirectory.list(patras, null, BranchSort.BEST_RATING, SQUARE);
        for (int i = 1; i < rated.size(); i++) {
            long before = Math.round(rated.get(i - 1).getRating().getAverage() * 10);
            long after = Math.round(rated.get(i).getRating().getAverage() * 10);
            assertTrue(before > after || (before == after && rated.get(i - 1).getRating().getCount()
                    >= rated.get(i).getRating().getCount()));
        }
    }

    @Test
    public void name_ignoresAccents() {
        assertEquals(Arrays.asList("Αγία Σοφία Cuts", "Άνθος Nails", "Λωτός Skin Care",
                        "Μόλος Grooming", "Μωβ Hair Studio", "Ρίο Barber", "Σκάλα Barber",
                        "Στοά Barber", "Φάρος Αγυιά", "Φάρος Κέντρο", "Ψηλαλώνια Barber"),
                names(BranchDirectory.list(basic, null, BranchSort.NAME, SQUARE)));
    }

    @Test
    public void category_keepsOnlyItsBranches() {
        assertEquals(Arrays.asList("Αλμύρα Spa", "Βαθιά Ανάσα Κέντρο", "Βαθιά Ανάσα Ρίο",
                        "Ζεστή Πέτρα Hammam"),
                names(BranchDirectory.list(
                        patras, ServiceCategory.MASSAGE, BranchSort.NAME, SQUARE)));
        assertTrue(BranchDirectory.list(
                basic, ServiceCategory.MASSAGE, BranchSort.NAME, SQUARE).isEmpty());
    }

    @Test
    public void categories_areOnlyThoseWithBranches() {
        assertEquals(Arrays.asList(ServiceCategory.BARBER, ServiceCategory.HAIR,
                ServiceCategory.NAILS, ServiceCategory.FACE), BranchDirectory.categoriesOf(basic));
        assertEquals(Arrays.asList(ServiceCategory.values()),
                BranchDirectory.categoriesOf(patras));
    }

    private static List<String> names(List<Branch> branches) {
        List<String> names = new ArrayList<>();
        for (Branch branch : branches) {
            names.add(branch.getName());
        }
        return names;
    }
}
