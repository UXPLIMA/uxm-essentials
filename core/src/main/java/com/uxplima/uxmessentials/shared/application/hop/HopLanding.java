package com.uxplima.uxmessentials.shared.application.hop;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;

@FunctionalInterface
public interface HopLanding {

    void land(PlayerRef who, Runnable onLanded, Runnable onMissed);

    static Runnable missOnFailure(Runnable step, Runnable onMissed) {
        return () -> {
            try {
                step.run();
            } catch (RuntimeException failed) {
                onMissed.run();
                throw failed;
            }
        };
    }
}
