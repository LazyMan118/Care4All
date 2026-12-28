package gr.care4all.app.search;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import gr.care4all.app.catalog.CatalogChoice;
import gr.care4all.app.catalog.CatalogData;
import gr.care4all.app.data.model.Branch;
import gr.care4all.app.data.model.Service;
import gr.care4all.app.data.model.ServiceCategory;

/** Η ενιαία αναζήτηση πάνω στα πραγματικά δεδομένα των δύο καταλόγων. */
public class CatalogSearchTest {

    private final CatalogSearch basic = searchIn(CatalogChoice.BASIC);
    private final CatalogSearch patras = searchIn(CatalogChoice.PATRAS);

    // ----- Τα παραδείγματα που ζητήθηκαν -----

    @Test
    public void partOfName_findsOnlyThatBranch() {
        for (CatalogSearch search : Arrays.asList(basic, patras)) {
            for (String text : Arrays.asList("στοα", "ΣΤΟΆ", "Στοά Barber", "stoa", " στοά  bar")) {
                CatalogMatches matches = search.find(text);
                assertEquals(text, Collections.singletonList("Στοά Barber"), branches(matches));
                assertEquals(text, Collections.emptyList(), services(matches));
            }
        }
    }

    @Test
    public void barber_findsBarbershopsWithNamesFirst() {
        List<String> found = branches(basic.find("barber"));
        assertEquals(Arrays.asList("Στοά Barber", "Σκάλα Barber", "Ψηλαλώνια Barber", "Ρίο Barber"),
                found.subList(0, 4));
        assertEquals("Και όσα κουρεία δεν γράφουν «Barber» στο όνομά τους", 8, found.size());

        for (Branch branch : patras.find("barber").getBranches()) {
            assertEquals(ServiceCategory.BARBER, branch.getCategory());
        }
        assertEquals(12, patras.find("barber").getBranches().size());
        assertTrue(patras.find("barber").getServices().isEmpty());
    }

    @Test
    public void haircut_findsServicesOnly() {
        assertEquals(Arrays.asList("Ανδρικό κούρεμα", "Γυναικείο κούρεμα"),
                services(basic.find("κούρεμα")));
        assertEquals(Arrays.asList("Ανδρικό κούρεμα", "Γυναικείο κούρεμα", "Παιδικό κούρεμα",
                "Κούρεμα με μηχανή", "Κούρεμα fade"), services(patras.find("ΚΟΥΡΕΜΑ")));
        assertTrue(patras.find("κούρεμα").getBranches().isEmpty());
    }

    @Test
    public void nails_findServicesAndBranches() {
        assertEquals(Arrays.asList("Μανικιούρ", "Πεντικιούρ"), services(basic.find("νυχια")));
        assertEquals(Collections.singletonList("Άνθος Nails"), branches(basic.find("νυχια")));

        CatalogMatches found = patras.find("νύχια");
        // Πρώτη η υπηρεσία που έχει τη λέξη στο όνομά της και μετά οι υπόλοιπες της κατηγορίας.
        assertEquals("Τεχνητά νύχια με τζελ", services(found).get(0));
        assertEquals(8, found.getServices().size());
        assertEquals(Arrays.asList("Άνθος Nails", "Κοχύλι Κέντρο", "Κοχύλι Παραλία",
                "Πινελάκι Nail Art", "Ροζ Βότσαλο", "Βηματάκι Foot Spa"), branches(found));
    }

    @Test
    public void area_findsItsBranchesAndNotEveryHairdresser() {
        assertEquals(Collections.singletonList("Ρίο Barber"), branches(basic.find("Ρίο")));
        for (String text : Arrays.asList("Ρίο", "ριο", "RIO")) {
            CatalogMatches found = patras.find(text);
            // Το αμφιθέατρο έχει το Ρίο μόνο στη διεύθυνσή του, γι' αυτό είναι τελευταίο.
            assertEquals(text, Arrays.asList("Ρίο Barber", "Δροσοσταλίδα Ρίο", "Βαθιά Ανάσα Ρίο",
                    "Αμφιθέατρο Cuts"), branches(found));
            assertEquals(text, Collections.emptyList(), services(found));
        }
    }

    // ----- Υπόλοιποι κανόνες -----

    @Test
    public void address_findsBranch() {
        assertEquals(Collections.singletonList("Σκάλα Barber"), branches(patras.find("Ρούφου")));
        assertEquals(Arrays.asList("Ψηλαλώνια Barber", "Πινελάκι Nail Art"),
                branches(patras.find("πλατεία ψηλαλωνίων")));
        assertEquals(Arrays.asList("Άνθος Nails", "Χρωματιστή Πέμπτη"),
                branches(patras.find("Ρηγα Φεραιου")));
    }

