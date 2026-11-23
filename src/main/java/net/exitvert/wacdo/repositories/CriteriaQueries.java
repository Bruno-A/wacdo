package net.exitvert.wacdo.repositories;

import jakarta.persistence.criteria.CriteriaQuery;

/**
 * The helpers shared by the specifications of the repositories.
 */
public final class CriteriaQueries {

    private CriteriaQueries() {
    }

    /**
     * Whether the query counts the rows instead of returning them.
     *
     * <p>A count query and a listing query are not the same query: the specifications that only
     * make sense on a listing — a fetch join, an ordering — have to leave the count alone.
     *
     * @param query the query being built
     * @return {@code true} when the query counts the rows
     */
    public static boolean isCountQuery(CriteriaQuery<?> query) {
        return query == null || Long.class.equals(query.getResultType());
    }
}
