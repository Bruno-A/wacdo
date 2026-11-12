package net.exitvert.wacdo.models;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

/**
 * A job position held by a collaborator, for example "Équipier polyvalent".
 */
@Entity
@Getter
@Setter
@Table(name = "job_position")
public class JobPosition extends BaseEntity {

    @Column(name = "title", nullable = false, unique = true)
    private String title;

}
