package com.uxplima.uxmessentials.shared.application.health;

import java.util.List;
import java.util.Objects;

public record HealthReport(List<Entry> entries) {

    public HealthReport {
        entries = List.copyOf(entries);
    }

    public static HealthReport run(List<HealthCheck> checks) {
        Objects.requireNonNull(checks, "checks");
        List<Entry> results = checks.stream()
                .map(check -> {
                    HealthCheck safe = check.safe();
                    return new Entry(safe.name(), safe.check());
                })
                .toList();
        return new HealthReport(results);
    }

    public HealthStatus overall() {
        return entries.stream().map(entry -> entry.result().status()).reduce(HealthStatus.OK, HealthStatus::worst);
    }

    public boolean hasFailure() {
        return overall() == HealthStatus.FAIL;
    }

    public record Entry(String name, HealthResult result) {
        public Entry {
            Objects.requireNonNull(name, "name");
            Objects.requireNonNull(result, "result");
        }
    }
}
