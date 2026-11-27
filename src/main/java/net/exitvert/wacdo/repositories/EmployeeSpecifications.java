package net.exitvert.wacdo.repositories;

import java.time.LocalDate;

import org.springframework.data.jpa.domain.Specification;
import org.springframework.util.StringUtils;

import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Path;

import net.exitvert.wacdo.models.Assignment;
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
     * Restrict the query to the collaborators who are not in post in the given restaurant.
     *
     * <p>It is a left join that keeps the rows without a match: the collaborators who are not
     * in post in that restaurant are kept, and the ones who are are left aside.
     *
     * <p>The conditions of the join sit in its ON clause, and not in the WHERE clause: a
     * collaborator who is in post in another restaurant is not in post in this one, and he
     * stays in the listing.
     *
     * <p>A collaborator holds the restaurant as long as one of his assignments there is not over
     * on the given day: the one that is running, and the one that has not started yet.
     *
     * @param restaurantId identifier of the restaurant, ignored when {@code null}
     * @param date         the day the collaborators are read on
     * @return the specification of the collaborators who are not in post in the restaurant
     */
    public static Specification<Employee> notAssignedTo(Long restaurantId, LocalDate date) {
        return (root, query, builder) -> {
            if (restaurantId == null) {
                return builder.conjunction();
            }

            Join<Assignment, Employee> assignments = root.join("assignments", JoinType.LEFT);
            Path<LocalDate> end = assignments.get("endDate");
            assignments.on(builder.equal(assignments.get("restaurant").get("id"), restaurantId),
                    builder.or(
                            builder.isNull(end),
                            builder.greaterThanOrEqualTo(end, date)));

            return builder.isNull(assignments.get("id"));
        };
    }

    /**
     * Restrict the query to the collaborators who are available on the given day.
     *
     * <p>A collaborator is available when no assignment of his is running on that day: he has
     * none at all, or all of them have not started yet, or all of them are over. It is a left
     * join that keeps the rows without a match, and the conditions of the join sit in its ON
     * clause, and not in the WHERE clause.
     *
     * @param date the day the collaborators are read on
     * @return the specification of the collaborators who are available on that day
     */
    public static Specification<Employee> availableOn(LocalDate date) {
        return (root, query, builder) -> {
            Join<Assignment, Employee> assignments = root.join("assignments", JoinType.LEFT);
            Path<LocalDate> start = assignments.get("startDate");
            Path<LocalDate> end = assignments.get("endDate");
            assignments.on(builder.lessThanOrEqualTo(start, date),
                    builder.or(
                            builder.isNull(end),
                            builder.greaterThanOrEqualTo(end, date)));

            return builder.isNull(assignments.get("id"));
        };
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
