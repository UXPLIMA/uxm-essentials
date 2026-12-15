package com.uxplima.uxmessentials.custommenus.domain;

import com.uxplima.uxmessentials.shared.domain.message.MessageKey;

public enum CustomMenusMessageKey implements MessageKey {
    MENU_NOT_FOUND("menu.not-found"),

    MENU_LIST_HEADER("menu.list.header"),

    MENU_LIST_ENTRY("menu.list.entry"),

    MENU_LIST_EMPTY("menu.list.empty"),

    MENU_NO_LAST("menu.no-last"),

    MENU_RELOADED("menu.reloaded"),

    MENU_RELOADED_ONE("menu.reloaded-one"),

    MENU_EXECUTED("menu.executed"),

    MENU_DUMP_HEADER("menu.dump-header"),

    MENU_DUMP_ITEM("menu.dump-item"),

    MENU_META("menu.meta"),

    MENU_CONSOLE_DENIED("menu.console-denied"),

    MENU_OPENED_FOR("menu.opened-for"),

    MENU_CONVERTED("menu.converted"),

    MENU_CONVERT_FAILED("menu.convert-failed"),

    MENU_SAVED("menu.saved"),

    MENU_SAVE_INVALID("menu.save-invalid"),

    MENU_SAVE_FAILED("menu.save-failed"),

    MENU_EDITOR_TITLE("menu.editor.title"),

    MENU_EDITOR_EMPTY_TITLE("menu.editor.empty-title"),
    MENU_EDITOR_EMPTY_NAME("menu.editor.empty-name"),
    MENU_EDITOR_EMPTY_LORE("menu.editor.empty-lore"),

    MENU_EDITOR_CREATE("menu.editor.create"),
    MENU_EDITOR_CREATE_LORE("menu.editor.create-lore"),

    MENU_EDITOR_CREATE_PROMPT("menu.editor.create-prompt"),

    MENU_EDITOR_ENTRY_NAME("menu.editor.entry.name"),

    MENU_EDITOR_ENTRY_LORE("menu.editor.entry.lore"),

    MENU_EDITOR_OVERVIEW_TITLE("menu.editor.overview.title"),

    MENU_EDITOR_OVERVIEW_BACK("menu.editor.overview.back"),

    MENU_EDITOR_SAVE("menu.editor.save"),
    MENU_EDITOR_SAVE_LORE("menu.editor.save-lore"),

    MENU_EDITOR_DUPLICATE("menu.editor.duplicate"),
    MENU_EDITOR_DUPLICATE_LORE("menu.editor.duplicate-lore"),

    MENU_EDITOR_DUPLICATE_PROMPT("menu.editor.duplicate-prompt"),

    MENU_EDITOR_RENAME("menu.editor.rename"),
    MENU_EDITOR_RENAME_LORE("menu.editor.rename-lore"),

    MENU_EDITOR_RENAME_PROMPT("menu.editor.rename-prompt"),

    MENU_EDITOR_GRID("menu.editor.grid"),
    MENU_EDITOR_GRID_LORE("menu.editor.grid-lore"),

    MENU_GRID_TITLE("menu.editor.grid.title"),

    MENU_GRID_EMPTY("menu.editor.grid.empty"),

    MENU_GRID_EMPTY_LORE("menu.editor.grid.empty-lore"),
    MENU_GRID_FILLED_LORE("menu.editor.grid.filled-lore"),

    MENU_GRID_BACK("menu.editor.grid.back"),

    MENU_GRID_SAVE("menu.editor.grid.save"),

    MENU_GRID_ADDED("menu.editor.grid.added"),

    MENU_GRID_SELECTED("menu.editor.grid.selected"),

    MENU_GRID_MOVED("menu.editor.grid.moved"),

    MENU_GRID_CLEARED("menu.editor.grid.cleared"),

    MENU_GRID_CLEAR_CONFIRM("menu.editor.grid.clear-confirm"),

    MENU_ITEM_EDITOR_TITLE("menu.item-editor.title"),

    MENU_ITEM_EDITOR_BACK("menu.item-editor.back"),

    MENU_ITEM_EDITOR_MATERIAL("menu.item-editor.material"),
    MENU_ITEM_EDITOR_MATERIAL_LORE("menu.item-editor.material-lore"),

    MENU_ITEM_EDITOR_MATERIAL_PROMPT("menu.item-editor.material-prompt"),

