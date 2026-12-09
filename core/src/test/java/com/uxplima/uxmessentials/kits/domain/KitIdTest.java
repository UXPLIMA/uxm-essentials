package com.uxplima.uxmessentials.kits.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.uxplima.uxmessentials.shared.domain.InvalidNameException;
import org.junit.jupiter.api.Test;

/**
 * A kit id is trimmed and lower-cased; a blank or overlong one is a typing mistake that carries the limit. A new kit
 * may only be named with letters, digits, {@code -} and {@code _}, since its id becomes a file name.
 */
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
