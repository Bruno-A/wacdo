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
     * <p>Two periods overlap when they share at least one day: the assignment is over when the
     * given period starts after it ended, and the given period is over when it ends before the
     * assignment started. A period without an end date goes on, and it overlaps everything that
     * starts after it.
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
     * <p>It lets an assignment be edited without being compared with itself.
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
     * <p>An assignment covers a day when it has started and it has not ended yet: it starts on
     * its start date, and it ends on its end date, the last day the collaborator works.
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
     * <p>They are the ones that are running, and the ones that have not started yet: an assignment
     * that ends in the future still holds its collaborator until that day.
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
     * <p>They are the history of a collaborator: the assignments whose period ended before that
     * day.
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
     * <p>They are the ones the administrator prepared in advance: the collaborator is not in post
     * yet, and he is available until the day the assignment starts.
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
     * Restrict the query to the assignments whose job position is the given one.
     *
     * <p>The criterion is a choice among a list: the administrator picks a function in the
     * panel, and the team holds the assignments of that function. The comparison is the exact
     * one, and not a search: "Cuisinier" must not match "Cuisinier chef". It ignores the case
     * and the accents, on both sides.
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
     * <p>The comparison ignores the case and the accents, on both sides.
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
     * <p>The comparison ignores the case and the accents, on both sides.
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
     * <p>An assignment without an end date has not ended yet: it is left out, whatever the given
     * date. The criterion answers "which assignments are over by that day", and an assignment
     * that goes on is not over.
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
     * Fetch the collaborator, the job position and the restaurant of every assignment.
     *
     * <p>The read model of the assignments of the network carries the name of the collaborator,
     * the title of the job position and the name of the restaurant: fetching them with the
     * assignment avoids a query per row.
     *
     * <p>The three associations point at a single row: the assignments are not duplicated, and
     * the pagination stays in the database.
     *
     * <p>The fetch is left out of the count query, which counts the assignments and not the
     * rows of the associations.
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
     * Sort the assignments by their start date, the most recent one first, and by their
     * identifier for the ties.
     *
     * <p>The identifier breaks the ties: two assignments that started on the same day keep an
     * order the database does not guarantee, and a row may then be read twice — or not at all —
     * when the listing is paginated.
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
     * <p>It lets the first assignment of a collaborator be read with a single row: the career of
     * a collaborator starts with the assignment that started the earliest.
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
