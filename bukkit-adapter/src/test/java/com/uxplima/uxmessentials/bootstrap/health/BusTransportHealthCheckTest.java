package com.uxplima.uxmessentials.bootstrap.health;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.util.Optional;
import java.util.OptionalLong;

import com.uxplima.uxmessentials.shared.adapter.outbound.bus.BusHealth;
import com.uxplima.uxmessentials.shared.application.health.HealthResult;
import com.uxplima.uxmessentials.shared.application.health.HealthStatus;
import com.uxplima.uxmessentials.shared.domain.message.DoctorMessageKey;
import com.uxplima.uxmessentials.shared.domain.message.MessageLine;
import org.junit.jupiter.api.Test;

class BusTransportHealthCheckTest {

    private static final long NOW = 1_700_000_000_000L;
    private static final Duration WINDOW = Duration.ofSeconds(90);

    private static final BusHealth.ProxyLink NOT_STARTED = link(false, OptionalLong.empty(), false);
    private static final BusHealth.ProxyLink NEVER_ANSWERED = link(true, OptionalLong.empty(), false);
    private static final BusHealth.ProxyLink NOBODY_ONLINE = link(true, OptionalLong.empty(), true);
    private static final BusHealth.ProxyLink NO_SECRET =
            new BusHealth.ProxyLink(false, false, OptionalLong.empty(), false, 0, OptionalLong.empty());

    private static BusHealth.ProxyLink link(boolean registered, OptionalLong answer, boolean waitingForPlayer) {
        return new BusHealth.ProxyLink(true, registered, answer, waitingForPlayer, 0, OptionalLong.empty());
    }

    private static BusHealth.ProxyLink answered(long millisAgo) {
        return link(true, OptionalLong.of(NOW - millisAgo), false);
    }

    private static BusHealth.ProxyLink answeredButRefused(long refusedMillisAgo) {
        return new BusHealth.ProxyLink(
                true, true, OptionalLong.of(NOW - 5_000), false, 3, OptionalLong.of(NOW - refusedMillisAgo));
    }

    private static HealthResult check(String transport, Optional<BusHealth.ProxyLink> proxy, Optional<Boolean> redis) {
        BusHealth health = new FakeBusHealth(true, transport, proxy, redis);
        return new BusTransportHealthCheck(health, () -> NOW).check();
    }

    @Test
    void aDisabledBusIsReportedAsLocalOnly() {
        BusHealth health = new FakeBusHealth(false, "velocity", Optional.of(NEVER_ANSWERED), Optional.empty());

        HealthResult result = new BusTransportHealthCheck(health, () -> NOW).check();

        assertThat(result.status()).isEqualTo(HealthStatus.OK);
        assertThat(result.lines()).extracting(MessageLine::key).containsExactly(DoctorMessageKey.BUS_OFF);
    }

    @Test
    void aRegisteredChannelWithNoAnswerFromTheProxyIsNotConnected() {
        HealthResult result = check("velocity", Optional.of(NEVER_ANSWERED), Optional.empty());

        assertThat(result.status()).isEqualTo(HealthStatus.WARN);
        assertThat(result.lines())
                .extracting(MessageLine::key)
                .containsExactly(DoctorMessageKey.BUS_ON, DoctorMessageKey.BUS_PROXY_NEVER);
    }

    @Test
    void onTheProxyAloneNobodyOnlineIsAWarningThatSaysSoFirst() {
        HealthResult result = check("velocity", Optional.of(NOBODY_ONLINE), Optional.empty());

        assertThat(result.status()).isEqualTo(HealthStatus.WARN);
        assertThat(result.lines())
                .extracting(MessageLine::key)
                .containsExactly(DoctorMessageKey.BUS_ON, DoctorMessageKey.BUS_PROXY_IDLE);
    }

    @Test
    void withBothCarriersAProxyIdleForWantOfAPlayerIsNoFaultWhileRedisCarries() {
        HealthResult carried = check("both", Optional.of(NOBODY_ONLINE), Optional.of(true));
        HealthResult uncarried = check("both", Optional.of(NOBODY_ONLINE), Optional.of(false));

        assertThat(carried.status()).isEqualTo(HealthStatus.OK);
        assertThat(carried.lines())
                .extracting(MessageLine::key)
                .containsExactly(
                        DoctorMessageKey.BUS_ON, DoctorMessageKey.BUS_PROXY_IDLE, DoctorMessageKey.BUS_REDIS_UP);
        assertThat(uncarried.status()).isEqualTo(HealthStatus.WARN);
    }

