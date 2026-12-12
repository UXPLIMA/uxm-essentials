package com.uxplima.uxmessentials.shared.domain.message;

/**
 * The cross-cutting management-GUI message keys, the {@code gui.*} block the central hub and any
 * shared GUI scaffolding owns, distinct from a feature context's own menu keys.
 *
 * <p>The {@code /uxmess gui} hub lists every module's registered management-GUI entry as a clickable
 * icon. Its title, the per-entry name and lore, the navigation labels, and the empty-state line all
 * resolve here rather than being inlined, so the hub honours the locale pipeline and the UI-style canon
 * exactly as every feature menu does. The hub is shared infrastructure owned by no single context, so
 * its keys sit in the shared kernel under the {@code gui} prefix.
 *
 * <p>Like every {@link MessageKey} enum the constant name follows the catalog key by convention
 * ({@code HUB_TITLE} for {@code gui.hub.title}); the locale-parity guard asserts each has an {@code en}
 * entry and the catalog aggregate enumerates this enum.
 */
public enum GuiMessageKey implements MessageKey {

    // the /uxmess gui management hub
    HUB_TITLE("gui.hub.title"),
    LIST_EMPTY_NAME("gui.list.empty-name"),
    LIST_EMPTY_LORE("gui.list.empty-lore"),
    HUB_ENTRY_LORE("gui.hub.entry.lore"),
    // One lore per hub entry, named by the entry's id, so each says what its panel holds.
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

    // the shared text-input seam, the cancel acknowledgement and the chat-mode cancel hint
    INPUT_CANCELLED("gui.input.cancelled"),
    INPUT_CANCEL_HINT("gui.input.cancel-hint"),

    // the native text dialog: the words on its two buttons. uxmLib wrote these itself until 0.46.0 and it
    // stopped, because a library that words a button decides how a plugin sounds. They resolve per viewer,
    // like every other line here, so the dialog speaks the language the player is being served.
    INPUT_SUBMIT("gui.input.submit"),
    INPUT_CANCEL("gui.input.cancel"),

    // the shared confirm window. The two button labels a Bedrock ModalForm needs (the chest paints wordless wool)
    CONFIRM_YES("gui.confirm.yes"),
    CONFIRM_NO("gui.confirm.no"),

    // the shared paged form. The Previous/Next nav buttons a Bedrock SimpleForm adds when a list spans pages
    PAGE_PREVIOUS("gui.page.previous"),
    PAGE_NEXT("gui.page.next"),

    // the shared gesture form. The question a Bedrock form asks when one tile does more than one thing, and the
    // answers: a form has one tap where a chest has six gestures, so the viewer is asked rather than guessed at
    GESTURE_TITLE("gui.gesture.title"),
    GESTURE_LEFT("gui.gesture.left"),
    GESTURE_RIGHT("gui.gesture.right"),
    GESTURE_SHIFT_LEFT("gui.gesture.shift-left"),
    GESTURE_SHIFT_RIGHT("gui.gesture.shift-right"),
    GESTURE_MIDDLE("gui.gesture.middle"),
    GESTURE_DROP("gui.gesture.drop"),
    GESTURE_CONTROL_DROP("gui.gesture.control-drop"),
    GESTURE_DOUBLE_CLICK("gui.gesture.double-click"),

    // the shared colour-picker widget: its chrome buttons
    COLOUR_PICKER_TITLE("gui.colour-picker.title"),
    COLOUR_PICKER_CUSTOM("gui.colour-picker.custom"),
    COLOUR_PICKER_CUSTOM_PROMPT("gui.colour-picker.custom-prompt"),
    COLOUR_PICKER_CLEAR("gui.colour-picker.clear"),
    COLOUR_PICKER_BACK("gui.colour-picker.back"),

    // the shared player-picker widget. Online head entries plus the offline-name anvil button and nav
    PLAYER_PICKER_HEAD_NAME("gui.player-picker.head-name"),
    PLAYER_PICKER_HEAD_LORE("gui.player-picker.head-lore"),
    PLAYER_PICKER_CUSTOM("gui.player-picker.custom"),
    PLAYER_PICKER_CUSTOM_LORE("gui.player-picker.custom-lore"),
    PLAYER_PICKER_CUSTOM_PROMPT("gui.player-picker.custom-prompt"),
    PLAYER_PICKER_PREV("gui.player-picker.prev"),
    PLAYER_PICKER_NEXT("gui.player-picker.next"),

    // the shared duration-picker widget. Preset duration buttons plus the custom-span anvil button and back
    DURATION_PICKER_PRESET_NAME("gui.duration-picker.preset-name"),
    DURATION_PICKER_PRESET_LORE("gui.duration-picker.preset-lore"),
    DURATION_PICKER_CUSTOM("gui.duration-picker.custom"),
    DURATION_PICKER_CUSTOM_LORE("gui.duration-picker.custom-lore"),
    DURATION_PICKER_CUSTOM_PROMPT("gui.duration-picker.custom-prompt"),
    DURATION_PICKER_BACK("gui.duration-picker.back"),

    // the shared colour-picker widget. The 16 standard named-colour swatches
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

    /**
     * The lore of the hub entry {@code hubId}: its own line, which says what that panel holds, or the shared hub line
     * for an entry that has none (one a later module or an add-on registered).
     */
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
