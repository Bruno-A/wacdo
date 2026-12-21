package net.exitvert.wacdo.views;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;

import org.junit.jupiter.api.Test;

class FilterDatesTests {

    @Test
    void readsAWellFormedDate() {
        assertThat(FilterDates.parse("2026-02-01")).isEqualTo(LocalDate.of(2026, 2, 1));
    }

    @Test
    void ignoresBlankOrUnreadableDates() {
        assertThat(FilterDates.parse(null)).isNull();
        assertThat(FilterDates.parse("  ")).isNull();
        assertThat(FilterDates.parse("pas une date")).isNull();
    }
}
