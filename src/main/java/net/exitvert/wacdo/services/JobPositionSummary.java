package net.exitvert.wacdo.services;

import net.exitvert.wacdo.models.JobPosition;

/**
 * Lightweight view of a job position handed over to the controllers.
 */
public record JobPositionSummary(Long id, String title) {

    /**
     * The view of a job position.
     *
     * @param jobPosition the job position to read
     * @return the view of the job position
     */
    public static JobPositionSummary from(JobPosition jobPosition) {
        return new JobPositionSummary(jobPosition.getId(), jobPosition.getTitle());
    }
}
