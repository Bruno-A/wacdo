package net.exitvert.wacdo.repositories;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class FrenchTextTests {

    @Test
    void foldsTheAccentsAndTheCase() {
        assertThat(FrenchText.fold("Équipier polyvalent")).isEqualTo("equipier polyvalent");
        assertThat(FrenchText.fold("MANAGER DE RESTAURANT")).isEqualTo("manager de restaurant");
    }

    @Test
    void keepsTheUnaccentedTextUntouched() {
        assertThat(FrenchText.fold("Manager de Restaurant")).isEqualTo("manager de restaurant");
    }

    @Test
    void foldsTheTypographicApostropheLikeTheAsciiOne() {
        assertThat(FrenchText.fold("Jusqu’au")).isEqualTo("jusqu'au");
        assertThat(FrenchText.fold("Jusqu'au")).isEqualTo("jusqu'au");
        assertThat(FrenchText.fold("Jusqu’au")).isEqualTo(FrenchText.fold("Jusqu'au"));
    }

    @Test
    void pairsEachAccentedCharacterWithItsCounterpart() {
        assertThat(FrenchText.accented()).hasSameSizeAs(FrenchText.plain());
        assertThat(FrenchText.plain()).hasSize(55);
    }
}
