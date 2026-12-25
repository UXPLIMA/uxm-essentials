package com.uxplima.uxmessentials.shared.application.health;

import com.uxplima.uxmessentials.shared.domain.message.DoctorMessageKey;
import com.uxplima.uxmessentials.shared.domain.message.MessageLine;

public interface RepairableHealthCheck extends HealthCheck {

    RepairResult repair();

    default RepairResult repairSafely() {
        try {
            return repair();
        } catch (RuntimeException repairFailure) {
            String detail = repairFailure.getMessage();
            return RepairResult.failed(
                    MessageLine.of(DoctorMessageKey.ERRORED, "reason", detail == null ? repairFailure : detail));
        }
    }
}
