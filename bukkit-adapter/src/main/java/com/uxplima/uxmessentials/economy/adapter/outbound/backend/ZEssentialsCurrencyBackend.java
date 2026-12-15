package com.uxplima.uxmessentials.economy.adapter.outbound.backend;

import java.math.BigDecimal;
import java.util.Objects;
import java.util.UUID;

import org.bukkit.Server;
import org.bukkit.plugin.Plugin;

import com.uxplima.uxmessentials.economy.domain.Precision;
import com.uxplima.uxmessentials.shared.application.port.Logger;

public final class ZEssentialsCurrencyBackend extends ReflectiveCurrencyBackend {

    private static final String PLUGIN_NAME = "zEssentials";

    public ZEssentialsCurrencyBackend(String name, Server server, Logger log) {
        super("zessentials:" + Objects.requireNonNull(name, "name"), PLUGIN_NAME, name, server, log, Precision.DECIMAL);
    }

    @Override
    protected double readBalance(UUID player) throws ReflectiveOperationException {
        Object manager = economyManager();
        Object money = balanceOf(manager, player);
        return money instanceof Number number ? number.doubleValue() : 0;
    }

    @Override
    protected boolean changeBalance(UUID player, BigDecimal amount, boolean deposit)
            throws ReflectiveOperationException {
        Object manager = economyManager();
        if (!deposit) {
            Object money = balanceOf(manager, player);
            double current = money instanceof Number number ? number.doubleValue() : 0;
            if (current < amount.doubleValue()) {
                return false;
            }
        }
        Object handle = manager.getClass()
                .getMethod(deposit ? "deposit" : "withdraw", UUID.class, String.class, BigDecimal.class)
                .invoke(manager, player, economyName(), amount);
        return !Boolean.FALSE.equals(handle);
    }

    private Object balanceOf(Object manager, UUID player) throws ReflectiveOperationException {
        return manager.getClass()
                .getMethod("getBalance", UUID.class, String.class)
                .invoke(manager, player, economyName());
    }

    private String economyName() {
        return currency != null ? currency : "default";
    }

    private Object economyManager() throws ReflectiveOperationException {
        Plugin plugin = server.getPluginManager().getPlugin(PLUGIN_NAME);
        if (plugin == null) {
            throw new ReflectiveOperationException("zEssentials plugin instance unavailable");
        }
        Object manager = plugin.getClass().getMethod("getEconomyManager").invoke(plugin);
        if (manager == null) {
            throw new ReflectiveOperationException("zEssentials economy manager unavailable");
        }
        return manager;
    }
}