    MENU_ITEM_EDITOR_CAPTURE("menu.item-editor.capture"),
    MENU_ITEM_EDITOR_CAPTURE_LORE("menu.item-editor.capture-lore"),

    MENU_ITEM_EDITOR_CAPTURED("menu.item-editor.captured"),

    MENU_ITEM_EDITOR_CAPTURE_EMPTY("menu.item-editor.capture-empty"),

    MENU_ITEM_EDITOR_REMOVE("menu.item-editor.remove"),
    MENU_ITEM_EDITOR_REMOVE_LORE("menu.item-editor.remove-lore"),

    MENU_ITEM_EDITOR_NAME("menu.item-editor.name"),
    MENU_ITEM_EDITOR_NAME_LORE("menu.item-editor.name-lore"),

    MENU_ITEM_EDITOR_NAME_PROMPT("menu.item-editor.name-prompt"),

    MENU_ITEM_EDITOR_LORE("menu.item-editor.lore"),
    MENU_ITEM_EDITOR_LORE_LORE("menu.item-editor.lore-lore"),

    MENU_ITEM_EDITOR_LORE_TITLE("menu.item-editor.lore.title"),

    MENU_ITEM_EDITOR_LORE_ENTRY_NAME("menu.item-editor.lore.entry-name"),

    MENU_ITEM_EDITOR_LORE_ENTRY_HINTS("menu.item-editor.lore.entry-hints"),

    MENU_ITEM_EDITOR_LORE_ADD("menu.item-editor.lore.add"),

    MENU_ITEM_EDITOR_LORE_ADD_PROMPT("menu.item-editor.lore.add-prompt"),

    MENU_ITEM_EDITOR_LORE_EDIT_PROMPT("menu.item-editor.lore.edit-prompt"),

    MENU_ITEM_EDITOR_LORE_REMOVE_CONFIRM("menu.item-editor.lore.remove-confirm"),

    MENU_ITEM_EDITOR_LORE_BACK("menu.item-editor.lore.back"),

    MENU_ITEM_EDITOR_SLOTS("menu.item-editor.slots"),
    MENU_ITEM_EDITOR_SLOTS_LORE("menu.item-editor.slots-lore"),

    MENU_ITEM_EDITOR_SLOTS_PROMPT("menu.item-editor.slots-prompt"),

    MENU_ITEM_EDITOR_AMOUNT("menu.item-editor.amount"),
    MENU_ITEM_EDITOR_AMOUNT_LORE("menu.item-editor.amount-lore"),

    MENU_ITEM_EDITOR_PRIORITY("menu.item-editor.priority"),
    MENU_ITEM_EDITOR_PRIORITY_LORE("menu.item-editor.priority-lore"),

    MENU_ITEM_EDITOR_MODEL_DATA("menu.item-editor.model-data"),
    MENU_ITEM_EDITOR_MODEL_DATA_LORE("menu.item-editor.model-data-lore"),

    MENU_ITEM_EDITOR_GLOW("menu.item-editor.glow"),
    MENU_ITEM_EDITOR_GLOW_LORE("menu.item-editor.glow-lore"),

    MENU_ITEM_EDITOR_LORE_MODE("menu.item-editor.lore-mode"),
    MENU_ITEM_EDITOR_LORE_MODE_LORE("menu.item-editor.lore-mode-lore"),

    MENU_ITEM_EDITOR_SELECT_LORE_MODE("menu.item-editor.select-lore-mode"),

    MENU_ITEM_EDITOR_TYPE("menu.item-editor.type"),
    MENU_ITEM_EDITOR_TYPE_LORE("menu.item-editor.type-lore"),
    MENU_ITEM_EDITOR_TO_PAGE("menu.item-editor.to-page"),
    MENU_ITEM_EDITOR_TO_PAGE_LORE("menu.item-editor.to-page-lore"),

    MENU_ITEM_EDITOR_SELECT_TYPE("menu.item-editor.select-type"),

    MENU_ITEM_EDITOR_VALUE_ON("menu.item-editor.value-on"),

    MENU_ITEM_EDITOR_VALUE_OFF("menu.item-editor.value-off"),

    MENU_ITEM_EDITOR_FLAG_HIDE_ENCHANTS("menu.item-editor.flag.hide-enchants"),
    MENU_ITEM_EDITOR_FLAG_HIDE_ENCHANTS_LORE("menu.item-editor.flag.hide-enchants-lore"),

