package net.exitvert.wacdo.repositories;

import org.springframework.data.jpa.domain.Specification;
import org.springframework.util.StringUtils;

import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.Expression;
import jakarta.persistence.criteria.Root;

import net.exitvert.wacdo.models.JobPosition;

public final class JobPositionSpecifications {

    private JobPositionSpecifications() {
    }

    /**
     * Restrict the query to the job positions whose title contains the searched text.
     *
     * <p>The comparison ignores the case and the accents, on both sides: the column is folded by
     * the database and the searched value is folded in Java.
     */
    public static Specification<JobPosition> titleContains(String title) {
        return (root, query, builder) -> {
            if (!StringUtils.hasText(title)) {
                return builder.conjunction();
            }
            String pattern = "%" + LikePattern.escape(FrenchText.fold(title)) + "%";
            return builder.like(foldedTitle(root, builder), pattern, LikePattern.ESCAPE);
        };
    }

    /**
     * Sort the job positions by title, ignoring the case and the accents.
     *
     * <p>A plain sort would place "Équipier polyvalent" after "Responsable de Quart", because
     * the accented characters are compared after the others. The titles are therefore folded
     * before being compared.
     *
     * <p>The order is carried by the specification rather than by the page request, because a
     * page request can only sort on a column. The count query is left untouched: an ORDER BY on
     * an aggregate is rejected by PostgreSQL.
     */
    public static Specification<JobPosition> sortByTitle() {
        return (root, query, builder) -> {
            if (query != null && !Long.class.equals(query.getResultType())) {
                query.orderBy(builder.asc(foldedTitle(root, builder)));
            }
            return builder.conjunction();
        };
    }

    /** The title of a job position, in lower case and without its accents. */
    private static Expression<String> foldedTitle(Root<JobPosition> root, CriteriaBuilder builder) {
        return builder.function("translate", String.class, builder.lower(root.get("title")),
                builder.literal(FrenchText.accented()), builder.literal(FrenchText.plain()));
    }
}
