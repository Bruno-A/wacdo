package net.exitvert.wacdo.views;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.LinkedHashMap;
import java.util.Map;

import org.junit.jupiter.api.Test;

class FilterPanelTests {

    private static FilterPanel panel() {
        Map<String, String> criteria = new LinkedHashMap<>();
        criteria.put("name", "Bastille");
        criteria.put("postalCode", "75011");
        criteria.put("city", "Paris");
        return new FilterPanel("/restaurants", criteria);
    }

    @Test
    void exposesTheAppliedCriteria() {
        FilterPanel panel = panel();

        assertThat(panel.value("name")).isEqualTo("Bastille");
        assertThat(panel.hasValue("name")).isTrue();
        assertThat(panel.isActive()).isTrue();
    }

    @Test
    void dropsTheGivenCriterionAndKeepsTheOthers() {
        assertThat(panel().urlWithout("name")).isEqualTo("/restaurants?postalCode=75011&city=Paris");
        assertThat(panel().urlWithout("city")).isEqualTo("/restaurants?name=Bastille&postalCode=75011");
    }

    @Test
    void ignoresTheCriteriaThatAreNotApplied() {
        Map<String, String> criteria = new LinkedHashMap<>();
        criteria.put("name", "Bastille");
        criteria.put("city", null);

        FilterPanel panel = new FilterPanel("/restaurants", criteria);

        assertThat(panel.hasValue("city")).isFalse();
        assertThat(panel.urlWithout("name")).isEqualTo("/restaurants");
    }

    @Test
    void resetsEverythingWhenNoCriterionRemains() {
        Map<String, String> criteria = new LinkedHashMap<>();
        criteria.put("name", "Bastille");

        FilterPanel panel = new FilterPanel("/restaurants", criteria);

        assertThat(panel.urlWithout("name")).isEqualTo("/restaurants");
        assertThat(panel.urlWithoutAll()).isEqualTo("/restaurants");
    }

    @Test
    void keepsTheCriteriaWhenChangingPage() {
        assertThat(panel().urlWithPage(2)).isEqualTo("/restaurants?name=Bastille&postalCode=75011&city=Paris&page=2");
    }

    @Test
    void omitsThePageParameterOnTheFirstPage() {
        assertThat(panel().urlWithPage(0)).isEqualTo("/restaurants?name=Bastille&postalCode=75011&city=Paris");
    }

    @Test
    void encodesTheCriteria() {
        Map<String, String> criteria = new LinkedHashMap<>();
        criteria.put("city", "Ville d'Été & Co");

        FilterPanel panel = new FilterPanel("/restaurants", criteria);

        // The apostrophe is a sub-delimiter, it stays as is; the space and the ampersand are
        // encoded, the latter being essential to keep the parameter readable.
        assertThat(panel.urlWithPage(1)).isEqualTo("/restaurants?city=Ville%20d'%C3%89t%C3%A9%20%26%20Co&page=1");
    }

    /**
     * A criterion is added to the listing, and the other ones are kept: the link of the
     * collaborators who are available drops the other criteria otherwise.
     */
    @Test
    void appliesTheGivenCriterionAndKeepsTheOthers() {
        Map<String, String> criteria = new LinkedHashMap<>();
        criteria.put("name", "Bastille");
        criteria.put("available", null);

        FilterPanel panel = new FilterPanel("/employees", criteria);

        assertThat(panel.urlWith("available", "true")).isEqualTo("/employees?name=Bastille&available=true");
    }

    /**
     * A criterion that is already applied is replaced, and not written twice.
     */
    @Test
    void replacesTheCriterionThatIsAlreadyApplied() {
        Map<String, String> criteria = new LinkedHashMap<>();
        criteria.put("name", "Bastille");
        criteria.put("available", "true");

        FilterPanel panel = new FilterPanel("/employees", criteria);

        assertThat(panel.urlWith("available", "false")).isEqualTo("/employees?name=Bastille&available=false");
    }

    /**
     * A criterion that is not applied yet is written alone.
     */
    @Test
    void appliesACriterionThePanelDoesNotHoldYet() {
        FilterPanel panel = new FilterPanel("/employees", new LinkedHashMap<>());

        assertThat(panel.urlWith("available", "true")).isEqualTo("/employees?available=true");
    }

    /**
     * A blank or absent value applies nothing: the criterion stays out of the URL.
     */
    @Test
    void doesNotApplyABlankOrNullCriterion() {
        Map<String, String> criteria = new LinkedHashMap<>();
        criteria.put("name", "Bastille");
        criteria.put("available", "  ");

        FilterPanel panel = new FilterPanel("/employees", criteria);

        assertThat(panel.hasValue("available")).isFalse();
        assertThat(panel.urlWith("city", " ")).isEqualTo("/employees?name=Bastille");
        assertThat(panel.urlWith("city", null)).isEqualTo("/employees?name=Bastille");
    }

    /**
     * The criterion that is dropped is the one the "all the collaborators" link carries: the other
     * ones are kept.
     */
    @Test
    void dropsTheAvailabilityAndKeepsTheOtherCriteria() {
        Map<String, String> criteria = new LinkedHashMap<>();
        criteria.put("name", "Bastille");
        criteria.put("available", "true");

        FilterPanel panel = new FilterPanel("/employees", criteria);

        assertThat(panel.urlWithout("available")).isEqualTo("/employees?name=Bastille");
    }
}