    MENU_ITEM_EDITOR_FLAG_HIDE_ATTRIBUTES("menu.item-editor.flag.hide-attributes"),
    MENU_ITEM_EDITOR_FLAG_HIDE_ATTRIBUTES_LORE("menu.item-editor.flag.hide-attributes-lore"),

    MENU_ITEM_EDITOR_FLAG_HIDE_UNBREAKABLE("menu.item-editor.flag.hide-unbreakable"),
    MENU_ITEM_EDITOR_FLAG_HIDE_UNBREAKABLE_LORE("menu.item-editor.flag.hide-unbreakable-lore"),

    MENU_ITEM_EDITOR_HIDE_VANILLA_TOOLTIP("menu.item-editor.hide-vanilla-tooltip"),
    MENU_ITEM_EDITOR_HIDE_VANILLA_TOOLTIP_LORE("menu.item-editor.hide-vanilla-tooltip-lore"),

    MENU_ITEM_EDITOR_FLAG_HIDE_DYE("menu.item-editor.flag.hide-dye"),
    MENU_ITEM_EDITOR_FLAG_HIDE_DYE_LORE("menu.item-editor.flag.hide-dye-lore"),

    MENU_ITEM_EDITOR_FLAG_HIDE_ARMOR_TRIM("menu.item-editor.flag.hide-armor-trim"),
    MENU_ITEM_EDITOR_FLAG_HIDE_ARMOR_TRIM_LORE("menu.item-editor.flag.hide-armor-trim-lore"),

    MENU_ITEM_EDITOR_FLAG_HIDE_DESTROYS("menu.item-editor.flag.hide-destroys"),
    MENU_ITEM_EDITOR_FLAG_HIDE_DESTROYS_LORE("menu.item-editor.flag.hide-destroys-lore"),

    MENU_ITEM_EDITOR_FLAG_HIDE_PLACED_ON("menu.item-editor.flag.hide-placed-on"),
    MENU_ITEM_EDITOR_FLAG_HIDE_PLACED_ON_LORE("menu.item-editor.flag.hide-placed-on-lore"),

    MENU_ACTION_EDITOR_CLICK_ACTIONS("menu.action-editor.click-actions"),
    MENU_ACTION_EDITOR_CLICK_ACTIONS_LORE("menu.action-editor.click-actions-lore"),

    MENU_ACTION_EDITOR_REQUIREMENTS("menu.action-editor.requirements"),
    MENU_ACTION_EDITOR_REQUIREMENTS_LORE("menu.action-editor.requirements-lore"),

    MENU_ACTION_EDITOR_GESTURE_TITLE("menu.action-editor.gesture-title"),

    MENU_ACTION_EDITOR_GESTURE("menu.action-editor.gesture"),

    MENU_ACTION_EDITOR_BACK("menu.action-editor.back"),

    MENU_ACTION_EDITOR_ACTIONS_TITLE("menu.action-editor.actions-title"),

    MENU_ACTION_EDITOR_REF_NAME("menu.action-editor.ref-name"),

    MENU_ACTION_EDITOR_REF_HINTS("menu.action-editor.ref-hints"),

    MENU_ACTION_EDITOR_ADD("menu.action-editor.add"),

    MENU_ACTION_EDITOR_REMOVE_CONFIRM("menu.action-editor.remove-confirm"),

    MENU_ACTION_EDITOR_PICK_TITLE("menu.action-editor.pick-title"),

    MENU_ACTION_EDITOR_ID_NAME("menu.action-editor.id-name"),

    MENU_ACTION_EDITOR_ARG_PROMPT("menu.action-editor.arg-prompt"),

    MENU_ACTION_EDITOR_REQ_TITLE("menu.action-editor.req-title"),

    MENU_ACTION_EDITOR_REQ_BACK("menu.action-editor.req-back"),

    MENU_ACTION_EDITOR_CONDITIONS("menu.action-editor.conditions"),
    MENU_ACTION_EDITOR_CONDITIONS_LORE("menu.action-editor.conditions-lore"),

    MENU_ACTION_EDITOR_CONDITIONS_TITLE("menu.action-editor.conditions-title"),

