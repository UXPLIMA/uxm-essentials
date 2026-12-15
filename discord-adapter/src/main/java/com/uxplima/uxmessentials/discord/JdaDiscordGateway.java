package com.uxplima.uxmessentials.discord;

import java.util.EnumSet;
import java.util.Objects;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import net.dv8tion.jda.api.JDA;
import net.dv8tion.jda.api.JDABuilder;
import net.dv8tion.jda.api.entities.channel.concrete.TextChannel;
import net.dv8tion.jda.api.exceptions.InvalidTokenException;
import net.dv8tion.jda.api.requests.GatewayIntent;
import net.dv8tion.jda.api.utils.cache.CacheFlag;

public final class JdaDiscordGateway implements DiscordGateway {

    private static final long READY_TIMEOUT_SECONDS = 30L;

    private final AtomicReference<JDA> client = new AtomicReference<>();

    @Override
    public void connect(String token) throws DiscordConnectException {
        Objects.requireNonNull(token, "token");
        if (token.isBlank()) {
            throw new DiscordConnectException("discord token is blank");
        }
        try {
            JDA jda = build(token).build().awaitReady();
            client.set(jda);
        } catch (InvalidTokenException badToken) {
            throw new DiscordConnectException("discord token rejected by the gateway", badToken);
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
            throw new DiscordConnectException("interrupted while connecting to discord", interrupted);
        } catch (RuntimeException failure) {
            throw new DiscordConnectException("failed to connect to discord", failure);
        }
    }

    @Override
    public void sendToChannel(String channelId, String message) {
        Objects.requireNonNull(channelId, "channelId");
        Objects.requireNonNull(message, "message");
        JDA jda = client.get();
        if (jda == null || message.isBlank()) {
            return;
        }
        TextChannel channel = jda.getTextChannelById(channelId);
        if (channel == null) {
            return;
        }
        channel.sendMessage(message).queue();
    }

    @Override
    public boolean isConnected() {
        JDA jda = client.get();
        return jda != null && jda.getStatus() == JDA.Status.CONNECTED;
    }

    @Override
    public void shutdown() {
        JDA jda = client.getAndSet(null);
        if (jda == null) {
            return;
        }
        jda.shutdown();
        try {
            boolean clean = jda.awaitShutdown(READY_TIMEOUT_SECONDS, TimeUnit.SECONDS);
            if (!clean) {
                jda.shutdownNow();
            }
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
            jda.shutdownNow();
        }
    }

    private static JDABuilder build(String token) {
        return JDABuilder.createLight(token, EnumSet.of(GatewayIntent.GUILD_MESSAGES))
                .disableCache(EnumSet.allOf(CacheFlag.class));
    }
}
