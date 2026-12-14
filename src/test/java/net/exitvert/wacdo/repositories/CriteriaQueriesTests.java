package net.exitvert.wacdo.repositories;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.Test;

import jakarta.persistence.criteria.CriteriaQuery;

class CriteriaQueriesTests {

    /**
     * No query at all reads as a count query.
     */
    @Test
    void readsANullQueryAsACountQuery() {
        assertThat(CriteriaQueries.isCountQuery(null)).isTrue();
    }

    /**
     * A query that counts the rows reads as a count query.
     */
    @Test
    void readsALongQueryAsACountQuery() {
        CriteriaQuery<Long> query = mock(CriteriaQuery.class);
        when(query.getResultType()).thenReturn(Long.class);

        assertThat(CriteriaQueries.isCountQuery(query)).isTrue();
    }

    /**
     * A query that returns rows reads as a listing query.
     */
    @Test
    void readsAnotherQueryAsAListingQuery() {
        CriteriaQuery<String> query = mock(CriteriaQuery.class);
        when(query.getResultType()).thenReturn(String.class);

        assertThat(CriteriaQueries.isCountQuery(query)).isFalse();
    }
}
