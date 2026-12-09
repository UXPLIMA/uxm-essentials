package com.uxplima.uxmessentials.messaging.domain;

import static com.uxplima.uxmessentials.testing.Fixtures.ALEX;
import static com.uxplima.uxmessentials.testing.Fixtures.SAM;
import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

/**
 * Requests ({@code /tpa}, {@code /tpahere}, {@code /trade}) are refused only by an {@code /ignore} for everything: an
 * ignore of messages or of mail alone leaves them through.
 */
class IgnoreRequestTest {

    @Test
    void anIgnoreForEverythingRefusesRequests() {
        IgnoreList list = IgnoreList.empty(ALEX).ignore(SAM, IgnoreScope.ALL);

        assertThat(list.blocks(SAM, IgnoreChannel.REQUEST)).isTrue();
    }

    @Test
    void anIgnoreOfMessagesOrMailAloneLetsRequestsThrough() {
        assertThat(IgnoreList.empty(ALEX).ignore(SAM, IgnoreScope.MESSAGES).blocks(SAM, IgnoreChannel.REQUEST))
                .isFalse();
        assertThat(IgnoreList.empty(ALEX).ignore(SAM, IgnoreScope.MAIL).blocks(SAM, IgnoreChannel.REQUEST))
                .isFalse();
    }

    @Test
    void aPlayerNobodyIgnoredIsNotRefused() {
        assertThat(IgnoreList.empty(ALEX).blocks(SAM, IgnoreChannel.REQUEST)).isFalse();
    }
}
