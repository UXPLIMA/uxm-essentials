package com.uxplima.uxmessentials.shared.adapter.outbound.hooks;

import java.lang.reflect.Method;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicBoolean;

import org.bukkit.inventory.ItemStack;

import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmlib.menu.providers.HeadQuery;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
final class HeadDatabaseService implements HeadQuery {

    static final String HEAD_DATABASE_API_CLASS = "me.arcaniax.hdb.api.HeadDatabaseAPI";

    private final Logger log;
    private final AtomicBoolean warned = new AtomicBoolean();

    @Nullable private final Object api;

    @Nullable private final Method getItemHead;

    HeadDatabaseService(Logger log) {
        this.log = Objects.requireNonNull(log, "log");
        Object instance = null;
        Method method = null;
        try {
            Class<?> apiType = Class.forName(HEAD_DATABASE_API_CLASS);
            instance = apiType.getConstructor().newInstance();
            method = apiType.getMethod("getItemHead", String.class);
        } catch (ReflectiveOperationException | RuntimeException failure) {
            degrade(failure);
        }
        this.api = instance;
        this.getItemHead = method;
    }

    static boolean headDatabaseLoadable() {
        try {
            Class.forName(HEAD_DATABASE_API_CLASS);
            return true;
        } catch (ClassNotFoundException absent) {
            return false;
        }
    }

    @Override
    public boolean available() {
        return api != null && getItemHead != null;
    }

    @Override
    public Optional<ItemStack> head(@Nullable String id) {
        Object resolvedApi = api;
        Method method = getItemHead;
        if (id == null || id.isBlank() || resolvedApi == null || method == null) {
            return Optional.empty();
        }
        try {
            Object result = method.invoke(resolvedApi, id);
            return result instanceof ItemStack stack ? Optional.of(stack) : Optional.empty();
        } catch (ReflectiveOperationException | RuntimeException failure) {
            degrade(failure);
            return Optional.empty();
        }
    }

    private void degrade(Exception failure) {
        if (warned.compareAndSet(false, true)) {
            log.warn("event=head_database_lookup_failed reason={}", failure.toString());
        }
    }
}
