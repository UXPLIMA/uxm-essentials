package com.uxplima.uxmessentials.bootstrap.health;

import com.uxplima.uxmessentials.shared.application.health.HealthCheck;
import com.uxplima.uxmessentials.shared.application.health.HealthResult;
import com.uxplima.uxmessentials.shared.domain.message.DoctorMessageKey;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class SchedulerHealthCheck implements HealthCheck {

    private static final String FOLIA_MARKER_CLASS = "io.papermc.paper.threadedregions.RegionizedServer";

    @Override
    public String name() {
        return "scheduler";
    }

    @Override
    public HealthResult check() {
        return HealthResult.ok(isFolia() ? DoctorMessageKey.SCHEDULER_FOLIA : DoctorMessageKey.SCHEDULER_PAPER);
    }

    private static boolean isFolia() {
        try {
            Class.forName(FOLIA_MARKER_CLASS);
            return true;
        } catch (ClassNotFoundException notFolia) {
            return false;
        }
    }
}
