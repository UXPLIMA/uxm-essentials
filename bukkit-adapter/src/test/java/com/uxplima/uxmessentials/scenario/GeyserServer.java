package com.uxplima.uxmessentials.scenario;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import org.geysermc.api.Geyser;
import org.geysermc.api.GeyserApiBase;
import org.geysermc.api.connection.Connection;
import org.geysermc.cumulus.form.Form;
import org.geysermc.cumulus.form.util.FormBuilder;
import org.jspecify.annotations.Nullable;

final class GeyserServer implements GeyserApiBase {

    private static final GeyserServer INSTANCE = register();

    private final Set<UUID> bedrock = ConcurrentHashMap.newKeySet();

    private final List<Sent> sent = new ArrayList<>();

    private GeyserServer() {}

    static GeyserServer installed() {
        return INSTANCE;
    }

    private static GeyserServer register() {
        GeyserServer geyser = new GeyserServer();
        Geyser.set(geyser);
        return geyser;
    }

    void connect(UUID player) {
        bedrock.add(player);
    }

    void reset() {
        bedrock.clear();
        synchronized (sent) {
            sent.clear();
        }
    }

    List<Sent> sent() {
        synchronized (sent) {
            return List.copyOf(sent);
        }
    }

    @Override
    public boolean isBedrockPlayer(UUID uuid) {
        return bedrock.contains(uuid);
    }

    @Override
    public @Nullable Connection connectionByUuid(UUID uuid) {
        return null;
    }

    @Override
    public @Nullable Connection connectionByXuid(String xuid) {
        return null;
    }

    @Override
    public boolean sendForm(UUID uuid, Form form) {
        if (!bedrock.contains(uuid)) {
            return false;
        }
        synchronized (sent) {
            sent.add(new Sent(uuid, form));
        }
        return true;
    }

    @Override
    public boolean sendForm(UUID uuid, FormBuilder<?, ?, ?> builder) {
        return sendForm(uuid, builder.build());
    }

    @Override
    public boolean transfer(UUID uuid, String address, int port) {
        return false;
    }

    @Override
    public List<? extends Connection> onlineConnections() {
        return List.of();
    }

    @Override
    public int onlineConnectionsCount() {
        return bedrock.size();
    }

    @Override
    public String usernamePrefix() {
        return "";
    }

    record Sent(UUID player, Form form) {}
}
