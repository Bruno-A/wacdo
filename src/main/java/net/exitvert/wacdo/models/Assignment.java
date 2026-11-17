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
 * {@code startDate} to {@code endDate}. An assignment is active while
 * {@code endDate} is {@code null}.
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
     * Whether the assignment is still running.
     *
     * <p>An assignment ends on a date: it stays in the database, and it is read as a past one.
     *
     * @return {@code true} when the assignment has no end date yet
     */
    public boolean isActive() {
        return endDate == null;
    }
}
