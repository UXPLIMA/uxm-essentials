package com.uxplima.uxmessentials.shared.application.health;

public interface RepairableHealthCheck extends HealthCheck {

    RepairResult repair();

    default RepairResult repairSafely() {
        try {
            return repair();
        } catch (RuntimeException repairFailure) {
            String detail = repairFailure.getMessage();
            return RepairResult.failed("repair errored: " + (detail == null ? repairFailure : detail));
        }
    }
}
