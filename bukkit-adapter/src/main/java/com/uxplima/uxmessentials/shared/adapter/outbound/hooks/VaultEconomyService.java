package com.uxplima.uxmessentials.shared.adapter.outbound.hooks;

import java.util.Objects;
import java.util.UUID;

import org.bukkit.OfflinePlayer;
import org.bukkit.Server;
import org.bukkit.plugin.RegisteredServiceProvider;

import net.milkbowl.vault.economy.Economy;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
final class VaultEconomyService implements EconomyQuery {

    private final Server server;

    @Nullable private final Economy economy;

    VaultEconomyService(Server server) {
        this.server = Objects.requireNonNull(server, "server");
        RegisteredServiceProvider<Economy> registration =
                server.getServicesManager().getRegistration(Economy.class);
        this.economy = registration == null ? null : registration.getProvider();
    }

    @Override
    public boolean available() {
        return active() != null;
    }

    @Override
    public double balance(UUID player) {
        Economy active = active();
        return active == null ? 0 : active.getBalance(offline(player));
    }

    @Override
    public boolean has(UUID player, double amount) {
        Economy active = active();
        return active != null && active.has(offline(player), amount);
    }

    @Override
    public boolean withdraw(UUID player, double amount) {
        Economy active = active();
        return active != null && active.withdrawPlayer(offline(player), amount).transactionSuccess();
    }

    @Override
    public boolean deposit(UUID player, double amount) {
        Economy active = active();
        return active != null && active.depositPlayer(offline(player), amount).transactionSuccess();
    }

    @Override
    public String format(double amount) {
        Economy active = active();
        return active == null ? Double.toString(amount) : active.format(amount);
    }

    private @Nullable Economy active() {
        Economy resolved = this.economy;
        return resolved != null && resolved.isEnabled() ? resolved : null;
    }

    private OfflinePlayer offline(UUID player) {
        return server.getOfflinePlayer(Objects.requireNonNull(player, "player"));
    }
}
