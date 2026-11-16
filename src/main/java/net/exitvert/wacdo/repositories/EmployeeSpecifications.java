package net.exitvert.wacdo.repositories;

import org.springframework.data.jpa.domain.Specification;
import org.springframework.util.StringUtils;

import net.exitvert.wacdo.models.Employee;

public final class EmployeeSpecifications {

    private EmployeeSpecifications() {
    }

    /** Restrict the query to the collaborators that are not soft deleted. */
    public static Specification<Employee> notDeleted() {
        return (root, query, builder) -> builder.isNull(root.get("deletedAt"));
    }

    public static Specification<Employee> lastNameContains(String lastName) {
        return (root, query, builder) -> {
            if (!StringUtils.hasText(lastName)) {
                return builder.conjunction();
            }
            String pattern = "%" + LikePattern.escape(lastName.toLowerCase()) + "%";
            return builder.like(builder.lower(root.get("lastName")), pattern, LikePattern.ESCAPE);
        };
    }

    public static Specification<Employee> firstNameContains(String firstName) {
        return (root, query, builder) -> {
            if (!StringUtils.hasText(firstName)) {
                return builder.conjunction();
            }
            String pattern = "%" + LikePattern.escape(firstName.toLowerCase()) + "%";
            return builder.like(builder.lower(root.get("firstName")), pattern, LikePattern.ESCAPE);
        };
    }

    public static Specification<Employee> emailContains(String email) {
        return (root, query, builder) -> {
            if (!StringUtils.hasText(email)) {
                return builder.conjunction();
            }
            String pattern = "%" + LikePattern.escape(email.toLowerCase()) + "%";
            return builder.like(builder.lower(root.get("email")), pattern, LikePattern.ESCAPE);
        };
    }
}
