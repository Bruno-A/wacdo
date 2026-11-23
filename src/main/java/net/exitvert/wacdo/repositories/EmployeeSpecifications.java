package net.exitvert.wacdo.repositories;

import org.springframework.data.jpa.domain.Specification;
import org.springframework.util.StringUtils;

import net.exitvert.wacdo.models.Employee;

public final class EmployeeSpecifications {

    private EmployeeSpecifications() {
    }

    /**
     * Restrict the query to the collaborators that are not soft deleted.
     *
     * @return the specification of the collaborators that are not soft deleted
     */
    public static Specification<Employee> notDeleted() {
        return (root, query, builder) -> builder.isNull(root.get("deletedAt"));
    }

    /**
     * Restrict the query to the collaborators whose last name contains the searched text.
     *
     * <p>The comparison ignores the case and the accents, on both sides.
     *
     * @param lastName the searched text, ignored when blank
     * @return the specification of the collaborators whose last name contains the searched text
     */
    public static Specification<Employee> lastNameContains(String lastName) {
        return (root, query, builder) -> {
            if (!StringUtils.hasText(lastName)) {
                return builder.conjunction();
            }
            return FrenchText.contains(builder, root.get("lastName"), lastName);
        };
    }

    /**
     * Restrict the query to the collaborators whose first name contains the searched text.
     *
     * <p>The comparison ignores the case and the accents, on both sides.
     *
     * @param firstName the searched text, ignored when blank
     * @return the specification of the collaborators whose first name contains the searched text
     */
    public static Specification<Employee> firstNameContains(String firstName) {
        return (root, query, builder) -> {
            if (!StringUtils.hasText(firstName)) {
                return builder.conjunction();
            }
            return FrenchText.contains(builder, root.get("firstName"), firstName);
        };
    }

    /**
     * Restrict the query to the collaborators whose email contains the searched text.
     *
     * <p>The comparison ignores the case and the accents, on both sides.
     *
     * @param email the searched text, ignored when blank
     * @return the specification of the collaborators whose email contains the searched text
     */
    public static Specification<Employee> emailContains(String email) {
        return (root, query, builder) -> {
            if (!StringUtils.hasText(email)) {
                return builder.conjunction();
            }
            return FrenchText.contains(builder, root.get("email"), email);
        };
    }

    /**
     * Restrict the query to the collaborators whose email is the given one.
     *
     * <p>The comparison ignores the case and the accents, on both sides, so that
     * "ronald.mcroy@wacdo.fr" and "Ronald.McRoy@wacdo.fr" are the same email. It is what makes
     * the email unique for the user, and not only for the database.
     *
     * @param email the email to look for
     * @return the specification of the collaborators whose email is the given one
     */
    public static Specification<Employee> hasFoldedEmail(String email) {
        return (root, query, builder) -> builder.equal(
                FrenchText.folded(builder, root.get("email")), FrenchText.fold(email));
    }

    /**
     * Restrict the query to the collaborators that are not the given one.
     *
     * <p>It lets a collaborator keep its own email while being edited.
     *
     * @param id the identifier of the collaborator to leave out
     * @return the specification of the collaborators that are not the given one
     */
    public static Specification<Employee> idNot(Long id) {
        return (root, query, builder) -> builder.notEqual(root.get("id"), id);
    }

    /**
     * Sort the collaborators by last name, ignoring the case and the accents.
     *
     * <p>A plain sort would place "Lefèvre" after the names starting with a later letter,
     * because the accented characters are compared after the others. The last names are
     * therefore folded before being compared.
     *
     * @return the specification sorting the collaborators by last name
     */
    public static Specification<Employee> sortByLastName() {
        return SortSpecification.byFoldedColumn((root, builder) -> FrenchText.folded(builder, root.get("lastName")));
    }
}
