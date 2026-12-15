package com.uxplima.uxmessentials.economy.adapter.outbound.backend;

import java.lang.reflect.Method;
import java.math.BigDecimal;
import java.util.UUID;

import org.bukkit.Server;

import com.uxplima.uxmessentials.economy.domain.Precision;
import com.uxplima.uxmessentials.shared.application.port.Logger;

public final class PlayerPointsCurrencyBackend extends ReflectiveCurrencyBackend {

    private static final String PLUGIN_NAME = "PlayerPoints";
    private static final String API_CLASS = "org.black_ixx.playerpoints.PlayerPoints";

    public PlayerPointsCurrencyBackend(Server server, Logger log) {
        super("playerpoints", PLUGIN_NAME, null, server, log, Precision.INTEGRAL);
    }

    @Override
    protected double readBalance(UUID player) throws ReflectiveOperationException {
        Object api = api();
        Object points = api.getClass().getMethod("look", UUID.class).invoke(api, player);
        return ((Number) points).doubleValue();
    }

    @Override
    protected boolean changeBalance(UUID player, BigDecimal amount, boolean deposit)
            throws ReflectiveOperationException {
        Object api = api();
        Method method = api.getClass().getMethod(deposit ? "give" : "take", UUID.class, int.class);
        Object ok = method.invoke(api, player, Math.max(0, amount.intValueExact()));
        return Boolean.TRUE.equals(ok);
    }

    private static Object api() throws ReflectiveOperationException {
        Object api = Class.forName(API_CLASS).getMethod("getAPI").invoke(null);
        if (api == null) {
            throw new ReflectiveOperationException("PlayerPoints.getAPI() returned null");
        }
        return api;
    }
}
