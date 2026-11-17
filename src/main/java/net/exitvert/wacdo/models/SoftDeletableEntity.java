package net.exitvert.wacdo.models;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.MappedSuperclass;
import lombok.Getter;
import lombok.Setter;

/**
 * Base class for entities that are never physically deleted: {@code deletedAt}
 * is set instead, and a row is considered active as long as it is {@code null}.
 */
@MappedSuperclass
@Getter
@Setter
public abstract class SoftDeletableEntity extends BaseEntity {

    @Column(name = "deleted_at")
    private LocalDateTime deletedAt;

    /**
     * Whether the row has been deleted.
     *
     * <p>A row is soft deleted: it stays in the database, and the queries of the application
     * leave it aside.
     *
     * @return {@code true} when the row has been soft deleted
     */
    public boolean isDeleted() {
        return deletedAt != null;
    }
}
