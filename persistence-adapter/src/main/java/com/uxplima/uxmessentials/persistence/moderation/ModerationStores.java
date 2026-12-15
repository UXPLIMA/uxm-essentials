package com.uxplima.uxmessentials.persistence.moderation;

import java.util.Objects;

import com.uxplima.uxmessentials.moderation.application.port.CaseCopies;
import com.uxplima.uxmessentials.moderation.application.port.ExemptionSightings;
import com.uxplima.uxmessentials.moderation.application.port.JailLocationStore;
import com.uxplima.uxmessentials.moderation.application.port.ModerationRepository;
import com.uxplima.uxmessentials.moderation.application.port.SanctionHistory;
import com.uxplima.uxmessentials.persistence.runtime.Persistence;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class ModerationStores {

    private ModerationStores() {}

    public static ModerationRepository repository(Persistence persistence) {
        Objects.requireNonNull(persistence, "persistence");
        return new JooqModerationRepository(persistence.dsl());
    }

    public static JailLocationStore jailLocationStore(Persistence persistence) {
        Objects.requireNonNull(persistence, "persistence");
        return new JooqJailLocationStore(persistence.dsl());
    }

    public static CaseCopies caseCopies(Persistence persistence) {
        Objects.requireNonNull(persistence, "persistence");
        return new JooqCaseCopies(persistence.dsl());
    }

    public static SanctionHistory sanctionHistory(Persistence persistence) {
        Objects.requireNonNull(persistence, "persistence");
        return new JooqSanctionHistory(persistence.dsl());
    }

    public static ExemptionSightings exemptionSightings(Persistence persistence) {
        Objects.requireNonNull(persistence, "persistence");
        return new JooqExemptionSightings(persistence.dsl());
    }
}
