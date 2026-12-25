package com.uxplima.uxmessentials.bootstrap.health;

import static org.assertj.core.api.Assertions.assertThat;

import com.uxplima.uxmessentials.shared.application.health.HealthResult;
import com.uxplima.uxmessentials.shared.application.health.HealthStatus;
import com.uxplima.uxmessentials.shared.domain.message.DoctorMessageKey;
import com.uxplima.uxmessentials.shared.domain.message.MessageLine;
import org.junit.jupiter.api.Test;

class PlaceholderExpansionHealthCheckTest {

    @Test
    void bothFormsAnsweringIsHealthy() {
        HealthResult result =
                new PlaceholderExpansionHealthCheck(() -> true, () -> true, () -> true, () -> true).check();

        assertThat(result.status()).isEqualTo(HealthStatus.OK);
    }

    @Test
    void onlyTheOlderFormAnsweringWarnsThatWeAreNotInTheSharedExpansion() {
        HealthResult result =
                new PlaceholderExpansionHealthCheck(() -> true, () -> false, () -> true, () -> true).check();

        assertThat(result.status()).isEqualTo(HealthStatus.WARN);
        assertThat(result.lines()).extracting(MessageLine::key).containsExactly(DoctorMessageKey.PLACEHOLDERS_OLD_FORM);
    }

    @Test
    void nothingPublishedWithPlaceholderApiPresentWarnsAboutTheGroups() {
        HealthResult result =
                new PlaceholderExpansionHealthCheck(() -> false, () -> false, () -> false, () -> true).check();

        assertThat(result.status()).isEqualTo(HealthStatus.WARN);
        assertThat(result.lines()).extracting(MessageLine::key).containsExactly(DoctorMessageKey.PLACEHOLDERS_NO_GROUP);
    }

    @Test
    void groupsEnabledButNothingHeldWarnsThatTheIdentifiersWereTaken() {
        HealthResult result =
                new PlaceholderExpansionHealthCheck(() -> false, () -> false, () -> true, () -> true).check();

        assertThat(result.status()).isEqualTo(HealthStatus.WARN);
        assertThat(result.lines()).extracting(MessageLine::key).containsExactly(DoctorMessageKey.PLACEHOLDERS_TAKEN);
    }
}
