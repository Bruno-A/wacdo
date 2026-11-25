package net.exitvert.wacdo.repositories;

import java.time.LocalDate;
import java.util.List;

import org.springframework.data.jpa.domain.Specification;
import org.springframework.util.StringUtils;

import net.exitvert.wacdo.models.Assignment;

public final class AssignmentSpecifications {

    private AssignmentSpecifications() {
    }

    /**
     * Restrict the query to the assignments of the given restaurant.
     *
     * @param restaurantId identifier of the restaurant
     * @return the specification of the assignments of the given restaurant
     */
    public static Specification<Assignment> forRestaurant(Long restaurantId) {
        return (root, query, builder) -> builder.equal(root.get("restaurant").get("id"), restaurantId);
    }

    /**
     * Restrict the query to the assignments of the given collaborator.
     *
     * @param employeeId identifier of the collaborator
     * @return the specification of the assignments of the given collaborator
     */
    public static Specification<Assignment> forEmployee(Long employeeId) {
        return (root, query, builder) -> builder.equal(root.get("employee").get("id"), employeeId);
    }

    /**
     * Restrict the query to the assignments that are still running.
     *
     * <p>An assignment ends on a date: it stays in the database, and it is read as a past one.
     *
     * @return the specification of the assignments that are still running
     */
    public static Specification<Assignment> active() {
        return (root, query, builder) -> builder.isNull(root.get("endDate"));
    }

    /**
     * Restrict the query to the assignments that ended.
     *
     * <p>They are the history of a collaborator: the assignments that are no longer running.
     *
     * @return the specification of the assignments that ended
     */
    public static Specification<Assignment> past() {
        return (root, query, builder) -> builder.isNotNull(root.get("endDate"));
    }

    /**
     * Restrict the query to the assignments of a collaborator who is not soft deleted.
     *
     * <p>A collaborator who has left the company is not in post any more, whatever the
     * assignment says.
     *
     * @return the specification of the assignments of a collaborator who is not soft deleted
     */
    public static Specification<Assignment> employeeNotDeleted() {
        return (root, query, builder) -> builder.isNull(root.get("employee").get("deletedAt"));
    }

    /**
     * Restrict the query to the assignments whose collaborator matches the searched text.
     *
     * <p>The comparison ignores the case and the accents, on both sides, and it looks at the
     * last name and at the first name.
     *
     * @param employeeName the searched text, ignored when blank
     * @return the specification of the assignments whose collaborator matches the searched text
     */
    public static Specification<Assignment> employeeNameContains(String employeeName) {
        return (root, query, builder) -> {
            if (!StringUtils.hasText(employeeName)) {
                return builder.conjunction();
            }
            return builder.or(
                    FrenchText.contains(builder, root.get("employee").get("lastName"), employeeName),
                    FrenchText.contains(builder, root.get("employee").get("firstName"), employeeName));
        };
    }

    /**
     * Restrict the query to the assignments whose job position matches the searched text.
     *
     * <p>The comparison ignores the case and the accents, on both sides.
     *
     * @param jobPosition the searched text, ignored when blank
     * @return the specification of the assignments whose job position matches the searched text
     */
    public static Specification<Assignment> jobPositionContains(String jobPosition) {
        return (root, query, builder) -> {
            if (!StringUtils.hasText(jobPosition)) {
                return builder.conjunction();
            }
            return FrenchText.contains(builder, root.get("jobPosition").get("title"), jobPosition);
        };
    }

    /**
     * Restrict the query to the assignments that started on the given date or later.
     *
     * @param startDate the date the assignment started on, ignored when {@code null}
     * @return the specification of the assignments that started on the given date or later
     */
    public static Specification<Assignment> startedOnOrAfter(LocalDate startDate) {
        return (root, query, builder) -> {
            if (startDate == null) {
                return builder.conjunction();
            }
            return builder.greaterThanOrEqualTo(root.get("startDate"), startDate);
        };
    }

    /**
     * Fetch the collaborator and the job position of every assignment.
     *
     * <p>The read model of the team carries the name of the collaborator and the title of the
     * job position: fetching them with the assignment avoids a query per row.
     *
     * <p>The fetch is left out of the count query, which counts the assignments and not the
     * rows of the associations.
     *
     * @return the specification fetching the collaborator and the job position
     */
    public static Specification<Assignment> withTeam() {
        return (root, query, builder) -> {
            if (!CriteriaQueries.isCountQuery(query)) {
                root.fetch("employee");
                root.fetch("jobPosition");
            }
            return builder.conjunction();
        };
    }

    /**
     * Fetch the restaurant and the job position of every assignment.
     *
     * <p>The read model of the assignments of a collaborator carries the name of the restaurant
     * and the title of the job position: fetching them with the assignment avoids a query per
     * row.
     *
     * <p>The fetch is left out of the count query, which counts the assignments and not the
     * rows of the associations.
     *
     * @return the specification fetching the restaurant and the job position
     */
    public static Specification<Assignment> withRestaurant() {
        return (root, query, builder) -> {
            if (!CriteriaQueries.isCountQuery(query)) {
                root.fetch("restaurant");
                root.fetch("jobPosition");
            }
            return builder.conjunction();
        };
    }

    /**
     * Sort the assignments by the name of their collaborator, ignoring the case and the accents.
     *
     * <p>The last name comes first, and the first name breaks the ties.
     *
     * @return the specification sorting the assignments by the name of their collaborator
     */
    public static Specification<Assignment> sortByEmployeeName() {
        return SortSpecification.byFoldedColumns((root, builder) -> List.of(
                FrenchText.folded(builder, root.get("employee").get("lastName")),
                FrenchText.folded(builder, root.get("employee").get("firstName"))));
    }

    /**
     * Sort the assignments by their start date, the most recent one first.
     *
     * @return the specification sorting the assignments by their start date
     */
    public static Specification<Assignment> sortByStartDateDescending() {
        return SortSpecification.byColumnDescending((root, builder) -> root.get("startDate"));
    }

    /**
     * Sort the assignments by their end date, the most recent one first.
     *
     * @return the specification sorting the assignments by their end date
     */
    public static Specification<Assignment> sortByEndDateDescending() {
        return SortSpecification.byColumnDescending((root, builder) -> root.get("endDate"));
    }
}
