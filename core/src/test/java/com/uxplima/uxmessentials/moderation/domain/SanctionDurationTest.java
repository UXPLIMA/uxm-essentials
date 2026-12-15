package com.uxplima.uxmessentials.moderation.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;

import org.junit.jupiter.api.Test;

class SanctionDurationTest {

    @Test
    void aMenuReadsEachUnitApart() {
        Duration left = Duration.ofDays(2).plusHours(23).plusMinutes(57).plusSeconds(16);

        assertThat(SanctionDuration.readable(left)).isEqualTo("2d 23h 57m 16s");
    }

    @Test
    void theCompactFormStaysAsCommandsWriteIt() {
        Duration left = Duration.ofDays(2).plusHours(23).plusMinutes(57).plusSeconds(16);

        assertThat(SanctionDuration.format(left)).isEqualTo("2d23h57m16s");
    }

    @Test
    void aSingleUnitOrNothingLeftHasNoSpace() {
        assertThat(SanctionDuration.readable(Duration.ofHours(3))).isEqualTo("3h");
        assertThat(SanctionDuration.readable(Duration.ZERO)).isEqualTo("0s");
    }
}
