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
}
