package net.exitvert.wacdo.models;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

/**
 * A job position held by a collaborator, for example "Équipier polyvalent".
 */
@Entity
@Table(name = "job_position")
public class JobPosition extends BaseEntity {

	@Column(name = "title", nullable = false, unique = true)
	private String title;

	public String getTitle() {
		return title;
	}

	public void setTitle(String title) {
		this.title = title;
	}
}
