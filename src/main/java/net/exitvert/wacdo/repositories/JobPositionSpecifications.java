package net.exitvert.wacdo.repositories;

import org.springframework.data.jpa.domain.Specification;
import org.springframework.util.StringUtils;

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
            return FrenchText.contains(builder, root.get("title"), title);
        };
    }

    /**
     * Sort the job positions by title, ignoring the case and the accents.
     *
     * <p>A plain sort would place "Équipier polyvalent" after "Responsable de Quart", because
     * the accented characters are compared after the others. The titles are therefore folded
     * before being compared.
     */
    public static Specification<JobPosition> sortByTitle() {
        return SortSpecification.byFoldedColumn((root, builder) -> FrenchText.folded(builder, root.get("title")));
    }
}
