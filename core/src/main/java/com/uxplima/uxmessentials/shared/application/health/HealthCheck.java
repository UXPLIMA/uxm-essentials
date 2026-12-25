package com.uxplima.uxmessentials.shared.application.health;

import com.uxplima.uxmessentials.shared.domain.message.DoctorMessageKey;

public interface HealthCheck {

    String name();

    HealthResult check();

    default HealthCheck safe() {
        HealthCheck delegate = this;
        return new HealthCheck() {
            @Override
            public String name() {
                return delegate.name();
            }

            @Override
            public HealthResult check() {
                try {
                    return delegate.check();
                } catch (RuntimeException probeFailure) {
                    String detail = probeFailure.getMessage();
                    return HealthResult.fail(
                            DoctorMessageKey.ERRORED, "reason", detail == null ? probeFailure : detail);
                }
            }
        };
    }
}
