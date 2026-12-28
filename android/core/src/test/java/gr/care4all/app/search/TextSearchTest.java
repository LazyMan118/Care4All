package gr.care4all.app.search;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;

public class TextSearchTest {

    @Test
    public void accentsCapitalsAndFinalSigma_areIgnored() {
        assertEquals("στοα barber", TextSearch.simplify(" ΣΤΟΆ Barber "));
        assertEquals("λωτοσ", TextSearch.simplify("Λωτός"));
        assertEquals("μποζαιτικα", TextSearch.simplify("Μποζαΐτικα"));
    }

    @Test
    public void greekAndEnglishKeyboard_giveTheSameWords() {
        assertEquals(TextSearch.wordsOf("Stoa Barber"), TextSearch.wordsOf("στοά barber"));
        assertEquals(TextSearch.wordsOf("rio"), TextSearch.wordsOf("Ρίο"));
        assertEquals(TextSearch.wordsOf("kourema"), TextSearch.wordsOf("κούρεμα"));
        assertEquals(TextSearch.wordsOf("psila alonia"), TextSearch.wordsOf("Ψηλά Αλώνια"));
    }

    @Test
    public void punctuation_separatesWords() {
        assertEquals(Arrays.asList("dim", "gounari", "patra"),
                TextSearch.wordsOf("Δημ. Γούναρη, Πάτρα"));
        assertEquals(Arrays.asList("aloi", "meli"), TextSearch.wordsOf("Αλόη & Μέλι"));
        assertEquals(Collections.emptyList(), TextSearch.wordsOf("  . , "));
    }
}
