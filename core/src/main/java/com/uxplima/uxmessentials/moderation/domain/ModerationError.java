package com.uxplima.uxmessentials.moderation.domain;

public enum ModerationError {
    TARGET_EXEMPT(ModerationMessageKey.TARGET_EXEMPT),

    TARGET_ELSEWHERE(ModerationMessageKey.TARGET_ELSEWHERE),

    BAD_DURATION(ModerationMessageKey.BAD_DURATION),

    UNKNOWN_TARGET(ModerationMessageKey.UNKNOWN_TARGET),

    UNKNOWN_JAIL(ModerationMessageKey.JAIL_UNKNOWN),

    ALREADY_MUTED(ModerationMessageKey.MUTE_ALREADY_TIMED),

    TARGET_OFFLINE(ModerationMessageKey.KICK_OFFLINE),

    NOT_MUTED(ModerationMessageKey.UNMUTE_NOT_MUTED),

    ALREADY_JAILED(ModerationMessageKey.JAIL_ALREADY),

    ALREADY_FROZEN(ModerationMessageKey.FREEZE_ALREADY),

    NOT_FROZEN(ModerationMessageKey.UNFREEZE_NOT_FROZEN),

    NOT_JAILED(ModerationMessageKey.UNJAIL_NOT_JAILED),

    NOT_IP_BANNED(ModerationMessageKey.UNBANIP_NOT_BANNED),

    NOT_BANNED(ModerationMessageKey.BAN_NOT_BANNED),

    LONGER_BAN_RUNNING(ModerationMessageKey.BAN_ALREADY_LONGER),

    SHARED_ADDRESS(ModerationMessageKey.BANIP_SHARED_ADDRESS),

    UNKNOWN_TEMPLATE(ModerationMessageKey.TEMPLATE_UNKNOWN);

    private final ModerationMessageKey messageKey;

    ModerationError(ModerationMessageKey messageKey) {
        this.messageKey = messageKey;
    }

    public ModerationMessageKey messageKey() {
        return messageKey;
    }
}
