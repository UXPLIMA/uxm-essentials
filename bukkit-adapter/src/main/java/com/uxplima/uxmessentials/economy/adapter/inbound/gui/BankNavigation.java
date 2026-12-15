package com.uxplima.uxmessentials.economy.adapter.inbound.gui;

import java.util.Objects;

import org.jspecify.annotations.NullMarked;

@NullMarked
public record BankNavigation(
        BankListMenu bankListMenu, BankActionsMenu bankActionsView, BankMembersMenu bankMembersMenu) {

    public BankNavigation {
        Objects.requireNonNull(bankListMenu, "bankListMenu");
        Objects.requireNonNull(bankActionsView, "bankActionsView");
        Objects.requireNonNull(bankMembersMenu, "bankMembersMenu");
    }
}
