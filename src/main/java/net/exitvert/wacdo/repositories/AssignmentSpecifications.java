package net.exitvert.wacdo.repositories;

import java.time.LocalDate;
import java.util.List;

import jakarta.persistence.criteria.Path;
import jakarta.persistence.criteria.Predicate;

import org.springframework.data.jpa.domain.Specification;
import org.springframework.util.StringUtils;

import net.exitvert.wacdo.models.Assignment;

public final class AssignmentSpecifications {

    private AssignmentSpecifications() {
    }

    /**
     * Restrict the query to the assignments that overlap the given period.
     *
     * @param startDate the day the period starts on
     * @param endDate   the day the period ends on, {@code null} when it goes on
     * @return the specification of the assignments that overlap the period
     */
    public static Specification<Assignment> overlapping(LocalDate startDate, LocalDate endDate) {
        return (root, query, builder) -> {
            Path<LocalDate> existingEnd = root.get("endDate");
            Predicate stillRunning = builder.or(
                    builder.isNull(existingEnd),
                    builder.greaterThanOrEqualTo(existingEnd, startDate));

            if (endDate == null) {
                return stillRunning;
            }

            Path<LocalDate> existingStart = root.get("startDate");
            return builder.and(stillRunning, builder.lessThanOrEqualTo(existingStart, endDate));
        };
    }

    /**
     * Restrict the query to the assignments that are not the given one.
     *
     * @param id the identifier of the assignment to leave out
     * @return the specification of the assignments that are not the given one
     */
    public static Specification<Assignment> idNot(Long id) {
        return (root, query, builder) -> builder.notEqual(root.get("id"), id);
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
     * Restrict the query to the assignments that are running on the given day.
     *
     * @param date the day the assignments are read on
     * @return the specification of the assignments that are running on that day
     */
    public static Specification<Assignment> onGoing(LocalDate date) {
        return (root, query, builder) -> {
            Path<LocalDate> start = root.get("startDate");
            Path<LocalDate> end = root.get("endDate");

            return builder.and(
                    builder.lessThanOrEqualTo(start, date),
                    builder.or(
                            builder.isNull(end),
                            builder.greaterThanOrEqualTo(end, date)));
        };
    }

    /**
     * Restrict the query to the assignments that are not over on the given day.
     *
     * @param date the day the assignments are read on
     * @return the specification of the assignments that are not over on that day
     */
    public static Specification<Assignment> notEnded(LocalDate date) {
        return (root, query, builder) -> {
            Path<LocalDate> end = root.get("endDate");

            return builder.or(
                    builder.isNull(end),
                    builder.greaterThanOrEqualTo(end, date));
        };
    }

    /**
     * Restrict the query to the assignments that are over on the given day.
     *
     * @param date the day the assignments are read on
     * @return the specification of the assignments that are over on that day
     */
    public static Specification<Assignment> ended(LocalDate date) {
        return (root, query, builder) -> {
            Path<LocalDate> end = root.get("endDate");

            return builder.and(
                    builder.isNotNull(end),
                    builder.lessThan(end, date));
        };
    }

    /**
     * Restrict the query to the assignments that have not started on the given day.
     *
     * @param date the day the assignments are read on
     * @return the specification of the assignments that have not started on that day
     */
    public static Specification<Assignment> planned(LocalDate date) {
        return (root, query, builder) -> {
            Path<LocalDate> start = root.get("startDate");

            return builder.greaterThan(start, date);
        };
    }

    /**
     * Restrict the query to the assignments of a collaborator who is not soft deleted.
     *
     * @return the specification of the assignments of a collaborator who is not soft deleted
     */
    public static Specification<Assignment> employeeNotDeleted() {
        return (root, query, builder) -> builder.isNull(root.get("employee").get("deletedAt"));
    }

    /**
     * Restrict the query to the assignments whose collaborator matches the searched text.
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
     * Restrict the query to the assignments whose job position is the given one.
     *
     * @param jobPosition the title of the job position, ignored when blank
     * @return the specification of the assignments whose job position is the given one
     */
    public static Specification<Assignment> jobPositionIs(String jobPosition) {
        return (root, query, builder) -> {
            if (!StringUtils.hasText(jobPosition)) {
                return builder.conjunction();
            }
            return FrenchText.equalsFolded(builder, root.get("jobPosition").get("title"), jobPosition);
        };
    }

    /**
     * Restrict the query to the assignments whose restaurant is in the searched city.
     *
     * @param city the searched text, ignored when blank
     * @return the specification of the assignments whose restaurant is in the searched city
     */
    public static Specification<Assignment> cityContains(String city) {
        return (root, query, builder) -> {
            if (!StringUtils.hasText(city)) {
                return builder.conjunction();
            }
            return FrenchText.contains(builder, root.get("restaurant").get("city"), city);
        };
    }

    /**
     * Restrict the query to the assignments whose restaurant matches the searched text.
     *
     * @param restaurant the searched text, ignored when blank
     * @return the specification of the assignments whose restaurant matches the searched text
     */
    public static Specification<Assignment> restaurantNameContains(String restaurant) {
        return (root, query, builder) -> {
            if (!StringUtils.hasText(restaurant)) {
                return builder.conjunction();
            }
            return FrenchText.contains(builder, root.get("restaurant").get("name"), restaurant);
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
     * Restrict the query to the assignments that ended on the given date or before.
     *
     * @param endDate the date the assignment ended on, ignored when {@code null}
     * @return the specification of the assignments that ended on the given date or before
     */
    public static Specification<Assignment> endedOnOrBefore(LocalDate endDate) {
        return (root, query, builder) -> {
            if (endDate == null) {
                return builder.conjunction();
            }
            Path<LocalDate> end = root.get("endDate");
            return builder.and(builder.isNotNull(end), builder.lessThanOrEqualTo(end, endDate));
        };
    }

    /**
     * Fetch the collaborator and the job position of every assignment.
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
     * Fetch the collaborator, the job position and the restaurant of every assignment.
     *
     * @return the specification fetching the collaborator, the job position and the restaurant
     */
    public static Specification<Assignment> withAllAssociations() {
        return (root, query, builder) -> {
            if (!CriteriaQueries.isCountQuery(query)) {
                root.fetch("employee");
                root.fetch("jobPosition");
                root.fetch("restaurant");
            }
            return builder.conjunction();
        };
    }

    /**
     * Sort the assignments by the name of their collaborator, ignoring the case and the accents.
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
     * Sort the assignments by their start date, the most recent one first, and by their
     * identifier for the ties.
     *
     * @return the specification sorting the assignments by their start date
     */
    public static Specification<Assignment> sortByStartDateDescendingThenId() {
        return SortSpecification.byColumnDescendingThenByColumn(
                (root, builder) -> root.get("startDate"),
                (root, builder) -> root.get("id"));
    }

    /**
     * Sort the assignments by their start date, the oldest one first.
     *
     * @return the specification sorting the assignments by their start date
     */
    public static Specification<Assignment> sortByStartDateAscending() {
        return SortSpecification.byColumn((root, builder) -> root.get("startDate"));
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
