package com.uxplima.uxmessentials.moderation.application;

import java.time.Duration;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.function.LongSupplier;

import com.uxplima.uxmessentials.shared.application.port.Logger;

final class ReadFailureLog {

    static final Duration QUIET = Duration.ofMinutes(1);

    private final Logger log;
    private final LongSupplier nanoTime;
    private final Map<String, Spell> spells = new HashMap<>();
    private volatile boolean failing;

    ReadFailureLog(Logger log, LongSupplier nanoTime) {
        this.log = Objects.requireNonNull(log, "log");
        this.nanoTime = Objects.requireNonNull(nanoTime, "nanoTime");
    }

    synchronized void failed(String event, String detail, RuntimeException failure) {
        failing = true;
        long now = nanoTime.getAsLong();
        Spell spell = spells.get(event);
        if (spell != null && now - spell.loggedAt() < QUIET.toNanos()) {
            spells.put(event, new Spell(spell.loggedAt(), spell.unlogged() + 1));
            return;
        }
        int unlogged = spell == null ? 0 : spell.unlogged();
        log.error("event=" + event + " " + detail + " unlogged=" + unlogged, failure);
        spells.put(event, new Spell(now, 0));
    }

    void succeeded() {
        if (!failing) {
            return;
        }
        synchronized (this) {
            int unlogged = spells.values().stream().mapToInt(Spell::unlogged).sum();
            if (unlogged > 0) {
                log.info("event=mute_read_recovered unlogged=" + unlogged);
            }
            spells.clear();
            failing = false;
        }
    }

    private record Spell(long loggedAt, int unlogged) {}
}
