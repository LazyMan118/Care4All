package gr.care4all.app.ui.common;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

/** Πώς γράφονται τα ποσά και οι αποστάσεις. */
public class FormattersTest {

    /** Το \\u00A0 είναι κενό όπου δεν επιτρέπεται να αλλάξει η γραμμή. */
    @Test
    public void amountsAndDistances_stayTogetherWithTheirUnit() {
        assertEquals("21\u00A0€", Formatters.money(2100));
        assertEquals("2,30\u00A0€", Formatters.money(230));
        assertEquals("15,50\u00A0€ – 24\u00A0€", Formatters.moneyRange(1550, 2400));
        assertEquals("3\u00A0km", Formatters.distance(3000));
        assertEquals("0,4\u00A0km", Formatters.distance(395));
    }
}
