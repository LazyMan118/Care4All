package gr.care4all.app.data.model;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

import java.time.LocalDateTime;

public class BranchRatingTest {

    @Test
    public void everyReview_changesAverageAndCount() {
        BranchRating rating = BranchRating.none().with(review(5)).with(review(4)).with(review(3));
        assertEquals(4.0, rating.getAverage(), 0.0001);
        assertEquals(3, rating.getCount());
        assertEquals("Η πιο πρόσφατη είναι πρώτη", 3, rating.getLatest().get(0).getRating());
    }

    @Test
    public void onlyTheLatest_areKept() {
        BranchRating rating = BranchRating.none().with(review(1));
        for (int i = 0; i < BranchRating.LATEST_LIMIT; i++) {
            rating = rating.with(review(5));
        }
        assertEquals(BranchRating.LATEST_LIMIT, rating.getLatest().size());
        assertEquals(BranchRating.LATEST_LIMIT + 1, rating.getCount());
        assertEquals("Η παλιά μετρά ακόμη στον μέσο όρο", 101 / 21.0, rating.getAverage(), 0.0001);
    }

    private static BranchReview review(int stars) {
        return new BranchReview("Άρης Μ.", stars, "", LocalDateTime.of(2026, 12, 1, 10, 0));
    }
}
