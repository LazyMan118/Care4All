package gr.care4all.app.ui;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

import gr.care4all.app.catalog.CatalogChoice;
import gr.care4all.app.catalog.CatalogData;
import gr.care4all.app.data.model.Service;
import gr.care4all.app.data.model.ServiceCategory;
import gr.care4all.app.ui.common.CategoryInfo;
import gr.care4all.app.ui.common.ServiceIcons;

/** Τα εικονίδια βοηθούν μόνο όταν διαφορετικές υπηρεσίες έχουν διαφορετικό σχέδιο. */
@RunWith(RobolectricTestRunner.class)
public class ServiceIconsTest {

    @Test
    public void everyCategory_hasItsOwnIcon() {
        Set<Integer> icons = new HashSet<>();
        for (ServiceCategory category : ServiceCategory.values()) {
            assertTrue(category.name(), icons.add(CategoryInfo.of(category).icon));
        }
    }

    /** Ίδιο σχέδιο επιτρέπεται μόνο όταν αλλάζει το ποιος ή το πού, όχι η ίδια η περιποίηση. */
    @Test
    public void onlySimilarServices_shareAnIcon() {
        Map<Integer, List<Integer>> services = new TreeMap<>();
        for (Service service : CatalogData.load(CatalogChoice.PATRAS).getServices()) {
            services.computeIfAbsent(ServiceIcons.forService(service), icon -> new ArrayList<>())
                    .add(service.getId());
        }
        Set<List<Integer>> shared = new HashSet<>();
        for (List<Integer> ids : services.values()) {
            if (ids.size() > 1) {
                ids.sort(null);
                shared.add(ids);
            }
        }
        Set<List<Integer>> expected = new HashSet<>();
        expected.add(Arrays.asList(1, 6));                      // Κούρεμα, ανδρικό και γυναικείο
        expected.add(Arrays.asList(20, 44));                    // Νυφικό χτένισμα και μακιγιάζ
        expected.add(Arrays.asList(36, 37, 38, 39, 40, 41));    // Αποτρίχωση σε άλλο σημείο
        expected.add(Arrays.asList(53, 54));                    // Τατουάζ, μικρό ή με συνεδρία
        assertEquals(expected, shared);
    }
}