    /** Το «νύχια» είναι και θέμα υπηρεσίας. Το «κουρείο» λέει μόνο πού θέλει να πάει κάποιος. */
    @Test
    public void everyCategory_isFoundInGreekAndEnglish() {
        String[][] topics = {{}, {"μαλλιά", "hair"}, {"νύχια", "nails"}, {"αισθητική", "facial"},
                {"φρύδια", "eyebrows"}, {"αποτρίχωση", "waxing"}, {"μακιγιάζ", "makeup"},
                {"μασάζ", "massage"}, {"τατουάζ", "tattoo"}};
        String[][] branchTypes = {{"κουρείο", "barbershop"}, {"κομμωτήρια", "hairdresser"}, {},
                {"αισθητικός"}, {}, {}, {}, {}, {}};
        for (ServiceCategory category : ServiceCategory.values()) {
            for (String text : topics[category.ordinal()]) {
                assertFalse(text, patras.find(text).getServices().isEmpty());
                assertFindsOnlyBranchesOf(category, text);
            }
            for (String text : branchTypes[category.ordinal()]) {
                assertTrue(text, patras.find(text).getServices().isEmpty());
                assertFindsOnlyBranchesOf(category, text);
            }
        }
    }

    private void assertFindsOnlyBranchesOf(ServiceCategory category, String text) {
        List<Branch> found = patras.find(text).getBranches();
        assertFalse(text, found.isEmpty());
        for (Branch branch : found) {
            assertEquals(text, category, branch.getCategory());
        }
    }

    @Test
    public void categoryAndArea_canBeCombined() {
        assertEquals(Arrays.asList("Ρίο Barber", "Αμφιθέατρο Cuts"),
                branches(patras.find("barber ριο")));
        assertEquals("Το «στο» δεν είναι η αρχή της Στοάς",
                Arrays.asList("Ρίο Barber", "Αμφιθέατρο Cuts"),
                branches(patras.find("κουρείο στο Ρίο")));
        assertEquals("Μια άγνωστη λέξη δεν αδειάζει τα αποτελέσματα",
                Arrays.asList("Ρίο Barber", "Αμφιθέατρο Cuts"),
                branches(patras.find("καλό κουρείο Ρίο")));
    }

    @Test
    public void twoServices_areBothFound() {
        assertEquals(Arrays.asList("Ανδρικό κούρεμα", "Περιποίηση γενειάδας", "Γυναικείο κούρεμα"),
                services(basic.find("κούρεμα και γένια")));
    }

    @Test
    public void insideOfWord_isSearchedOnlyWhenNothingStartsLikeThis() {
        assertEquals(Collections.singletonList("Ψηλαλώνια Barber"),
                branches(basic.find("λώνια")));
        assertEquals(Arrays.asList("Ανδρικό κούρεμα", "Γυναικείο κούρεμα"),
                services(basic.find("ρεμα")));
        assertEquals(Arrays.asList("Δροσοσταλίδα Άνω Πόλη", "Δροσοσταλίδα Ρίο"),
                branches(patras.find("σταλίδα")));
    }

    /** Στην επιλογή υπηρεσιών ισχύει ό,τι και πριν: αρκεί η αρχή μιας λέξης του ονόματος. */
    @Test
    public void startOfAnyWord_findsTheService() {
        for (CatalogChoice choice : CatalogChoice.values()) {
            List<Service> all = CatalogData.load(choice).getServices();
            CatalogSearch search = new CatalogSearch(all, Collections.emptyList());
            for (Service service : all) {
                for (String word : service.getName().split(" ")) {
                    for (int length = 1; length <= word.length(); length++) {
                        String text = word.substring(0, length);
                        assertTrue(text + " / " + service.getName(),
                                search.find(text).getServices().contains(service));
                    }
                }
            }
        }
    }

    @Test
    public void unknownText_findsNothing() {
        for (String text : Arrays.asList("ξενοδοχείο", "xyz", "12345", "", "  ", "&")) {
            assertTrue(text, basic.find(text).isEmpty());
            assertTrue(text, patras.find(text).isEmpty());
        }
    }

    /** Η επιχείρηση που περιμένει έγκριση δεν υπάρχει στα δημοσιευμένα, άρα ούτε εδώ. */
    @Test
    public void unpublishedBranch_isNeverFound() {
        assertTrue(patras.find("Καινούρια Όψη").getBranches().isEmpty());
    }

    // ----- Βοηθητικές μέθοδοι -----

    private static CatalogSearch searchIn(CatalogChoice choice) {
        CatalogData catalog = CatalogData.load(choice);
        return new CatalogSearch(catalog.getServices(), catalog.getPublishedBranches());
    }

    private static List<String> services(CatalogMatches matches) {
        List<String> names = new ArrayList<>();
        for (Service service : matches.getServices()) {
            names.add(service.getName());
        }
        return names;
    }

    private static List<String> branches(CatalogMatches matches) {
        List<String> names = new ArrayList<>();
        for (Branch branch : matches.getBranches()) {
            names.add(branch.getName());
        }
        return names;
    }
}