    @Test
    void aProxyThatAnsweredWithinTheWindowIsConnected() {
        HealthResult result = check("velocity", Optional.of(answered(12_000)), Optional.empty());

        assertThat(result.status()).isEqualTo(HealthStatus.OK);
        assertThat(result.lines()).contains(MessageLine.of(DoctorMessageKey.BUS_PROXY_CONNECTED, "seconds", 12));
    }

    @Test
    void aProxyThatFellSilentLongerThanTheWindowIsNotConnected() {
        HealthResult result = check("velocity", Optional.of(answered(WINDOW.toMillis() + 1)), Optional.empty());

        assertThat(result.status()).isEqualTo(HealthStatus.WARN);
        assertThat(result.lines()).contains(MessageLine.of(DoctorMessageKey.BUS_PROXY_SILENT, "seconds", 90));
    }

    @Test
    void aBusThatHasNotStartedIsNotConnected() {
        HealthResult result = check("velocity", Optional.of(NOT_STARTED), Optional.empty());

        assertThat(result.status()).isEqualTo(HealthStatus.WARN);
        assertThat(result.lines())
                .extracting(MessageLine::key)
                .containsExactly(DoctorMessageKey.BUS_ON, DoctorMessageKey.BUS_PROXY_STARTING);
    }

    @Test
    void withoutASecretTheProxyCarrierIsOffAndTheLineNamesTheKey() {
        HealthResult result = check("velocity", Optional.of(NO_SECRET), Optional.empty());

        assertThat(result.status()).isEqualTo(HealthStatus.WARN);
        assertThat(result.lines())
                .extracting(MessageLine::key)
                .containsExactly(DoctorMessageKey.BUS_ON, DoctorMessageKey.BUS_PROXY_OFF);
    }

    @Test
    void framesRefusedWithinTheWindowAreAWarningEvenWhileTheProxyAnswers() {
        HealthResult recent = check("velocity", Optional.of(answeredButRefused(10_000)), Optional.empty());
        HealthResult old = check("velocity", Optional.of(answeredButRefused(WINDOW.toMillis() + 1)), Optional.empty());

        assertThat(recent.status()).isEqualTo(HealthStatus.WARN);
        assertThat(recent.lines())
                .contains(
                        MessageLine.of(DoctorMessageKey.BUS_PROXY_CONNECTED, "seconds", 5),
                        MessageLine.of(DoctorMessageKey.BUS_PROXY_REFUSED, "count", 3, "seconds", 10));
        assertThat(old.status()).isEqualTo(HealthStatus.OK);
        assertThat(old.lines())
                .extracting(MessageLine::key)
                .containsExactly(DoctorMessageKey.BUS_ON, DoctorMessageKey.BUS_PROXY_CONNECTED);
    }

    @Test
    void redisIsConnectedWhileItsConnectionIsUp() {
        assertThat(check("redis", Optional.empty(), Optional.of(true)).status()).isEqualTo(HealthStatus.OK);

        HealthResult down = check("redis", Optional.empty(), Optional.of(false));
        assertThat(down.status()).isEqualTo(HealthStatus.WARN);
        assertThat(down.lines())
                .extracting(MessageLine::key)
                .containsExactly(DoctorMessageKey.BUS_ON, DoctorMessageKey.BUS_REDIS_DOWN);
    }

    @Test
    void withBothCarriersALiveRedisDoesNotHideASilentProxy() {
        HealthResult result = check("both", Optional.of(NEVER_ANSWERED), Optional.of(true));

        assertThat(result.status()).isEqualTo(HealthStatus.WARN);
        assertThat(result.lines())
                .extracting(MessageLine::key)
                .containsExactly(
                        DoctorMessageKey.BUS_ON, DoctorMessageKey.BUS_PROXY_NEVER, DoctorMessageKey.BUS_REDIS_UP);
    }

    @Test
    void withBothCarriersWorkingTheLineIsOk() {
        HealthResult result = check("both", Optional.of(answered(5_000)), Optional.of(true));

        assertThat(result.status()).isEqualTo(HealthStatus.OK);
        assertThat(result.lines())
                .extracting(MessageLine::key)
                .containsExactly(
                        DoctorMessageKey.BUS_ON, DoctorMessageKey.BUS_PROXY_CONNECTED, DoctorMessageKey.BUS_REDIS_UP);
    }

    private record FakeBusHealth(
            boolean enabled, String transport, Optional<BusHealth.ProxyLink> proxy, Optional<Boolean> redisConnected)
            implements BusHealth {

        @Override
        public Duration answerWindow() {
            return WINDOW;
        }
    }
}
