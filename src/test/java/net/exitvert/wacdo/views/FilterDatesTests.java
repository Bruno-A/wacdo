package net.exitvert.wacdo.views;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;

import org.junit.jupiter.api.Test;

class FilterDatesTests {

    /**
     * A well-formed date is read as it is, whatever the screens display.
     */
    @Test
    void readsAWellFormedDate() {
        assertThat(FilterDates.parse("2026-02-01")).isEqualTo(LocalDate.of(2026, 2, 1));
    }

    /**
     * A blank, absent or unreadable date is ignored, rather than refusing the page.
     */
    @Test
    void ignoresBlankOrUnreadableDates() {
        assertThat(FilterDates.parse(null)).isNull();
        assertThat(FilterDates.parse("  ")).isNull();
        assertThat(FilterDates.parse("pas une date")).isNull();
    }
}
