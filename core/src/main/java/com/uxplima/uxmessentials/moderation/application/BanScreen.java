package com.uxplima.uxmessentials.moderation.application;

import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import com.uxplima.uxmessentials.moderation.application.port.Sanctions;
import com.uxplima.uxmessentials.moderation.domain.DrawnReason;
import com.uxplima.uxmessentials.moderation.domain.ModerationMessageKey;
import com.uxplima.uxmessentials.moderation.domain.SanctionDuration;
import com.uxplima.uxmessentials.moderation.domain.TempbanState;
import com.uxplima.uxmessentials.shared.application.message.Notifier;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.message.MessageKey;

record BanScreen(MessageKey key, Map<String, String> placeholders, Optional<DrawnReason> drawn) {

    BanScreen {
        Objects.requireNonNull(key, "key");
        Objects.requireNonNull(drawn, "drawn");
        placeholders = Map.copyOf(placeholders);
    }

    static BanScreen of(TempbanState.Active ban, Instant now) {
        Objects.requireNonNull(ban, "ban");
        Objects.requireNonNull(now, "now");
        String reason = ban.reason().orElse("");
        Optional<Instant> end = SanctionStrength.endOf(ban);
        if (end.isEmpty()) {
            return new BanScreen(ModerationMessageKey.BAN_KICK, Map.of("reason", reason), ban.drawnReason());
        }
        String left = SanctionDuration.format(Duration.between(now, end.get()));
        return new BanScreen(
                ModerationMessageKey.TEMPBAN_KICK, Map.of("duration", left, "reason", reason), ban.drawnReason());
    }

    String render(Notifier notifier, PlayerRef who) {
        return notifier.render(who, key, readBy(notifier, who));
    }

    private Map<String, String> readBy(Notifier notifier, PlayerRef who) {
        if (drawn.isEmpty()) {
            return placeholders;
        }
        Map<String, String> read = new HashMap<>(placeholders);
        read.put("reason", SanctionReasons.shown(notifier::render, who, Optional.empty(), drawn));
        return read;
    }

    void kick(Sanctions sanctions, Notifier notifier, PlayerRef target) {
        sanctions.kick(target, key, render(notifier, target));
    }
}
