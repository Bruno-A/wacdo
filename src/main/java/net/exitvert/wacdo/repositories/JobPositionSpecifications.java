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
     *
     * @param title the searched text, ignored when blank
     * @return the specification of the job positions whose title contains the searched text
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
     * Restrict the query to the job positions whose title is the given one.
     *
     * <p>The comparison ignores the case and the accents, on both sides, so that "equipier
     * polyvalent" and "Équipier polyvalent" are the same title. It is what makes the title
     * unique for the user, and not only for the database.
     *
     * @param title the title to look for
     * @return the specification of the job positions whose title is the given one
     */
    public static Specification<JobPosition> hasFoldedTitle(String title) {
        return (root, query, builder) -> builder.equal(
                FrenchText.folded(builder, root.get("title")), FrenchText.fold(title));
    }

    /**
     * Restrict the query to the job positions that are not the given one.
     *
     * <p>It lets a job position keep its own title while being edited.
     *
     * @param id the identifier of the job position to leave out
     * @return the specification of the job positions that are not the given one
     */
    public static Specification<JobPosition> idNot(Long id) {
        return (root, query, builder) -> builder.notEqual(root.get("id"), id);
    }

    /**
     * Sort the job positions by title, ignoring the case and the accents.
     *
     * <p>A plain sort would place "Équipier polyvalent" after "Responsable de Quart", because
     * the accented characters are compared after the others. The titles are therefore folded
     * before being compared.
     *
     * @return the specification sorting the job positions by title
     */
    public static Specification<JobPosition> sortByTitle() {
        return SortSpecification.byFoldedColumn((root, builder) -> FrenchText.folded(builder, root.get("title")));
    }
}
