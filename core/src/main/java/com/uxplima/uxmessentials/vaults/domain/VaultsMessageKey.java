package com.uxplima.uxmessentials.vaults.domain;

import com.uxplima.uxmessentials.shared.domain.message.MessageKey;

public enum VaultsMessageKey implements MessageKey {
    VAULT_TITLE("vaults.title"),
    VAULT_ADMIN_TITLE("vaults.admin.title"),

    VAULT_OPENED("vaults.opened"),
    VAULT_LIST_HEADER("vaults.list.header"),
    VAULT_LIST_ENTRY("vaults.list.entry"),
    VAULT_NONE_OWNED("vaults.none-owned"),
    VAULT_AMOUNT_EXCEEDED("vaults.amount-exceeded"),

    VAULT_INFO_HEADER("vaults.info.header"),
    VAULT_INFO_LINE("vaults.info.line"),

    VAULT_ADMIN_OPENED("vaults.admin.opened"),
    VAULT_ADMIN_UNKNOWN_TARGET("vaults.admin.unknown-target"),

    VAULT_DELETED("vaults.deleted"),
    VAULT_DELETE_UNKNOWN("vaults.delete-unknown"),
    VAULT_CANNOT_AFFORD("vaults.cannot-afford"),

    VAULT_RENAMED("vaults.renamed"),
    VAULT_NAME_CLEARED("vaults.name-cleared"),
    VAULT_ICON_SET("vaults.icon-set"),
    VAULT_RENAME_UNKNOWN("vaults.rename-unknown"),
    VAULT_NAME_TOO_LONG("vaults.name-too-long"),
    VAULT_UNKNOWN_MATERIAL("vaults.unknown-material"),
    VAULT_ICON_NOT_ALLOWED("vaults.icon-not-allowed"),
    VAULT_ICON_NO_HELD_ITEM("vaults.icon-no-held-item"),

    VAULT_ITEM_BLOCKED("vaults.item-blocked"),

    VAULT_OVERFLOW_RETURNED("vaults.overflow-returned"),

    VAULT_DELETED_RETURNED("vaults.deleted-returned"),
    VAULT_RETURNS_KEPT("vaults.returns-kept"),

    VAULT_SELECTOR_TITLE("vaults.selector.title"),
    VAULT_SELECTOR_ENTRY_NAME("vaults.selector.entry.name"),
    VAULT_SELECTOR_NAMED_ENTRY("vaults.selector.named-entry"),
    VAULT_SELECTOR_ENTRY_LORE("vaults.selector.entry.lore"),
    VAULT_SELECTOR_LOCKED_NAME("vaults.selector.locked.name"),
    VAULT_SELECTOR_LOCKED_LORE("vaults.selector.locked.lore"),
    VAULT_SELECTOR_LOCKED_CLICK("vaults.selector.locked.click"),
    VAULT_SELECTOR_PREV("vaults.selector.prev"),
    VAULT_SELECTOR_NEXT("vaults.selector.next"),

    VAULT_ALREADY_OPEN("vaults.already-open"),
    VAULT_PLAYERS_ONLY("vaults.players-only");

    private final String key;

    VaultsMessageKey(String key) {
        this.key = key;
    }

    @Override
    public String key() {
        return key;
    }
}
