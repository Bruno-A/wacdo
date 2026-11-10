package net.exitvert.wacdo.models;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.MappedSuperclass;

/**
 * Base class for entities that are never physically deleted: {@code deletedAt} is set
 * instead, and a row is considered active as long as it is {@code null}.
 */
@MappedSuperclass
public abstract class SoftDeletableEntity extends BaseEntity {

	@Column(name = "deleted_at")
	private LocalDateTime deletedAt;

	public LocalDateTime getDeletedAt() {
		return deletedAt;
	}

	public void setDeletedAt(LocalDateTime deletedAt) {
		this.deletedAt = deletedAt;
	}

	public boolean isDeleted() {
		return deletedAt != null;
	}
}
