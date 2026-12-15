package com.uxplima.uxmessentials.presence.domain;

import com.uxplima.uxmessentials.shared.domain.message.MessageKey;

public enum PresenceMessageKey implements MessageKey {
    AFK_NOW("afk.now"),
    AFK_NOW_REASON("afk.now-reason"),
    AFK_RETURNED("afk.returned"),
    AFK_BROADCAST_AWAY("afk.broadcast-away"),
    AFK_BROADCAST_AWAY_REASON("afk.broadcast-away-reason"),
    AFK_BROADCAST_BACK("afk.broadcast-back"),

    AFK_PICKUP_BLOCKED("afk.pickup-blocked"),

    LIST_PLAYERS("list.players"),

    LIST_GUI_TITLE("list.gui.title"),
    LIST_GUI_PREV("list.gui.prev"),
    LIST_GUI_NEXT("list.gui.next"),
    LIST_GUI_ENTRY_NAME("list.gui.entry-name"),
    LIST_GUI_ENTRY_LORE("list.gui.entry-lore"),
    LIST_GUI_STATUS_ONLINE("list.gui.status-online"),
    LIST_GUI_EMPTY_TITLE("list.gui.empty-title"),

    REALNAME_RESULT("presence.realname-result"),
    REALNAME_NOT_FOUND("presence.realname-not-found"),

    NICK_SET("presence.nick-set"),
    NICK_CLEARED("presence.nick-cleared"),
    NICK_SET_OTHER("presence.nick-set-other"),
    NICK_INVALID("presence.nick-invalid"),
    NICK_TARGET_UNKNOWN("presence.nick-target-unknown"),
    NICK_TAKEN("presence.nick-taken"),
    NICK_CONFLICT("presence.nick-conflict"),

    WHOIS_RESULT("presence.whois-result"),
    WHOIS_RESULT_ELSEWHERE("presence.whois-result-elsewhere"),
    WHOIS_NOT_FOUND("presence.whois-not-found"),

    GC_RESULT("presence.gc-result"),

    STAFF_LIST("presence.staff-list"),
    STAFF_EMPTY("presence.staff-empty"),

    GUI_SETTINGS_TITLE("presence.gui.settings.title"),
    GUI_SETTINGS_AFK("presence.gui.settings.afk"),
    GUI_SETTINGS_AFK_LORE("presence.gui.settings.afk-lore"),
    GUI_SETTINGS_VANISH("presence.gui.settings.vanish"),
    GUI_SETTINGS_VANISH_LORE("presence.gui.settings.vanish-lore"),
    GUI_SETTINGS_VALUE_ON("presence.gui.settings.value-on"),
    GUI_SETTINGS_VALUE_OFF("presence.gui.settings.value-off");

    private final String key;

    PresenceMessageKey(String key) {
        this.key = key;
    }

    @Override
    public String key() {
        return key;
    }
}
