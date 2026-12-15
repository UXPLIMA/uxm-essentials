package com.uxplima.uxmessentials.teleport.domain;

import com.uxplima.uxmessentials.shared.domain.message.MessageKey;
import com.uxplima.uxmessentials.shared.domain.message.SharedMessageKey;

public enum TeleportError {
    SELF_REQUEST(TeleportMessageKey.TPA_SELF),

    TARGET_OFFLINE(TeleportMessageKey.TPA_TARGET_OFFLINE),

    TARGET_TOGGLED_OFF(TeleportMessageKey.TPA_TOGGLED_OFF),

    REQUESTER_BLOCKED(TeleportMessageKey.TPA_BLOCKED),

    NO_PENDING_REQUEST(TeleportMessageKey.TPA_NONE_PENDING),

    REQUEST_EXPIRED(TeleportMessageKey.TPA_EXPIRED),

    ON_COOLDOWN(TeleportMessageKey.COOLDOWN_ACTIVE),

    NO_BACK_LOCATION(TeleportMessageKey.BACK_NONE),

    BACK_ON_DEATH_DENIED(TeleportMessageKey.BACK_DEATH_DENIED),

    BACK_ON_DEATH_DELAY(TeleportMessageKey.BACK_DEATH_DELAY),

    RTP_WORLD_DISALLOWED(TeleportMessageKey.RTP_DISALLOWED),

    RTP_NO_SAFE_LOCATION(TeleportMessageKey.RTP_NO_LOCATION),

    RTP_CANT_AFFORD(TeleportMessageKey.RTP_CANT_AFFORD),

    RTP_CHARGE_FAILED(TeleportMessageKey.RTP_CHARGE_FAILED),

    RTP_REFUND_FAILED(TeleportMessageKey.RTP_REFUND_FAILED),

    RTP_BIOME_UNKNOWN(TeleportMessageKey.RTP_BIOME_UNKNOWN),

    RTP_BIOME_NOT_FOUND(TeleportMessageKey.RTP_BIOME_NOT_FOUND),

    SPAWN_UNRESOLVED(TeleportMessageKey.SPAWN_UNRESOLVED),

    JAILED(TeleportMessageKey.JAILED),

    FROZEN(TeleportMessageKey.FROZEN),

    COMBAT_TAGGED(TeleportMessageKey.COMBAT_TAGGED),

    VETOED(SharedMessageKey.COMMON_ACTION_VETOED);

    private final MessageKey messageKey;

    TeleportError(MessageKey messageKey) {
        this.messageKey = messageKey;
    }

    public MessageKey messageKey() {
        return messageKey;
    }
}
