package net.exitvert.wacdo.repositories;

import java.util.List;
import java.util.function.BiFunction;

import org.springframework.data.jpa.domain.Specification;

import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Expression;
import jakarta.persistence.criteria.Order;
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
     * @param <T>    the type of the rows of the listing
     * @param column the column to sort on, expressed against the root of the query
     * @return the specification sorting the listing on the given column
     */
    public static <T> Specification<T> byFoldedColumn(
            BiFunction<Root<T>, CriteriaBuilder, Expression<String>> column) {
        return byFoldedColumns((root, builder) -> List.of(column.apply(root, builder)));
    }

    /**
     * A specification sorting the listing on the given columns, in the given order.
     *
     * <p>It lets a listing be sorted on several columns — the last name of a collaborator and
     * then their first name — and on columns of an associated entity.
     *
     * @param <T>     the type of the rows of the listing
     * @param columns the columns to sort on, expressed against the root of the query
     * @return the specification sorting the listing on the given columns
     */
    public static <T> Specification<T> byFoldedColumns(
            BiFunction<Root<T>, CriteriaBuilder, List<Expression<String>>> columns) {
        return (root, query, builder) -> {
            if (!CriteriaQueries.isCountQuery(query)) {
                Order[] orders = columns.apply(root, builder).stream().map(builder::asc)
                        .toArray(Order[]::new);
                query.orderBy(orders);
            }
            return builder.conjunction();
        };
    }

    /**
     * A specification sorting the listing on the given column.
     *
     * @param <T>    the type of the rows of the listing
     * @param column the column to sort on, expressed against the root of the query
     * @return the specification sorting the listing on the given column
     */
    public static <T> Specification<T> byColumn(
            BiFunction<Root<T>, CriteriaBuilder, Expression<?>> column) {
        return (root, query, builder) -> {
            if (!CriteriaQueries.isCountQuery(query)) {
                query.orderBy(builder.asc(column.apply(root, builder)));
            }
            return builder.conjunction();
        };
    }

    /**
     * A specification sorting the listing on the given column, the greatest one first.
     *
     * <p>It is the ordering of a date: the most recent assignment comes first.
     *
     * @param <T>    the type of the rows of the listing
     * @param column the column to sort on, expressed against the root of the query
     * @return the specification sorting the listing on the given column, descending
     */
    public static <T> Specification<T> byColumnDescending(
            BiFunction<Root<T>, CriteriaBuilder, Expression<?>> column) {
        return (root, query, builder) -> {
            if (!CriteriaQueries.isCountQuery(query)) {
                query.orderBy(builder.desc(column.apply(root, builder)));
            }
            return builder.conjunction();
        };
    }

    /**
     * A specification sorting the listing on the given column, the greatest one first, and on a
     * second column for the ties.
     *
     * <p>The second column breaks the ties: without it, two rows sharing the same value of the
     * first one keep an order the database does not guarantee, and a row may then be read twice
     * — or not at all — when the listing is paginated.
     *
     * @param <T>       the type of the rows of the listing
     * @param primary   the column the listing is sorted on, the greatest value first
     * @param secondary the column breaking the ties, the smallest value first
     * @return the specification sorting the listing on the given columns
     */
    public static <T> Specification<T> byColumnDescendingThenByColumn(
            BiFunction<Root<T>, CriteriaBuilder, Expression<?>> primary,
            BiFunction<Root<T>, CriteriaBuilder, Expression<?>> secondary) {
        return (root, query, builder) -> {
            if (!CriteriaQueries.isCountQuery(query)) {
                query.orderBy(builder.desc(primary.apply(root, builder)),
                        builder.asc(secondary.apply(root, builder)));
            }
            return builder.conjunction();
        };
    }
}