    MENU_ACTION_EDITOR_MINIMUM("menu.action-editor.minimum"),
    MENU_ACTION_EDITOR_MINIMUM_LORE("menu.action-editor.minimum-lore"),

    MENU_ACTION_EDITOR_DENY("menu.action-editor.deny"),
    MENU_ACTION_EDITOR_DENY_LORE("menu.action-editor.deny-lore"),

    MENU_ACTION_EDITOR_DENY_TITLE("menu.action-editor.deny-title"),

    MENU_EDITOR_DELETE("menu.editor.delete"),

    MENU_EDITOR_DELETE_CONFIRM("menu.editor.delete-confirm"),
    MENU_EDITOR_DELETE_LORE("menu.editor.delete-lore"),

    MENU_EDITOR_CREATED("menu.editor.created"),

    MENU_EDITOR_DUPLICATED("menu.editor.duplicated"),

    MENU_EDITOR_RENAMED("menu.editor.renamed"),

    MENU_EDITOR_DELETED("menu.editor.deleted"),

    MENU_EDITOR_NAME_INVALID("menu.editor.name-invalid"),

    MENU_EDITOR_NAME_RESERVED("menu.editor.reserved"),

    MENU_EDITOR_NAME_TAKEN("menu.editor.name-taken"),

    MENU_EDITOR_PROPERTIES("menu.editor.properties"),
    MENU_EDITOR_PROPERTIES_LORE("menu.editor.properties-lore"),

    MENU_PROPERTIES_TITLE("menu.properties.title"),

    MENU_PROPERTIES_BACK("menu.properties.back"),

    MENU_PROPERTIES_VALUE_ON("menu.properties.value-on"),

    MENU_PROPERTIES_VALUE_OFF("menu.properties.value-off"),

    MENU_PROPERTIES_TITLE_FIELD("menu.properties.title-field"),
    MENU_PROPERTIES_TITLE_FIELD_LORE("menu.properties.title-field-lore"),

    MENU_PROPERTIES_TITLE_PROMPT("menu.properties.title-prompt"),

    MENU_PROPERTIES_ROWS("menu.properties.rows"),
    MENU_PROPERTIES_ROWS_LORE("menu.properties.rows-lore"),

    MENU_PROPERTIES_INVENTORY_TYPE("menu.properties.inventory-type"),
    MENU_PROPERTIES_INVENTORY_TYPE_LORE("menu.properties.inventory-type-lore"),

    MENU_PROPERTIES_SELECT_INVENTORY_TYPE("menu.properties.select-inventory-type"),

    MENU_PROPERTIES_CLICK_COOLDOWN("menu.properties.click-cooldown"),
    MENU_PROPERTIES_CLICK_COOLDOWN_LORE("menu.properties.click-cooldown-lore"),

    MENU_PROPERTIES_CHEST_ONLY("menu.properties.chest-only"),
    MENU_PROPERTIES_CHEST_ONLY_LORE("menu.properties.chest-only-lore"),

    MENU_PROPERTIES_BOTTOM_INVENTORY("menu.properties.bottom-inventory"),
    MENU_PROPERTIES_BOTTOM_INVENTORY_LORE("menu.properties.bottom-inventory-lore"),

    MENU_PROPERTIES_BOTTOM_LOCKED("menu.properties.bottom-locked"),

    MENU_PROPERTIES_BOTTOM_LOCKED_CLICK("menu.properties.bottom-locked-click"),

    MENU_PROPERTIES_BOTTOM_PINNED("menu.properties.bottom-pinned"),

    MENU_PROPERTIES_OPEN_REQUIREMENT("menu.properties.open-requirement"),
    MENU_PROPERTIES_OPEN_REQUIREMENT_LORE("menu.properties.open-requirement-lore"),

    MENU_PROPERTIES_OPEN_REQUIREMENT_TITLE("menu.properties.open-requirement-title"),

    MENU_PROPERTIES_OPEN_ACTIONS("menu.properties.open-actions"),
    MENU_PROPERTIES_OPEN_ACTIONS_LORE("menu.properties.open-actions-lore"),

    MENU_PROPERTIES_OPEN_ACTIONS_TITLE("menu.properties.open-actions-title"),

    MENU_PROPERTIES_CLOSE_ACTIONS("menu.properties.close-actions"),
    MENU_PROPERTIES_CLOSE_ACTIONS_LORE("menu.properties.close-actions-lore"),

