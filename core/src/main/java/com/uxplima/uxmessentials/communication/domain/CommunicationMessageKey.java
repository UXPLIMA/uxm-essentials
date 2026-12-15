package com.uxplima.uxmessentials.communication.domain;

import com.uxplima.uxmessentials.shared.domain.message.MessageKey;

public enum CommunicationMessageKey implements MessageKey {
    BROADCAST_TOGGLE_ON("communication.broadcast-toggle.on"),
    BROADCAST_TOGGLE_OFF("communication.broadcast-toggle.off"),
    BROADCAST_LINE("communication.broadcast.line"),

    INFO_PAGE_MISSING("communication.info-page-missing"),

    INFO_PAGE_HEADER("communication.info-page.header"),
    INFO_PAGE_FOOTER("communication.info-page.footer"),

    ME("communication.me"),

    CLEARCHAT_CLEARED("communication.clearchat.cleared"),
    CLEARCHAT_BY("communication.clearchat.by"),

    CHAT_LOCK_ON("communication.chat-lock.on"),
    CHAT_LOCK_OFF("communication.chat-lock.off"),
    CHAT_LOCKED("communication.chat-lock.locked"),

    ANNOUNCER_RELOADED("communication.announcer-reloaded"),

    ANNOUNCE_LIST_HEADER("communication.announce.list-header"),
    ANNOUNCE_LIST_ENTRY("communication.announce.list-entry"),
    ANNOUNCE_LIST_EMPTY("communication.announce.list-empty"),

    ANNOUNCE_PREVIEW_UNKNOWN("communication.announce.preview-unknown"),

    GUI_PANEL_TITLE("communication.gui.panel.title"),
    GUI_CLEARCHAT_LORE("communication.gui.clearchat-lore"),
    GUI_BROADCAST_LORE("communication.gui.broadcast-lore"),
    GUI_ANNOUNCER_LORE("communication.gui.announcer-lore"),
    GUI_CHAT_LOCK("communication.gui.chat-lock"),
    GUI_CHAT_LOCK_LORE("communication.gui.chat-lock-lore"),
    GUI_VALUE_LOCKED("communication.gui.value-locked"),
    GUI_VALUE_UNLOCKED("communication.gui.value-unlocked"),
    GUI_CLEARCHAT("communication.gui.clearchat"),
    GUI_CLEARCHAT_CONFIRM("communication.gui.clearchat-confirm"),
    GUI_BROADCAST("communication.gui.broadcast"),
    GUI_BROADCAST_PROMPT("communication.gui.broadcast-prompt"),
    GUI_ANNOUNCER("communication.gui.announcer"),
    GUI_ANNOUNCER_TITLE("communication.gui.announcer.title"),
    GUI_ANNOUNCER_ENTRY_NAME("communication.gui.announcer.entry-name"),
    GUI_ANNOUNCER_ENTRY_LORE("communication.gui.announcer.entry-lore"),
    GUI_ANNOUNCER_PREV("communication.gui.announcer.prev"),
    GUI_ANNOUNCER_NEXT("communication.gui.announcer.next"),
    GUI_ANNOUNCER_BACK("communication.gui.announcer.back"),

    ANNOUNCE_EDITOR_LIST_TITLE("communication.announce.editor.list-title"),
    ANNOUNCE_EDITOR_LIST_PREV("communication.announce.editor.list-prev"),
    ANNOUNCE_EDITOR_LIST_NEXT("communication.announce.editor.list-next"),
    ANNOUNCE_EDITOR_LIST_CREATE("communication.announce.editor.list-create"),
    ANNOUNCE_EDITOR_LIST_CREATE_LORE("communication.announce.editor.list-create-lore"),
    ANNOUNCE_EDITOR_LIST_CREATE_PROMPT("communication.announce.editor.list-create-prompt"),
    ANNOUNCE_EDITOR_LIST_EMPTY_NAME("communication.announce.editor.list-empty-name"),
    ANNOUNCE_EDITOR_LIST_EMPTY_LORE("communication.announce.editor.list-empty-lore"),
    ANNOUNCE_EDITOR_ENTRY_NAME("communication.announce.editor.entry-name"),
    ANNOUNCE_EDITOR_ENTRY_LORE("communication.announce.editor.entry-lore"),
    ANNOUNCE_EDITOR_CREATED("communication.announce.editor.created"),
    ANNOUNCE_EDITOR_CREATE_EXISTS("communication.announce.editor.create-exists"),

    ANNOUNCE_EDITOR_TITLE("communication.announce.editor.title"),
    ANNOUNCE_EDITOR_BACK("communication.announce.editor.back"),
    ANNOUNCE_EDITOR_DELETE("communication.announce.editor.delete"),
    ANNOUNCE_EDITOR_DELETE_CONFIRM("communication.announce.editor.delete-confirm"),
    ANNOUNCE_EDITOR_DELETE_LORE("communication.announce.editor.delete-lore"),
    ANNOUNCE_EDITOR_VALUE_ON("communication.announce.editor.value-on"),
    ANNOUNCE_EDITOR_VALUE_OFF("communication.announce.editor.value-off"),
    ANNOUNCE_EDITOR_VALUE_NONE("communication.announce.editor.value-none"),

