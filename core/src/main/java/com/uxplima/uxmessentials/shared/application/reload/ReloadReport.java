package com.uxplima.uxmessentials.shared.application.reload;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import com.uxplima.uxmessentials.shared.application.module.ModuleId;
import org.jspecify.annotations.Nullable;

public record ReloadReport(List<Entry> entries) {

    public ReloadReport {
        entries = List.copyOf(entries);
    }

    public static ReloadReport runAll(List<ReloadTask> tasks) {
        return run(tasks, null);
    }

    public static ReloadReport run(List<ReloadTask> tasks, @Nullable ModuleId only) {
        Objects.requireNonNull(tasks, "tasks");
        List<Entry> results = new ArrayList<>();
        boolean scopeMatched = false;
        for (ReloadTask task : tasks) {
            if (!inScope(task, only)) {
                continue;
            }
            scopeMatched |= task.module().isPresent();
            ReloadTask safe = task.safe();
            results.add(new Entry(safe.name(), safe.run()));
        }
        if (only != null && !scopeMatched) {
            results.add(new Entry(
                    only.value(),
                    ReloadResult.restartRequired("no live-reload hook; restart the server to apply changes")));
        }
        return new ReloadReport(results);
    }

    private static boolean inScope(ReloadTask task, @Nullable ModuleId only) {
        return only == null || task.module().isEmpty() || task.module().get().equals(only);
    }

    public ReloadStatus overall() {
        return entries.stream().map(entry -> entry.result().status()).reduce(ReloadStatus.APPLIED, ReloadStatus::worst);
    }

    public boolean hasFailure() {
        return overall() == ReloadStatus.FAILED;
    }

    public record Entry(String name, ReloadResult result) {
        public Entry {
            Objects.requireNonNull(name, "name");
            Objects.requireNonNull(result, "result");
        }
    }
}
