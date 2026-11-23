package net.exitvert.wacdo.repositories;

import org.springframework.data.jpa.domain.Specification;
import org.springframework.util.StringUtils;

import net.exitvert.wacdo.models.Restaurant;

public final class RestaurantSpecifications {

    private RestaurantSpecifications() {
    }

    /**
     * Restrict the query to the restaurants that are not soft deleted.
     *
     * @return the specification of the restaurants that are not soft deleted
     */
    public static Specification<Restaurant> notDeleted() {
        return (root, query, builder) -> builder.isNull(root.get("deletedAt"));
    }

    /**
     * Restrict the query to the restaurants whose name contains the searched text.
     *
     * <p>The comparison ignores the case and the accents, on both sides.
     *
     * @param name the searched text, ignored when blank
     * @return the specification of the restaurants whose name contains the searched text
     */
    public static Specification<Restaurant> nameContains(String name) {
        return (root, query, builder) -> {
            if (!StringUtils.hasText(name)) {
                return builder.conjunction();
            }
            return FrenchText.contains(builder, root.get("name"), name);
        };
    }

    /**
     * Restrict the query to the restaurants whose postal code contains the searched text.
     *
     * <p>The comparison ignores the case and the accents, on both sides.
     *
     * @param postalCode the searched text, ignored when blank
     * @return the specification of the restaurants whose postal code contains the searched text
     */
    public static Specification<Restaurant> postalCodeContains(String postalCode) {
        return (root, query, builder) -> {
            if (!StringUtils.hasText(postalCode)) {
                return builder.conjunction();
            }
            return FrenchText.contains(builder, root.get("postalCode"), postalCode);
        };
    }

    /**
     * Restrict the query to the restaurants whose city contains the searched text.
     *
     * <p>The comparison ignores the case and the accents, on both sides.
     *
     * @param city the searched text, ignored when blank
     * @return the specification of the restaurants whose city contains the searched text
     */
    public static Specification<Restaurant> cityContains(String city) {
        return (root, query, builder) -> {
            if (!StringUtils.hasText(city)) {
                return builder.conjunction();
            }
            return FrenchText.contains(builder, root.get("city"), city);
        };
    }

    /**
     * Restrict the query to the restaurants whose name is the given one.
     *
     * <p>The comparison ignores the case and the accents, on both sides, so that "wacdo lille
     * - vieux-lille" and "WacDO Lille - Vieux-Lille" are the same name. It is what makes the
     * name unique for the user, and not only for the database.
     *
     * @param name the name to look for
     * @return the specification of the restaurants whose name is the given one
     */
    public static Specification<Restaurant> hasFoldedName(String name) {
        return (root, query, builder) -> builder.equal(
                FrenchText.folded(builder, root.get("name")), FrenchText.fold(name));
    }

    /**
     * Restrict the query to the restaurants that are not the given one.
     *
     * <p>It lets a restaurant keep its own name while being edited.
     *
     * @param id the identifier of the restaurant to leave out
     * @return the specification of the restaurants that are not the given one
     */
    public static Specification<Restaurant> idNot(Long id) {
        return (root, query, builder) -> builder.notEqual(root.get("id"), id);
    }

    /**
     * Sort the restaurants by name, ignoring the case and the accents.
     *
     * <p>A plain sort would place "WacDO Orléans - Cathédrale" after the restaurants whose
     * name starts with a later letter, because the accented characters are compared after the
     * others. The names are therefore folded before being compared.
     *
     * @return the specification sorting the restaurants by name
     */
    public static Specification<Restaurant> sortByName() {
        return SortSpecification.byFoldedColumn((root, builder) -> FrenchText.folded(builder, root.get("name")));
    }
}
