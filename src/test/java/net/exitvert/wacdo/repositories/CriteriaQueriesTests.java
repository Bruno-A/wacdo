package net.exitvert.wacdo.repositories;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.Test;

import jakarta.persistence.criteria.CriteriaQuery;

class CriteriaQueriesTests {

    @Test
    void readsANullQueryAsACountQuery() {
        assertThat(CriteriaQueries.isCountQuery(null)).isTrue();
    }

    @Test
    void readsALongQueryAsACountQuery() {
        CriteriaQuery<Long> query = mock(CriteriaQuery.class);
        when(query.getResultType()).thenReturn(Long.class);

        assertThat(CriteriaQueries.isCountQuery(query)).isTrue();
    }

    @Test
    void readsAnotherQueryAsAListingQuery() {
        CriteriaQuery<String> query = mock(CriteriaQuery.class);
        when(query.getResultType()).thenReturn(String.class);

        assertThat(CriteriaQueries.isCountQuery(query)).isFalse();
    }
}
