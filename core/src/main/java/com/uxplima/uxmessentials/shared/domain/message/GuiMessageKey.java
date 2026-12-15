package com.uxplima.uxmessentials.shared.domain.message;

public enum GuiMessageKey implements MessageKey {
    HUB_TITLE("gui.hub.title"),
    LIST_EMPTY_NAME("gui.list.empty-name"),
    LIST_EMPTY_LORE("gui.list.empty-lore"),
    HUB_ENTRY_LORE("gui.hub.entry.lore"),
    HUB_ENTRY_INVROLLBACK_LORE("gui.hub.entry.invrollback-lore"),
    HUB_ENTRY_VILLAGERS_LORE("gui.hub.entry.villagers-lore"),
    HUB_ENTRY_TRADE_LORE("gui.hub.entry.trade-lore"),
    HUB_ENTRY_PLAYERSTATE_INVSEE_LORE("gui.hub.entry.playerstate-invsee-lore"),
    HUB_ENTRY_PLAYERSTATE_ENDERSEE_LORE("gui.hub.entry.playerstate-endersee-lore"),
    HUB_ENTRY_PLAYERSTATE_PLAYTIME_LORE("gui.hub.entry.playerstate-playtime-lore"),
    HUB_ENTRY_CUSTOMMENUS_LORE("gui.hub.entry.custommenus-lore"),
    HUB_ENTRY_NPC_LORE("gui.hub.entry.npc-lore"),
    HUB_ENTRY_PLAYERWARPS_LORE("gui.hub.entry.playerwarps-lore"),
    HUB_ENTRY_POSES_LORE("gui.hub.entry.poses-lore"),
    HUB_ENTRY_PRESENCE_LORE("gui.hub.entry.presence-lore"),
    HUB_ENTRY_RANKS_LORE("gui.hub.entry.ranks-lore"),
    HUB_ENTRY_STAFF_LORE("gui.hub.entry.staff-lore"),
    HUB_ENTRY_SURVIVAL_LORE("gui.hub.entry.survival-lore"),
    HUB_ENTRY_TELEPORT_LORE("gui.hub.entry.teleport-lore"),
    HUB_ENTRY_VOTE_LORE("gui.hub.entry.vote-lore"),
    HUB_ENTRY_GUARD_LORE("gui.hub.entry.guard-lore"),
    HUB_ENTRY_WORLDS_LORE("gui.hub.entry.worlds-lore"),
    HUB_ENTRY_HOMES_LORE("gui.hub.entry.homes-lore"),
    HUB_ENTRY_ECONOMY_LORE("gui.hub.entry.economy-lore"),
    HUB_ENTRY_WARPS_LORE("gui.hub.entry.warps-lore"),
    HUB_ENTRY_KITS_LORE("gui.hub.entry.kits-lore"),
    HUB_ENTRY_MESSAGING_SETTINGS_LORE("gui.hub.entry.messaging-settings-lore"),
    HUB_ENTRY_MESSAGING_MAILBOX_LORE("gui.hub.entry.messaging-mailbox-lore"),
    HUB_ENTRY_MODERATION_LORE("gui.hub.entry.moderation-lore"),
    HUB_ENTRY_ITEMWORLD_LORE("gui.hub.entry.itemworld-lore"),
    HUB_ENTRY_VAULTS_LORE("gui.hub.entry.vaults-lore"),
    HUB_ENTRY_COMMUNICATION_LORE("gui.hub.entry.communication-lore"),
    HUB_ENTRY_HOLOGRAMS_LORE("gui.hub.entry.holograms-lore"),
    HUB_ENTRY_SCOREBOARD_LORE("gui.hub.entry.scoreboard-lore"),
    HUB_EMPTY("gui.hub.empty"),
    HUB_PREV("gui.hub.prev"),
    HUB_NEXT("gui.hub.next"),
    HUB_BACK("gui.hub.back"),

    INPUT_CANCELLED("gui.input.cancelled"),
    INPUT_CANCEL_HINT("gui.input.cancel-hint"),

