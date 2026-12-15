package com.uxplima.uxmessentials.moderation.application;

import java.util.Map;

import com.uxplima.uxmessentials.moderation.domain.SanctionAction;
import com.uxplima.uxmessentials.moderation.domain.SanctionHistoryEntry;
import com.uxplima.uxmessentials.shared.application.message.Notifier;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;

final class SanctionHistoryLine {

    private SanctionHistoryLine() {}

    static Map<String, String> of(Notifier notifier, PlayerRef viewer, SanctionHistoryEntry row) {
        return Map.of(
                "action", label(row.action()),
                "issuer", row.actor().name(),
                "reason", SanctionReasons.shown(notifier::render, viewer, row.reason(), row.drawnReason()),
                "expires", row.expiry().map(Object::toString).orElse(""),
                "ip", row.ip().orElse(""),
                "when", row.at().toString());
    }

    static String label(SanctionAction action) {
        return switch (action) {
            case BAN -> "ban";
            case UNBAN -> "unban";
            case MUTE -> "mute";
            case UNMUTE -> "unmute";
            case WARN -> "warn";
            case KICK -> "kick";
        };
    }
}
