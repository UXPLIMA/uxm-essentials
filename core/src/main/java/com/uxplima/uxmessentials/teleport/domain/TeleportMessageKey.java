package com.uxplima.uxmessentials.teleport.domain;

import com.uxplima.uxmessentials.shared.domain.message.MessageKey;

public enum TeleportMessageKey implements MessageKey {
    TPA_SENT("teleport.tpa.sent"),
    TPA_RECEIVED("teleport.tpa.received"),
    TPA_HERE_RECEIVED("teleport.tpa.here-received"),
    TPA_ACCEPTED("teleport.tpa.accepted"),
    TPA_DENIED("teleport.tpa.denied"),
    TPA_CANCELLED("teleport.tpa.cancelled"),
    TPA_EXPIRED("teleport.tpa.expired"),
    TPA_SELF("teleport.tpa.self"),
    TPA_TARGET_OFFLINE("teleport.tpa.target-offline"),
    TPA_TOGGLED_OFF("teleport.tpa.toggled-off"),
    TPA_MOVER_REFUSED("teleport.tpa.mover-refused"),
    TPA_BLOCKED("teleport.tpa.blocked"),
    TPA_NONE_PENDING("teleport.tpa.none-pending"),
    TPA_LIST_HEADER("teleport.tpa.list-header"),
    TPA_LIST_ENTRY("teleport.tpa.list-entry"),
    TPA_TOGGLE_ON("teleport.tpa.toggle-on"),
    TPA_TOGGLE_OFF("teleport.tpa.toggle-off"),
    TPA_DENIED_REMOTE("teleport.tpa.denied-remote"),

    CROSS_SERVER_SENDING("teleport.cross-server.sending"),
    CROSS_SERVER_ARRIVED("teleport.cross-server.arrived"),
    CROSS_SERVER_TIMED_OUT("teleport.cross-server.timed-out"),
    CROSS_SERVER_MISROUTED("teleport.cross-server.misrouted"),
    CROSS_SERVER_FAILED("teleport.cross-server.failed"),
    CROSS_SERVER_UNAVAILABLE("teleport.cross-server.unavailable"),
    CROSS_SERVER_REFUNDED("teleport.cross-server.refunded"),

    TPAUTO_ON("teleport.tpauto-on"),
    TPAUTO_OFF("teleport.tpauto-off"),

    BACK_RETURNED("teleport.back.returned"),
    BACK_NONE("teleport.back.none"),
    BACK_DEATH_DENIED("teleport.back.death-denied"),
    BACK_DEATH_DELAY("teleport.back.death-delay"),
    DEATHBACK_NONE("teleport.deathback.none"),

    RTP_SEARCHING("teleport.rtp.searching"),
    RTP_DISALLOWED("teleport.rtp.disallowed"),
    RTP_NO_LOCATION("teleport.rtp.no-location"),
    RTP_CANT_AFFORD("teleport.rtp.cant-afford"),
    RTP_CHARGE_FAILED("teleport.rtp.charge-failed"),
    RTP_REFUNDED("teleport.rtp.refunded"),
    RTP_REFUND_FAILED("teleport.rtp.refund-failed"),
    RTP_BIOME_UNKNOWN("teleport.rtp.biome-unknown"),
    RTP_BIOME_NOT_FOUND("teleport.rtp.biome-not-found"),
    RTP_UNKNOWN_TARGET("teleport.rtp.unknown-target"),

    RTP_GUI_TITLE("teleport.rtp.gui.title"),
    RTP_GUI_WORLD_NAME("teleport.rtp.gui.world-name"),
    RTP_GUI_WORLD_LORE("teleport.rtp.gui.world-lore"),
    RTP_GUI_BIOME_HINT("teleport.rtp.gui.biome-hint"),
    RTP_GUI_BIOME_HINT_LORE("teleport.rtp.gui.biome-hint-lore"),
    RTP_GUI_PREV("teleport.rtp.gui.prev"),
    RTP_GUI_NEXT("teleport.rtp.gui.next"),

