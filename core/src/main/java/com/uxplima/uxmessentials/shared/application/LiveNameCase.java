package com.uxplima.uxmessentials.shared.application;

import java.util.Locale;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Supplier;

import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.domain.NameCase;

public final class LiveNameCase implements Supplier<NameCase> {

    public enum Setting {
        AUTO,
        SENSITIVE,
        INSENSITIVE;

        public static Setting parse(String raw, Logger log) {
            Objects.requireNonNull(raw, "raw");
            Objects.requireNonNull(log, "log");
            String wanted = raw.strip().toUpperCase(Locale.ROOT);
            for (Setting setting : values()) {
                if (setting.name().equals(wanted)) {
                    return setting;
                }
            }
            log.warn("event=name_case_unknown value={} using=auto expected=auto|sensitive|insensitive", raw);
            return AUTO;
        }
    }

    public interface Memory {

        Memory NONE = new Memory() {
            @Override
            public boolean detected() {
                return false;
            }

            @Override
            public void remember() {}

            @Override
            public void forget() {}
        };

        boolean detected();

        void remember();

        void forget();
    }

    private static final int OFFLINE_UUID_VERSION = 3;

    private final Setting setting;
    private final boolean authenticatedHere;
    private final Memory memory;
    private final Logger log;
    private volatile NameCase current;

    public LiveNameCase(Setting setting, NameCase reported, boolean authenticatedHere, Memory memory, Logger log) {
        this.setting = Objects.requireNonNull(setting, "setting");
        Objects.requireNonNull(reported, "reported");
        this.authenticatedHere = authenticatedHere;
        this.memory = Objects.requireNonNull(memory, "memory");
        this.log = Objects.requireNonNull(log, "log");
        this.current = switch (setting) {
            case SENSITIVE -> NameCase.SENSITIVE;
            case INSENSITIVE -> {
                memory.forget();
                yield NameCase.INSENSITIVE;
            }
            case AUTO -> start(reported);
        };
    }

    private NameCase start(NameCase reported) {
        if (authenticatedHere || reported == NameCase.SENSITIVE) {
            return reported;
        }
        if (memory.detected()) {
            log.warn("event=name_case_restored value=sensitive reason=offline_mode_join_seen_before hint=set"
                    + " lookup.name-case to insensitive to clear it");
            return NameCase.SENSITIVE;
        }
        return reported;
    }

    @Override
    public NameCase get() {
        return current;
    }

    public void observe(UUID account, String name) {
        Objects.requireNonNull(account, "account");
        Objects.requireNonNull(name, "name");
        if (setting != Setting.AUTO
                || authenticatedHere
                || current == NameCase.SENSITIVE
                || account.version() != OFFLINE_UUID_VERSION) {
            return;
        }
        synchronized (this) {
            if (current == NameCase.SENSITIVE) {
                return;
            }
            current = NameCase.SENSITIVE;
        }
        memory.remember();
        log.warn(
                "event=name_case_detected value=sensitive player={} uuid={} reason=offline_mode_uuid hint=set"
                        + " lookup.name-case to say so up front",
                name,
                account);
    }
}
