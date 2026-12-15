package com.uxplima.uxmessentials.invrollback.domain;

import com.uxplima.uxmessentials.shared.domain.message.MessageKey;

public enum InvrollbackMessageKey implements MessageKey {
    INVROLLBACK_NO_SNAPSHOTS("invrollback.no-snapshots"),
    INVROLLBACK_PLAYER_NOT_FOUND("invrollback.player-not-found"),
    INVROLLBACK_SNAPSHOT_NOT_FOUND("invrollback.snapshot-not-found"),

    INVROLLBACK_RESTORED("invrollback.restored"),
    INVROLLBACK_RESTORE_KEPT("invrollback.restore-kept"),

    INVROLLBACK_EXPORTED("invrollback.exported"),
    INVROLLBACK_NOTHING_TO_EXPORT("invrollback.nothing-to-export"),

    INVROLLBACK_TELEPORTED("invrollback.teleported"),
    INVROLLBACK_NO_LOCATION("invrollback.no-location"),
    INVROLLBACK_WORLD_UNAVAILABLE("invrollback.world-unavailable"),

    INVROLLBACK_GUI_TITLE("invrollback.gui.title"),
    INVROLLBACK_GUI_SNAPSHOT("invrollback.gui.snapshot"),
    INVROLLBACK_GUI_INFO("invrollback.gui.info"),
    INVROLLBACK_GUI_INFO_NAME("invrollback.gui.info-name"),
    INVROLLBACK_GUI_LOCATION("invrollback.gui.location"),
    INVROLLBACK_GUI_VIEW("invrollback.gui.view"),
    INVROLLBACK_GUI_RESTORE("invrollback.gui.restore"),

    INVROLLBACK_GUI_PREVIEW_TITLE("invrollback.gui.preview-title"),
    INVROLLBACK_GUI_RESTORE_NAME("invrollback.gui.restore-name"),
    INVROLLBACK_GUI_TELEPORT_NAME("invrollback.gui.teleport-name"),
    INVROLLBACK_GUI_TELEPORT("invrollback.gui.teleport"),
    INVROLLBACK_GUI_EXPORT_NAME("invrollback.gui.export-name"),
    INVROLLBACK_GUI_EXPORT("invrollback.gui.export"),
    INVROLLBACK_GUI_SHULKER_NAME("invrollback.gui.shulker-name"),
    INVROLLBACK_GUI_SHULKER_LORE("invrollback.gui.shulker-lore"),
    INVROLLBACK_GUI_PREV("invrollback.gui.prev"),
    INVROLLBACK_GUI_NEXT("invrollback.gui.next"),

    INVROLLBACK_GUI_HUB_TILE("invrollback.gui.hub-tile"),
    INVROLLBACK_GUI_PICK_TITLE("invrollback.gui.pick-title");

    private final String key;

    InvrollbackMessageKey(String key) {
        this.key = key;
    }

    @Override
    public String key() {
        return key;
    }
}
