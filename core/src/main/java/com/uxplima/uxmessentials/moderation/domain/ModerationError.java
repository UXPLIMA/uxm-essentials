package com.uxplima.uxmessentials.moderation.domain;

/**
 * The modelled, expected failures of a moderation action, the {@code E} arm of a {@code Result} a use case
 * returns instead of throwing. Each value carries the {@link ModerationMessageKey} the adapter renders to the
 * actor, so the failure reason and its localized text never drift apart (the same pattern the teleport
 * context's {@code TeleportError} uses).
 *
 * <p>These are first-class outcomes, not exceptions: a target with the exempt node, a malformed duration, an
 * unknown jail, an {@code /unmute} of a player who is not muted. A genuinely exceptional fault (a corrupt
 * row, a null world handle) still throws.
 */
public enum ModerationError {

    /** The target holds the exempt node and cannot be sanctioned by anyone. */
    TARGET_EXEMPT(ModerationMessageKey.TARGET_EXEMPT),

    /**
     * The target is connected to another backend, so a live action (a kick, a freeze) cannot reach them from here.
     * The refusal names that backend, so the use case sends it with its placeholders itself.
     */
    TARGET_ELSEWHERE(ModerationMessageKey.TARGET_ELSEWHERE),

    /** The supplied duration string did not parse to a positive span. */
    BAD_DURATION(ModerationMessageKey.BAD_DURATION),

    /** The target name/UUID did not resolve to a known player. */
    UNKNOWN_TARGET(ModerationMessageKey.UNKNOWN_TARGET),

    /** The named jail is not configured in {@code moderation.conf}. */
    UNKNOWN_JAIL(ModerationMessageKey.JAIL_UNKNOWN),

    /**
     * The target is already muted, and a running mute is only changed by lifting it first. The refusal names the
     * running mute, so the use case sends it with its placeholders itself.
     */
    ALREADY_MUTED(ModerationMessageKey.MUTE_ALREADY_TIMED),

    /** The target is not online on any server, so a live action such as a kick had nobody to act on. */
    TARGET_OFFLINE(ModerationMessageKey.KICK_OFFLINE),

    /** The {@code /unmute} target was not muted. */
    NOT_MUTED(ModerationMessageKey.UNMUTE_NOT_MUTED),

    /** The target is already serving a jail sentence, the jail half of {@link #ALREADY_MUTED}. */
    ALREADY_JAILED(ModerationMessageKey.JAIL_ALREADY),

    /** The target is already frozen; a second freeze would only notify them again. */
    ALREADY_FROZEN(ModerationMessageKey.FREEZE_ALREADY),

    /** The target is not frozen, so there is nothing to release. */
    NOT_FROZEN(ModerationMessageKey.UNFREEZE_NOT_FROZEN),

    /** The {@code /unjail} target was not jailed. */
    NOT_JAILED(ModerationMessageKey.UNJAIL_NOT_JAILED),

    /** The {@code /unbanip} address was not banned. */
    NOT_IP_BANNED(ModerationMessageKey.UNBANIP_NOT_BANNED),

    /** The {@code /unban} target was not banned. */
    NOT_BANNED(ModerationMessageKey.BAN_NOT_BANNED),

    /**
     * A ban already in force, on the player or on the address, lasts longer than the requested one, which would cut
     * it short. The refusal names the running ban, so the use case sends it with its placeholders itself.
     */
    LONGER_BAN_RUNNING(ModerationMessageKey.BAN_ALREADY_LONGER),

    /**
     * The address is a relay every player behind Geyser or a proxy shares, so an IP ban on it would bar them all. The
     * refusal names the address, so the use case sends it with its placeholders itself.
     */
    SHARED_ADDRESS(ModerationMessageKey.BANIP_SHARED_ADDRESS),

    /** The {@code /punish} template name is not configured under {@code moderation.conf} {@code templates}. */
    UNKNOWN_TEMPLATE(ModerationMessageKey.TEMPLATE_UNKNOWN);

    private final ModerationMessageKey messageKey;

    ModerationError(ModerationMessageKey messageKey) {
        this.messageKey = messageKey;
    }

    /** The catalog key the adapter renders for this failure. */
    public ModerationMessageKey messageKey() {
        return messageKey;
    }
}
