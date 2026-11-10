package net.exitvert.wacdo.repositories;

import org.springframework.data.jpa.repository.JpaRepository;

import net.exitvert.wacdo.models.JobPosition;

public interface JobPositionRepository extends JpaRepository<JobPosition, Long> {
}
