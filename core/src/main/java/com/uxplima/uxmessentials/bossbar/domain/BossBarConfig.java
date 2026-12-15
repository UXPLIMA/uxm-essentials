package com.uxplima.uxmessentials.bossbar.domain;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Function;

import com.uxplima.uxmessentials.shared.display.ConditionContext;

public record BossBarConfig(List<BossBarDefinition> bars) {

    public BossBarConfig {
        bars = List.copyOf(Objects.requireNonNull(bars, "bars"));
    }

    public static BossBarConfig empty() {
        return new BossBarConfig(List.of());
    }

    public Optional<BossBarDefinition> byId(String id) {
        Objects.requireNonNull(id, "id");
        return bars.stream().filter(bar -> bar.id().equalsIgnoreCase(id)).findFirst();
    }

    public List<Shown> shownTo(ConditionContext ctx, Instant now, Function<String, Optional<BossBarWindow>> announced) {
        Objects.requireNonNull(ctx, "ctx");
        Objects.requireNonNull(now, "now");
        Objects.requireNonNull(announced, "announced");
        List<Shown> shown = new ArrayList<>();
        for (BossBarDefinition bar : bars) {
            if (!bar.condition().matches(ctx)) {
                continue;
            }
            Optional<BossBarWindow> announcement = announced.apply(bar.id()).filter(window -> window.activeAt(now));
            if (announcement.isPresent()) {
                shown.add(new Shown(bar, announcement));
            } else if (!bar.announcementOnly()
                    && bar.window().map(window -> window.activeAt(now)).orElse(true)) {
                shown.add(new Shown(bar, bar.window()));
            }
        }
        return List.copyOf(shown);
    }

    public record Shown(BossBarDefinition bar, Optional<BossBarWindow> clock) {

        public Shown {
            Objects.requireNonNull(bar, "bar");
            Objects.requireNonNull(clock, "clock");
        }
    }
}
