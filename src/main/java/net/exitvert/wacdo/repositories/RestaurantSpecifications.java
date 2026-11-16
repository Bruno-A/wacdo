package net.exitvert.wacdo.repositories;

import org.springframework.data.jpa.domain.Specification;
import org.springframework.util.StringUtils;

import net.exitvert.wacdo.models.Restaurant;

public final class RestaurantSpecifications {

    private RestaurantSpecifications() {
    }

    /** Restrict the query to the restaurants that are not soft deleted. */
    public static Specification<Restaurant> notDeleted() {
        return (root, query, builder) -> builder.isNull(root.get("deletedAt"));
    }

    public static Specification<Restaurant> nameContains(String name) {
        return (root, query, builder) -> {
            if (!StringUtils.hasText(name)) {
                return builder.conjunction();
            }
            String pattern = "%" + LikePattern.escape(name.toLowerCase()) + "%";
            return builder.like(builder.lower(root.get("name")), pattern, LikePattern.ESCAPE);
        };
    }

    public static Specification<Restaurant> postalCodeContains(String postalCode) {
        return (root, query, builder) -> {
            if (!StringUtils.hasText(postalCode)) {
                return builder.conjunction();
            }
            String pattern = "%" + LikePattern.escape(postalCode.toLowerCase()) + "%";
            return builder.like(builder.lower(root.get("postalCode")), pattern, LikePattern.ESCAPE);
        };
    }

    public static Specification<Restaurant> cityContains(String city) {
        return (root, query, builder) -> {
            if (!StringUtils.hasText(city)) {
                return builder.conjunction();
            }
            String pattern = "%" + LikePattern.escape(city.toLowerCase()) + "%";
            return builder.like(builder.lower(root.get("city")), pattern, LikePattern.ESCAPE);
        };
    }
}
