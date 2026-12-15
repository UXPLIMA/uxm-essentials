package com.uxplima.uxmessentials.shared.application.reload;

import java.util.Objects;
import java.util.Optional;

import com.uxplima.uxmessentials.shared.application.module.ModuleId;
import org.jspecify.annotations.Nullable;

public interface ReloadTask {

    String name();

    default Optional<ModuleId> module() {
        return Optional.empty();
    }

    ReloadResult run();

    default ReloadTask safe() {
        ReloadTask delegate = this;
        return new ReloadTask() {
            @Override
            public String name() {
                return delegate.name();
            }

            @Override
            public Optional<ModuleId> module() {
                return delegate.module();
            }

            @Override
            public ReloadResult run() {
                try {
                    return delegate.run();
                } catch (RuntimeException reloadFailure) {
                    String detail = reloadFailure.getMessage();
                    return ReloadResult.failed("reload errored: " + (detail == null ? reloadFailure : detail));
                }
            }
        };
    }

    static ReloadTask kernel(String name, Runnable action, String message) {
        Objects.requireNonNull(name, "name");
        return of(name, null, action, message);
    }

    static ReloadTask forModule(ModuleId module, Runnable action, String message) {
        Objects.requireNonNull(module, "module");
        return of(module.value(), module, action, message);
    }

    private static ReloadTask of(String name, @Nullable ModuleId module, Runnable action, String message) {
        Objects.requireNonNull(action, "action");
        Objects.requireNonNull(message, "message");
        return new ReloadTask() {
            @Override
            public String name() {
                return name;
            }

            @Override
            public Optional<ModuleId> module() {
                return Optional.ofNullable(module);
            }

            @Override
            public ReloadResult run() {
                action.run();
                return ReloadResult.applied(message);
            }
        };
    }
}