    ANNOUNCE_EDITOR_PROP_MESSAGE("communication.announce.editor.prop-message"),
    ANNOUNCE_EDITOR_PROP_MESSAGE_LORE("communication.announce.editor.prop-message-lore"),
    ANNOUNCE_EDITOR_MESSAGE_TITLE("communication.announce.editor.message-title"),
    ANNOUNCE_EDITOR_MESSAGE_ENTRY_NAME("communication.announce.editor.message-entry-name"),
    ANNOUNCE_EDITOR_MESSAGE_ENTRY_HINTS("communication.announce.editor.message-entry-hints"),
    ANNOUNCE_EDITOR_MESSAGE_ADD("communication.announce.editor.message-add"),
    ANNOUNCE_EDITOR_MESSAGE_ADD_PROMPT("communication.announce.editor.message-add-prompt"),
    ANNOUNCE_EDITOR_MESSAGE_EDIT_PROMPT("communication.announce.editor.message-edit-prompt"),
    ANNOUNCE_EDITOR_MESSAGE_REMOVE_CONFIRM("communication.announce.editor.message-remove-confirm"),
    ANNOUNCE_EDITOR_MESSAGE_BACK("communication.announce.editor.message-back"),
    ANNOUNCE_EDITOR_PROP_ENABLED("communication.announce.editor.prop-enabled"),
    ANNOUNCE_EDITOR_PROP_ENABLED_LORE("communication.announce.editor.prop-enabled-lore"),
    ANNOUNCE_EDITOR_PROP_CHANNEL_CHAT("communication.announce.editor.prop-channel-chat"),
    ANNOUNCE_EDITOR_PROP_CHANNEL_CHAT_LORE("communication.announce.editor.prop-channel-chat-lore"),
    ANNOUNCE_EDITOR_PROP_CHANNEL_ACTION_BAR("communication.announce.editor.prop-channel-action-bar"),
    ANNOUNCE_EDITOR_PROP_CHANNEL_ACTION_BAR_LORE("communication.announce.editor.prop-channel-action-bar-lore"),
    ANNOUNCE_EDITOR_PROP_CHANNEL_TITLE("communication.announce.editor.prop-channel-title"),
    ANNOUNCE_EDITOR_PROP_CHANNEL_TITLE_LORE("communication.announce.editor.prop-channel-title-lore"),
    ANNOUNCE_EDITOR_PROP_CHANNEL_SUBTITLE("communication.announce.editor.prop-channel-subtitle"),
    ANNOUNCE_EDITOR_PROP_CHANNEL_SUBTITLE_LORE("communication.announce.editor.prop-channel-subtitle-lore"),
    ANNOUNCE_EDITOR_PROP_CHANNEL_BOSS_BAR("communication.announce.editor.prop-channel-boss-bar"),
    ANNOUNCE_EDITOR_PROP_CHANNEL_BOSS_BAR_LORE("communication.announce.editor.prop-channel-boss-bar-lore"),
    ANNOUNCE_EDITOR_PROP_WORLD("communication.announce.editor.prop-world"),
    ANNOUNCE_EDITOR_PROP_WORLD_LORE("communication.announce.editor.prop-world-lore"),
    ANNOUNCE_EDITOR_PROP_WORLD_PROMPT("communication.announce.editor.prop-world-prompt"),
    ANNOUNCE_EDITOR_PROP_PERMISSION("communication.announce.editor.prop-permission"),
    ANNOUNCE_EDITOR_PROP_PERMISSION_LORE("communication.announce.editor.prop-permission-lore"),
    ANNOUNCE_EDITOR_PROP_PERMISSION_PROMPT("communication.announce.editor.prop-permission-prompt"),

    ANNOUNCE_SETTINGS_BUTTON("communication.announce.settings.button"),
    ANNOUNCE_SETTINGS_BUTTON_LORE("communication.announce.settings.button-lore"),
    ANNOUNCE_SETTINGS_TITLE("communication.announce.settings.title"),
    ANNOUNCE_SETTINGS_BACK("communication.announce.settings.back"),
    ANNOUNCE_SETTINGS_VALUE_DEFAULT("communication.announce.settings.value-default"),
    ANNOUNCE_SETTINGS_PROP_INTERVAL("communication.announce.settings.prop-interval"),
    ANNOUNCE_SETTINGS_PROP_INTERVAL_LORE("communication.announce.settings.prop-interval-lore"),
    ANNOUNCE_SETTINGS_PROP_INTERVAL_PROMPT("communication.announce.settings.prop-interval-prompt"),
    ANNOUNCE_SETTINGS_PROP_MIN_PLAYERS("communication.announce.settings.prop-min-players"),
    ANNOUNCE_SETTINGS_PROP_MIN_PLAYERS_LORE("communication.announce.settings.prop-min-players-lore"),
    ANNOUNCE_SETTINGS_PROP_MIN_PLAYERS_PROMPT("communication.announce.settings.prop-min-players-prompt");

    private final String key;

    CommunicationMessageKey(String key) {
        this.key = key;
    }

    @Override
    public String key() {
        return key;
    }
}
