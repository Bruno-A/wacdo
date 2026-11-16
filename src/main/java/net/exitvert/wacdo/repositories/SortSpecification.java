package net.exitvert.wacdo.repositories;

import java.util.function.BiFunction;

import org.springframework.data.jpa.domain.Specification;

import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Expression;
import jakarta.persistence.criteria.Root;

/**
 * The ordering of a listing, carried by the specification rather than by the page request.
 *
 * <p>A page request can only sort on a column, which is not enough for an ordering that
 * ignores the case and the accents. The order is therefore applied by the specification, which
 * leaves the count query alone: an ORDER BY on an aggregate is rejected by PostgreSQL.
 */
public final class SortSpecification {

    private SortSpecification() {
    }

    /**
     * A specification sorting the listing on the given column.
     *
     * @param column the column to sort on, expressed against the root of the query
     */
    public static <T> Specification<T> byFoldedColumn(
            BiFunction<Root<T>, CriteriaBuilder, Expression<String>> column) {
        return (root, query, builder) -> {
            if (!isCountQuery(query)) {
                query.orderBy(builder.asc(column.apply(root, builder)));
            }
            return builder.conjunction();
        };
    }

    /** Whether the query counts the rows instead of returning them. */
    private static boolean isCountQuery(CriteriaQuery<?> query) {
        return query == null || Long.class.equals(query.getResultType());
    }
}
