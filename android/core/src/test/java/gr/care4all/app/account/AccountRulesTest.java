package gr.care4all.app.account;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.Collections;
import java.util.EnumSet;

import gr.care4all.app.data.model.User;

/** Οι έλεγχοι των φορμών του λογαριασμού. */
public class AccountRulesTest {

    @Test
    public void fullName_needsAtLeastTwoWords() {
        assertTrue(AccountRules.isFullName("Άρης Μάρκου"));
        assertTrue(AccountRules.isFullName("Άννα-Μαρία O'Neill"));
        assertFalse(AccountRules.isFullName("Άρης"));
        assertFalse(AccountRules.isFullName("Άρης 123"));
        assertFalse(AccountRules.isFullName(""));
    }

    @Test
    public void email_needsNameAndDomain() {
        assertTrue(AccountRules.isEmail("aris@example.com"));
        assertTrue(AccountRules.isEmail("a.b+c@mail.example.gr"));
        assertFalse(AccountRules.isEmail("aris@example"));
        assertFalse(AccountRules.isEmail("aris@example."));
        assertFalse(AccountRules.isEmail("aris example@example.com"));
        assertFalse(AccountRules.isEmail("@example.com"));
    }

    @Test
    public void phone_isStoredInInternationalForm() {
        assertEquals("+306941234567", AccountRules.cleanPhone("694 123 4567"));
        assertEquals("+306941234567", AccountRules.cleanPhone("0030 694-1234567"));
        assertEquals("+302610123456", AccountRules.cleanPhone("(2610) 123456"));
        assertEquals("", AccountRules.cleanPhone("  "));
        assertTrue(AccountRules.isPhone("+306941234567"));
        assertTrue(AccountRules.isPhone("+4915123456789"));
        assertFalse("Λείπει ένα ψηφίο", AccountRules.isPhone(AccountRules.cleanPhone("694123456")));
        assertFalse("Δεν αρχίζει από 2 ή 6",
                AccountRules.isPhone(AccountRules.cleanPhone("1941234567")));
    }

    @Test
    public void password_needsEightCharacters() {
        assertTrue(AccountRules.isPassword("οκτώχαρα"));
        assertFalse(AccountRules.isPassword("επτάχαρ"));
        assertFalse(AccountRules.isPassword("         "));
    }

    @Test
    public void signUp_reportsEveryWrongFieldTogether() {
        SignUpForm wrong = new SignUpForm("aris", "123", new ProfileForm("Άρης", "12", false));
        assertEquals(EnumSet.allOf(AccountField.class), wrong.findInvalidFields());
        SignUpForm right = new SignUpForm(" aris@example.com ", "δοκιμή δοκιμή",
                new ProfileForm("  Άρης   Μάρκου ", "", false));
        assertTrue(right.findInvalidFields().isEmpty());
        assertEquals("aris@example.com", right.getEmail());
    }

    @Test
    public void lastWord_isTheLastName() {
        ProfileForm form = new ProfileForm("Μαρία Ελένη Δήμου", "", true);
        assertEquals("Μαρία Ελένη", form.getFirstName());
        assertEquals("Δήμου", form.getLastName());
        assertNull(form.getPhone());
    }

    @Test
    public void profileChange_keepsIdEmailAndBusinesses() {
        User owner = new User(7, "Ελένη", "Ρήγα", "eleni@example.com", null, false,
                Collections.singleton(3));
        User changed = new ProfileForm("Ελένη Παππά", "6941234567", true).applyTo(owner);
        assertEquals(7, changed.getId());
        assertEquals("eleni@example.com", changed.getEmail());
        assertEquals("Ελένη Παππά", changed.getName());
        assertEquals("+306941234567", changed.getPhone());
        assertTrue(changed.hasAcceptedOffers());
        assertTrue(changed.ownsBusiness(3));
    }
}
