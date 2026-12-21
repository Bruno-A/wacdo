package net.exitvert.wacdo.models;

import java.time.LocalDate;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

/**
 * The assignment of a collaborator to a job position in a restaurant, from
 * {@code startDate} to {@code endDate}.
 */
@Entity
@Getter
@Setter
@Table(name = "assignment")
public class Assignment extends BaseEntity {

    @Column(name = "start_date", nullable = false)
    private LocalDate startDate;

    @Column(name = "end_date")
    private LocalDate endDate;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "employee_id", nullable = false)
    private Employee employee;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "restaurant_id", nullable = false)
    private Restaurant restaurant;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "job_position_id", nullable = false)
    private JobPosition jobPosition;

    /**
     * The state of the assignment on the given day.
     *
     * @param date the day the assignment is read on
     * @return the state of the assignment on that day
     */
    public AssignmentState stateOn(LocalDate date) {
        if (endDate != null && endDate.isBefore(date)) {
            return AssignmentState.ENDED;
        }

        if (startDate.isAfter(date)) {
            return AssignmentState.PLANNED;
        }

        return AssignmentState.ONGOING;
    }
}