    INPUT_SUBMIT("gui.input.submit"),
    INPUT_CANCEL("gui.input.cancel"),

    CONFIRM_YES("gui.confirm.yes"),
    CONFIRM_NO("gui.confirm.no"),

    PAGE_PREVIOUS("gui.page.previous"),
    PAGE_NEXT("gui.page.next"),

    GESTURE_TITLE("gui.gesture.title"),
    GESTURE_LEFT("gui.gesture.left"),
    GESTURE_RIGHT("gui.gesture.right"),
    GESTURE_SHIFT_LEFT("gui.gesture.shift-left"),
    GESTURE_SHIFT_RIGHT("gui.gesture.shift-right"),
    GESTURE_MIDDLE("gui.gesture.middle"),
    GESTURE_DROP("gui.gesture.drop"),
    GESTURE_CONTROL_DROP("gui.gesture.control-drop"),
    GESTURE_DOUBLE_CLICK("gui.gesture.double-click"),

    COLOUR_PICKER_TITLE("gui.colour-picker.title"),
    COLOUR_PICKER_CUSTOM("gui.colour-picker.custom"),
    COLOUR_PICKER_CUSTOM_PROMPT("gui.colour-picker.custom-prompt"),
    COLOUR_PICKER_CLEAR("gui.colour-picker.clear"),
    COLOUR_PICKER_BACK("gui.colour-picker.back"),

    PLAYER_PICKER_HEAD_NAME("gui.player-picker.head-name"),
    PLAYER_PICKER_HEAD_LORE("gui.player-picker.head-lore"),
    PLAYER_PICKER_CUSTOM("gui.player-picker.custom"),
    PLAYER_PICKER_CUSTOM_LORE("gui.player-picker.custom-lore"),
    PLAYER_PICKER_CUSTOM_PROMPT("gui.player-picker.custom-prompt"),
    PLAYER_PICKER_PREV("gui.player-picker.prev"),
    PLAYER_PICKER_NEXT("gui.player-picker.next"),

    DURATION_PICKER_PRESET_NAME("gui.duration-picker.preset-name"),
    DURATION_PICKER_PRESET_LORE("gui.duration-picker.preset-lore"),
    DURATION_PICKER_CUSTOM("gui.duration-picker.custom"),
    DURATION_PICKER_CUSTOM_LORE("gui.duration-picker.custom-lore"),
    DURATION_PICKER_CUSTOM_PROMPT("gui.duration-picker.custom-prompt"),
    DURATION_PICKER_BACK("gui.duration-picker.back"),

    COLOUR_WHITE("gui.colour.white"),
    COLOUR_ORANGE("gui.colour.orange"),
    COLOUR_MAGENTA("gui.colour.magenta"),
    COLOUR_LIGHT_BLUE("gui.colour.light-blue"),
    COLOUR_YELLOW("gui.colour.yellow"),
    COLOUR_LIME("gui.colour.lime"),
    COLOUR_PINK("gui.colour.pink"),
    COLOUR_GRAY("gui.colour.gray"),
    COLOUR_LIGHT_GRAY("gui.colour.light-gray"),
    COLOUR_CYAN("gui.colour.cyan"),
    COLOUR_PURPLE("gui.colour.purple"),
    COLOUR_BLUE("gui.colour.blue"),
    COLOUR_BROWN("gui.colour.brown"),
    COLOUR_GREEN("gui.colour.green"),
    COLOUR_RED("gui.colour.red"),
    COLOUR_BLACK("gui.colour.black");

    private final String key;

    GuiMessageKey(String key) {
        this.key = key;
    }

    @Override
    public String key() {
        return key;
    }

    public static GuiMessageKey hubEntryLore(String hubId) {
        String wanted = "gui.hub.entry." + hubId + "-lore";
        for (GuiMessageKey candidate : values()) {
            if (candidate.key.equals(wanted)) {
                return candidate;
            }
        }
        return HUB_ENTRY_LORE;
    }
}
