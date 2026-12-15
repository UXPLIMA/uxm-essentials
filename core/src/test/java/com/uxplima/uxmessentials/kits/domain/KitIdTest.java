package com.uxplima.uxmessentials.kits.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.uxplima.uxmessentials.shared.domain.InvalidNameException;
import org.junit.jupiter.api.Test;

class KitIdTest {

    @Test
    void aBlankOrOverlongIdCarriesTheLimit() {
        assertThatThrownBy(() -> KitId.of("x".repeat(65)))
                .isInstanceOfSatisfying(
                        InvalidNameException.class,
                        invalid -> assertThat(invalid.maxLength()).isEqualTo(64));
        assertThatThrownBy(() -> KitId.of("   ")).isInstanceOf(InvalidNameException.class);
    }

    @Test
    void aNewKitIdHoldsOnlyLettersDigitsDashesAndUnderscores() {
        assertThat(KitId.creatable("Starter")).isTrue();
        assertThat(KitId.creatable("başlangıç-2_a")).isTrue();
        assertThat(KitId.creatable("a/b")).isFalse();
        assertThat(KitId.creatable("..")).isFalse();
        assertThat(KitId.creatable("<red>x")).isFalse();
        assertThat(KitId.creatable("dot.ted")).isFalse();
        assertThat(KitId.creatable("")).isFalse();
        assertThat(KitId.creatable("x".repeat(65))).isFalse();
    }
}