    SETTPR_SET("teleport.settpr.set"),
    SETTPR_INVALID("teleport.settpr.invalid"),

    SPAWN_TELEPORTED("teleport.spawn.teleported"),
    SPAWN_SET("teleport.spawn.set"),
    SPAWN_UNRESOLVED("teleport.spawn.unresolved"),
    SPAWN_MAIN_SET("teleport.spawn.main-set"),
    SPAWN_MAIN_SET_SCOPED("teleport.spawn.main-set-scoped"),
    SPAWN_SCOPE_INVALID("teleport.spawn.scope-invalid"),
    SPAWN_REMOVED("teleport.spawn.removed"),
    SPAWN_REMOVE_NONE("teleport.spawn.remove-none"),
    SPAWN_MIRRORED("teleport.spawn.mirrored"),
    SPAWN_MIRROR_UNKNOWN_WORLD("teleport.spawn.mirror-unknown-world"),
    SPAWN_MIRROR_SELF("teleport.spawn.mirror-self"),

    ARRIVED_TITLE("teleport.arrived.title"),

    TP_DONE("teleport.tp.done"),
    TP_CROSS_SERVER_SENT("teleport.tp.cross-server.sent"),
    TP_CROSS_SERVER_REFUSED("teleport.tp.cross-server.refused"),
    TP_CROSS_SERVER_NO_ANSWER("teleport.tp.cross-server.no-answer"),
    TP_NO_TARGET_BLOCK("teleport.tp.no-target-block"),
    TP_TOGGLED_OFF("teleport.tp.toggled-off"),
    TPOFFLINE_ONLINE("teleport.tpoffline.online"),
    TPOFFLINE_ELSEWHERE("teleport.tpoffline.elsewhere"),
    TPOFFLINE_UNKNOWN("teleport.tpoffline.unknown"),
    TPOFFLINE_WORLD_MISSING("teleport.tpoffline.world-missing"),
    TPOFFLINE_MOVED("teleport.tpoffline.moved"),
    TPOFFLINE_FAILED("teleport.tpoffline.failed"),
    TPOFFLINE_AIRBORNE("teleport.tpoffline.airborne"),
    TPRANDOM_NONE("teleport.tprandom.none"),

    JAILED("teleport.jailed"),

    FROZEN("teleport.frozen"),

    COMBAT_TAGGED("teleport.combat-tagged"),

    COOLDOWN_ACTIVE("teleport.cooldown.active"),
    WARMUP_STARTED("teleport.warmup.started"),
    WARMUP_CANCELLED("teleport.warmup.cancelled"),
    WARMUP_ROTATED("teleport.warmup.rotated"),
    WARMUP_DAMAGED("teleport.warmup.damaged"),
    WARMUP_INTERACTED("teleport.warmup.interacted"),
    WARMUP_QUIT("teleport.warmup.quit"),
    WARMUP_ABORTED("teleport.warmup.aborted"),
    WARMUP_REPLACED("teleport.warmup.replaced"),

    GUI_SETTINGS_TITLE("teleport.gui.settings.title"),
    GUI_SETTINGS_ACCEPT("teleport.gui.settings.accept"),
    GUI_SETTINGS_ACCEPT_LORE("teleport.gui.settings.accept-lore"),
    GUI_SETTINGS_AUTO_ACCEPT("teleport.gui.settings.auto-accept"),
    GUI_SETTINGS_AUTO_ACCEPT_LORE("teleport.gui.settings.auto-accept-lore"),
    GUI_SETTINGS_VALUE_ON("teleport.gui.settings.value-on"),
    GUI_SETTINGS_VALUE_OFF("teleport.gui.settings.value-off");

    private final String key;

    TeleportMessageKey(String key) {
        this.key = key;
    }

    @Override
    public String key() {
        return key;
    }
}
