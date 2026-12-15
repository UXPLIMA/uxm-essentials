package com.uxplima.uxmessentials.moderation.application;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import com.uxplima.uxmessentials.moderation.application.port.Sanctions;
import com.uxplima.uxmessentials.moderation.domain.IpBan;
import com.uxplima.uxmessentials.moderation.domain.ModerationMessageKey;
import com.uxplima.uxmessentials.shared.application.message.Notifier;

final class IpBanKick {

    private IpBanKick() {}

    static void kickEveryoneOn(
            IpBan ban, Optional<UUID> actor, ModerationGuard guard, Sanctions sanctions, Notifier notifier) {
        sanctions.kickAddress(
                ban.ip(),
                player -> !actor.equals(Optional.of(player.uuid())) && !guard.isExempt(player),
                player -> notifier.render(
                        player,
                        ModerationMessageKey.BANIP_KICK,
                        Map.of(
                                "reason",
                                SanctionReasons.shown(notifier::render, player, ban.reason(), ban.drawnReason()))));
    }
}
