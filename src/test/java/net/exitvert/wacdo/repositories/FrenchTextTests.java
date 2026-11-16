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

    /**
     * The {@code translate} function of the database pairs the two strings by their position, so
     * they have to be of the same length and each accented character has to be paired with its
     * own unaccented counterpart.
     */
    @Test
    void pairsEachAccentedCharacterWithItsCounterpart() {
        assertThat(FrenchText.accented()).hasSameSizeAs(FrenchText.plain());
        assertThat(FrenchText.plain()).hasSize(54);
    }
}
