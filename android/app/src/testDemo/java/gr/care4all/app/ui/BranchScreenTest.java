package gr.care4all.app.ui;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static gr.care4all.app.testing.Screens.click;
import static gr.care4all.app.testing.Screens.count;
import static gr.care4all.app.testing.Screens.isVisible;
import static gr.care4all.app.testing.Screens.open;
import static gr.care4all.app.testing.Screens.row;
import static gr.care4all.app.testing.Screens.rowText;
import static gr.care4all.app.testing.Screens.text;
import static gr.care4all.app.testing.Screens.waitForText;
import static gr.care4all.app.testing.Screens.waitUntil;
import static gr.care4all.app.testing.TestBranches.patrasSearch;

import android.widget.RatingBar;
import android.widget.TextView;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.android.controller.ActivityController;

import gr.care4all.app.R;
import gr.care4all.app.catalog.CatalogChoice;
import gr.care4all.app.data.repository.DemoUsers;
import gr.care4all.app.data.repository.RepositoryProvider;
import gr.care4all.app.testing.TestUsers;
import gr.care4all.app.ui.bookings.ReviewActivity;
import gr.care4all.app.ui.branch.BranchActivity;

/** Αξιολογήσεις και ειδικά ωράρια στη σελίδα ενός καταστήματος (Robolectric, όχι κινητό). */
@RunWith(RobolectricTestRunner.class)
public class BranchScreenTest {

    private static final int SKALA = 2;
    private static final int DEMO_VISIT = 2906;

    @Test
    public void reviews_showThreeUntilTheUserAsksForMore() {
        ActivityController<BranchActivity> controller = openSkala();
        BranchActivity branch = controller.get();
        RepositoryProvider.getSettingsRepository().setCatalogChoice(CatalogChoice.PATRAS);
        waitForText(branch, R.id.ratingText, "4,9 · 10 αξιολογήσεις");
        waitUntil(() -> count(branch, R.id.reviewsList) == 3);
        // Μόνο το μικρό όνομα και το αρχικό, ποτέ ολόκληρο το επώνυμο.
        String author = rowText(branch, R.id.reviewsList, 0, R.id.authorText);
        assertEquals(author, '.', author.charAt(author.length() - 1));

        click(branch, R.id.moreReviewsButton);
        waitUntil(() -> count(branch, R.id.reviewsList) == 10);
        assertFalse(isVisible(branch, R.id.moreReviewsButton));

        BranchActivity rotated = controller.recreate().get();
        waitUntil(() -> count(rotated, R.id.reviewsList) == 10);
    }

    /** Ο βασικός κατάλογος έχει μόνο τους μέσους όρους των σχεδίων, χωρίς κείμενα. */
    @Test
    public void ownReview_isAddedToTheBranchWithShortName() {
        BranchActivity branch = openSkala().get();
        waitForText(branch, R.id.ratingText, "4,9 · 128 αξιολογήσεις");
        assertFalse(isVisible(branch, R.id.reviewsSection));

        TestUsers.signIn(DemoUsers.ARIS);
        ReviewActivity review = open(ReviewActivity.class, ReviewActivity.createIntent(
                RuntimeEnvironment.getApplication(), DEMO_VISIT)).get();
        waitForText(review, R.id.publicNoteText, "Στη σελίδα του καταστήματος θα φαίνονται"
                + " τα αστέρια, το σχόλιο και το όνομα «Άρης Μ.».");
        ((RatingBar) review.findViewById(R.id.ratingBar)).setRating(4);
        ((TextView) review.findViewById(R.id.commentInput)).setText("Ωραίο κούρεμα.");
        click(review, R.id.submitButton);

        waitForText(branch, R.id.ratingText, "4,9 · 129 αξιολογήσεις");
        waitUntil(() -> count(branch, R.id.reviewsList) == 1);
        assertEquals("Άρης Μ.", rowText(branch, R.id.reviewsList, 0, R.id.authorText));
        assertEquals("Ωραίο κούρεμα.", rowText(branch, R.id.reviewsList, 0, R.id.commentText));
        assertEquals("4 από 5 αστέρια", row(branch, R.id.reviewsList, 0)
                .findViewById(R.id.ratingBar).getContentDescription().toString());
        assertFalse(isVisible(branch, R.id.moreReviewsButton));
    }

    @Test
    public void holidays_areListedUnderTheHoursOfTheDay() {
        BranchActivity branch = openSkala().get();
        waitForText(branch, R.id.hoursText, "Τρίτη 09:00 – 14:00 / 17:30 – 21:00");
        assertFalse(isVisible(branch, R.id.specialDaysText));

        RepositoryProvider.getSettingsRepository().setCatalogChoice(CatalogChoice.PATRAS);
        waitForText(branch, R.id.specialDaysText, "Πέμπτη 31 Δεκ 09:00 – 16:00\n"
                + "Παρασκευή 1 Ιαν κλειστά\nΤετάρτη 6 Ιαν κλειστά");
        assertEquals("Τρίτη 09:00 – 14:00 / 17:30 – 21:00", text(branch, R.id.hoursText));
    }

    private static ActivityController<BranchActivity> openSkala() {
        return open(BranchActivity.class, BranchActivity.createIntent(
                RuntimeEnvironment.getApplication(), SKALA, patrasSearch()));
    }
}
