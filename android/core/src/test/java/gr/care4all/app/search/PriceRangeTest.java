package gr.care4all.app.search;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static gr.care4all.app.testing.TestBranches.BEARD;
import static gr.care4all.app.testing.TestBranches.HAIRCUT;
import static gr.care4all.app.testing.TestBranches.bothServices;
import static gr.care4all.app.testing.TestBranches.branch;
import static gr.care4all.app.testing.TestBranches.service;
import static gr.care4all.app.testing.TestBranches.services;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import gr.care4all.app.data.model.Branch;

/** Οι τιμές που βλέπει ο πελάτης δίπλα στο όριο κόστους. */
public class PriceRangeTest {

    private final List<Branch> branches = Arrays.asList(
            branch(1, 1, bothServices()),
            branch(2, 2, services(service(HAIRCUT, 1200, 25), service(BEARD, 950, 15))),
            branch(3, 3, services(service(HAIRCUT, 700, 15))));

    @Test
    public void totals_countOnlyBranchesWithAllServices() {
        PriceRange range = PriceRange.find(branches, ids(HAIRCUT, BEARD));
        assertEquals(1500, range.getLowestCents());
        assertEquals(2150, range.getHighestCents());
        assertEquals(700, PriceRange.find(branches, ids(HAIRCUT)).getLowestCents());
    }

    @Test
    public void unknownCombination_hasNoRange() {
        assertNull(PriceRange.find(branches, ids(HAIRCUT, 99)));
        assertNull(PriceRange.find(branches, Collections.emptySet()));
        assertNull(PriceRange.find(Collections.emptyList(), ids(HAIRCUT)));
    }

    private static Set<Integer> ids(Integer... ids) {
        return new HashSet<>(Arrays.asList(ids));
    }
}
