package net.exitvert.wacdo.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import net.exitvert.wacdo.model.JobPosition;

public interface JobPositionRepository extends JpaRepository<JobPosition, Long> {
}