    MENU_PROPERTIES_CLOSE_ACTIONS_TITLE("menu.properties.close-actions-title"),

    MENU_PROPERTIES_REFRESH("menu.properties.refresh"),
    MENU_PROPERTIES_REFRESH_LORE("menu.properties.refresh-lore"),

    MENU_PROPERTIES_REFRESH_INTERVAL("menu.properties.refresh-interval"),
    MENU_PROPERTIES_REFRESH_INTERVAL_LORE("menu.properties.refresh-interval-lore"),

    MENU_PROPERTIES_OPEN_COMMAND("menu.properties.open-command"),
    MENU_PROPERTIES_OPEN_COMMAND_LORE("menu.properties.open-command-lore"),

    MENU_PROPERTIES_GRID("menu.properties.grid"),
    MENU_PROPERTIES_GRID_LORE("menu.properties.grid-lore"),

    MENU_PROPERTIES_SAVE("menu.properties.save"),
    MENU_PROPERTIES_SAVE_LORE("menu.properties.save-lore"),

    MENU_PROPERTIES_DELETE("menu.properties.delete"),

    MENU_PROPERTIES_DELETE_CONFIRM("menu.properties.delete-confirm"),
    MENU_PROPERTIES_DELETE_LORE("menu.properties.delete-lore"),

    MENU_COMMAND_TITLE("menu.command.title"),

    MENU_COMMAND_BACK("menu.command.back"),

    MENU_COMMAND_ENABLED("menu.command.enabled"),
    MENU_COMMAND_ENABLED_LORE("menu.command.enabled-lore"),

    MENU_COMMAND_NAME("menu.command.name"),
    MENU_COMMAND_NAME_LORE("menu.command.name-lore"),

    MENU_COMMAND_NAME_PROMPT("menu.command.name-prompt"),

    MENU_COMMAND_ALIASES("menu.command.aliases"),
    MENU_COMMAND_ALIASES_LORE("menu.command.aliases-lore"),

    MENU_COMMAND_ALIASES_TITLE("menu.command.aliases.title"),

    MENU_COMMAND_ALIASES_ENTRY_NAME("menu.command.aliases.entry-name"),

    MENU_COMMAND_ALIASES_ENTRY_HINTS("menu.command.aliases.entry-hints"),

    MENU_COMMAND_ALIASES_ADD("menu.command.aliases.add"),

    MENU_COMMAND_ALIASES_ADD_PROMPT("menu.command.aliases.add-prompt"),

    MENU_COMMAND_ALIASES_EDIT_PROMPT("menu.command.aliases.edit-prompt"),

    MENU_COMMAND_ALIASES_REMOVE_CONFIRM("menu.command.aliases.remove-confirm"),

    MENU_COMMAND_ALIASES_BACK("menu.command.aliases.back"),

    MENU_COMMAND_PERMISSION("menu.command.permission"),
    MENU_COMMAND_PERMISSION_LORE("menu.command.permission-lore"),

    MENU_COMMAND_PERMISSION_PROMPT("menu.command.permission-prompt"),

    MENU_COMMAND_DENY_MESSAGE("menu.command.deny-message"),
    MENU_COMMAND_DENY_MESSAGE_LORE("menu.command.deny-message-lore"),

    MENU_COMMAND_DENY_MESSAGE_PROMPT("menu.command.deny-message-prompt"),

    MENU_COMMAND_CONSOLE("menu.command.console"),
    MENU_COMMAND_CONSOLE_LORE("menu.command.console-lore"),

    MENU_COMMAND_USAGE("menu.command.usage"),
    MENU_COMMAND_USAGE_LORE("menu.command.usage-lore"),

    MENU_COMMAND_USAGE_PROMPT("menu.command.usage-prompt"),

    MENU_GRID_PREVIEW("menu.editor.grid.preview"),

    MENU_EDITOR_LOCKED("menu.editor.locked"),

    MENU_CAPTURE_CAPTURED("menu.capture.captured"),

    MENU_CAPTURE_EMPTY_HAND("menu.capture.empty-hand"),

    MENU_CAPTURE_NO_SESSION("menu.capture.no-session"),

    MENU_CAPTURE_BAD_SLOT("menu.capture.bad-slot");

    private final String key;

    CustomMenusMessageKey(String key) {
        this.key = key;
    }

    @Override
    public String key() {
        return key;
    }
}
