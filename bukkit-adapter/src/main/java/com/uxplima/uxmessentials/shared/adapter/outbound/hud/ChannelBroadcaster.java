package com.uxplima.uxmessentials.shared.adapter.outbound.hud;

import java.time.Duration;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;

import org.bukkit.Bukkit;
import org.bukkit.Sound;
import org.bukkit.entity.Player;

import net.kyori.adventure.bossbar.BossBar;
import net.kyori.adventure.text.Component;

import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.display.BroadcastChannel;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmlib.hud.Titles;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
public final class ChannelBroadcaster {

    private final Scheduler scheduler;
    private final ChannelDisplay display;
    private final Titles titles;

    public ChannelBroadcaster(Scheduler scheduler, ChannelDisplay display) {
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.display = Objects.requireNonNull(display, "display");
        this.titles = new Titles();
    }

    public void broadcast(
            Function<Player, @Nullable Component> render, Set<BroadcastChannel> channels, @Nullable Sound sound) {
        Objects.requireNonNull(render, "render");
        Objects.requireNonNull(channels, "channels");
        if (channels.isEmpty()) {
            return;
        }
        Set<BroadcastChannel> safeChannels = Set.copyOf(channels);
        scheduler.onGlobal(() -> {
            for (Player player : Bukkit.getOnlinePlayers()) {
                PlayerRef who = new PlayerRef(player.getUniqueId(), player.getName());
                scheduler.onEntity(who, () -> deliverTo(who, render, safeChannels, sound));
            }
        });
    }

    public void deliverOne(PlayerRef who, Component component, Set<BroadcastChannel> channels, @Nullable Sound sound) {
        Objects.requireNonNull(who, "who");
        Objects.requireNonNull(component, "component");
        Objects.requireNonNull(channels, "channels");
        if (channels.isEmpty()) {
            return;
        }
        Set<BroadcastChannel> safeChannels = Set.copyOf(channels);
        scheduler.onEntity(who, () -> {
            @Nullable Player player = Bukkit.getPlayer(who.uuid());
            if (player == null || !player.isOnline()) {
                return;
            }
            for (BroadcastChannel channel : safeChannels) {
                deliverChannel(who, player, channel, component);
            }
            playSound(player, sound);
        });
    }

    private void deliverTo(
            PlayerRef who,
            Function<Player, @Nullable Component> render,
            Set<BroadcastChannel> channels,
            @Nullable Sound sound) {
        @Nullable Player player = Bukkit.getPlayer(who.uuid());
        if (player == null || !player.isOnline()) {
            return;
        }
        @Nullable Component component = render.apply(player);
        if (component == null) {
            return;
        }
        for (BroadcastChannel channel : channels) {
            deliverChannel(who, player, channel, component);
        }
        playSound(player, sound);
    }

    private void deliverChannel(PlayerRef who, Player player, BroadcastChannel channel, Component component) {
        switch (channel) {
            case CHAT -> player.sendMessage(component);
            case ACTION_BAR -> player.sendActionBar(component);
            case TITLE -> showTitle(player, component, Component.empty());
            case SUBTITLE -> showTitle(player, Component.empty(), component);
            case BOSS_BAR -> showBossBar(who, player, component);
        }
    }

    private void showTitle(Player player, Component title, Component subtitle) {
        titles.show(
                player,
                title,
                subtitle,
                Duration.ofMillis(display.titleFadeInMs()),
                Duration.ofMillis(display.titleStayMs()),
                Duration.ofMillis(display.titleFadeOutMs()));
    }

    private void showBossBar(PlayerRef who, Player player, Component component) {
        BossBar bar = BossBar.bossBar(component, 1.0f, display.bossBarColor(), display.bossBarOverlay());
        player.showBossBar(bar);
        scheduler.asyncAfter(
                Duration.ofSeconds(display.bossBarSeconds()),
                () -> scheduler.onEntity(who, () -> {
                    @Nullable Player live = Bukkit.getPlayer(who.uuid());
                    if (live != null && live.isOnline()) {
                        live.hideBossBar(bar);
                    }
                }));
    }

    private void playSound(Player player, @Nullable Sound sound) {
        if (sound == null) {
            return;
        }
        player.playSound(Objects.requireNonNull(player.getLocation(), "player location"), sound, 1.0f, 1.0f);
    }
}
