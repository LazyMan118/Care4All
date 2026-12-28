package gr.care4all.app.search;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import org.junit.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Collections;

import gr.care4all.app.data.model.ServiceIds;

public class SearchCriteriaValidatorTest {

    private static final LocalDateTime NOW = LocalDateTime.of(2026, 12, 29, 16, 30);

    private final SearchCriteria valid = SearchCriteria.createDefault(NOW.toLocalDate())
            .withServiceIds(Collections.singleton(ServiceIds.MENS_HAIRCUT));

    @Test
    public void validCriteria_haveNoError() {
        assertNull(errorOf(valid));
    }

    @Test
    public void withoutServices() {
        assertEquals(SearchError.NO_SERVICES, errorOf(valid.withServiceIds(Collections.emptySet())));
    }

    @Test
    public void dateInThePast() {
        assertEquals(SearchError.DATE_IN_PAST, errorOf(valid.withDate(LocalDate.of(2026, 12, 28))));
    }

    @Test
    public void today_dependsOnTheCurrentTime() {
        SearchCriteria today = valid.withDate(NOW.toLocalDate());
        assertNull(errorOf(today.withStartTime(LocalTime.of(17, 0))));
        assertEquals(SearchError.START_TIME_PASSED, errorOf(today.withStartTime(LocalTime.of(16, 0))));
        assertNull("Δεν ζητήθηκε ώρα έναρξης", errorOf(today.withWholeDay()));
    }

    @Test
    public void endBeforeOrEqualToStart() {
        assertEquals(SearchError.INVALID_TIME_RANGE, errorOf(valid.withEndTime(LocalTime.of(16, 0))));
        assertEquals(SearchError.INVALID_TIME_RANGE, errorOf(valid.withEndTime(valid.getStartTime())));
    }

    @Test
    public void zeroRadiusOrCost() {
        assertEquals(SearchError.INVALID_RADIUS, errorOf(valid.withRadiusMeters(0)));
        assertEquals(SearchError.INVALID_MAX_COST, errorOf(valid.withMaxCostCents(0)));
    }

    @Test
    public void defaultDate_skipsSunday() {
        LocalDate saturday = LocalDate.of(2026, 12, 26);
        assertEquals(LocalDate.of(2026, 12, 28), SearchCriteria.createDefault(saturday).getDate());
    }

    private static SearchError errorOf(SearchCriteria criteria) {
        return SearchCriteriaValidator.findError(criteria, NOW);
    }
}
