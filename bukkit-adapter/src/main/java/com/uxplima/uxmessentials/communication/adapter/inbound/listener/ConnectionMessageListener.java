package com.uxplima.uxmessentials.communication.adapter.inbound.listener;

import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.function.BooleanSupplier;
import java.util.function.Predicate;

import org.bukkit.Server;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;

import com.uxplima.uxmessentials.communication.adapter.CommunicationSettings;
import com.uxplima.uxmessentials.communication.adapter.outbound.BukkitInfoSender;
import com.uxplima.uxmessentials.communication.adapter.outbound.ChatMetaSource;
import com.uxplima.uxmessentials.communication.application.ResolveJoinMessage;
import com.uxplima.uxmessentials.communication.application.ResolveQuitMessage;
import com.uxplima.uxmessentials.communication.application.ResolvedMessage;
import com.uxplima.uxmessentials.communication.application.ServerSwitches;
import com.uxplima.uxmessentials.communication.domain.InfoPage;
import com.uxplima.uxmessentials.communication.domain.PlaceholderBindings;
import com.uxplima.uxmessentials.shared.adapter.outbound.BukkitRefs;
import com.uxplima.uxmessentials.shared.application.FirstJoins;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
public final class ConnectionMessageListener implements Listener {

    private static final MiniMessage MINI = MiniMessage.miniMessage();
    private final BooleanSupplier leftToChat;

    private final ResolveJoinMessage resolveJoin;
    private final ResolveQuitMessage resolveQuit;
    private final CommunicationSettings settings;
    private final BukkitInfoSender infoSender;
    private final ChatMetaSource metaSource;
    private final ServerSwitches switches;
    private final FirstJoins firstJoins;
    private final Scheduler scheduler;
    private final Predicate<Player> vanished;

    public ConnectionMessageListener(
            ResolveJoinMessage resolveJoin,
            ResolveQuitMessage resolveQuit,
            CommunicationSettings settings,
            BukkitInfoSender infoSender,
            ChatMetaSource metaSource,
            BooleanSupplier leftToChat,
            ServerSwitches switches,
            FirstJoins firstJoins,
            Scheduler scheduler,
            Predicate<Player> vanished) {
        this.resolveJoin = Objects.requireNonNull(resolveJoin, "resolveJoin");
        this.resolveQuit = Objects.requireNonNull(resolveQuit, "resolveQuit");
        this.settings = Objects.requireNonNull(settings, "settings");
        this.infoSender = Objects.requireNonNull(infoSender, "infoSender");
        this.metaSource = Objects.requireNonNull(metaSource, "metaSource");
        this.leftToChat = Objects.requireNonNull(leftToChat, "leftToChat");
        this.switches = Objects.requireNonNull(switches, "switches");
        this.firstJoins = Objects.requireNonNull(firstJoins, "firstJoins");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.vanished = Objects.requireNonNull(vanished, "vanished");
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        UUID id = player.getUniqueId();
        boolean moved = switches.hidesJoin(id);
        if (leftToChat.getAsBoolean()) {
            if (!moved) {
                sendMotd(player);
            }
            return;
        }
        if (moved) {
            event.joinMessage(null);
            return;
        }
        PlaceholderBindings bindings =
                ConnectionPlaceholders.connection(player, switches.count(onlineCount(player), id, true));
        boolean firstJoin = firstJoins.firstJoin(id, player.hasPlayedBefore());
        @Nullable String group = metaSource.metaFor(player.getUniqueId()).primaryGroup().orElse(null);
        apply(resolveJoin.resolve(firstJoin, group, bindings), event::joinMessage);
        sendMotd(player);
    }

    private void sendMotd(Player player) {
        List<String> motd = settings.motdLines();
        if (!motd.isEmpty()) {
            infoSender.send(BukkitRefs.toRef(player), motd);
            return;
        }
        if (!settings.motdOnJoin()) {
            return;
        }
        settings.motdPage().ifPresent(page -> sendPage(player, page));
    }

    private void sendPage(Player player, InfoPage page) {
        infoSender.send(BukkitRefs.toRef(player), page);
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onQuit(PlayerQuitEvent event) {
        if (leftToChat.getAsBoolean()) {
            return;
        }
        Player player = event.getPlayer();
        PlaceholderBindings bindings = ConnectionPlaceholders.connection(
                player, switches.count(onlineCount(player) - 1, player.getUniqueId(), false));
        apply(resolveQuit.resolve(bindings), event::quitMessage);
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void holdQuit(PlayerQuitEvent event) {
        if (leftToChat.getAsBoolean() || !switches.holdsQuit()) {
            return;
        }
        @Nullable Component line = event.quitMessage();
        if (line == null || vanished.test(event.getPlayer())) {
            return;
        }
        event.quitMessage(null);
        UUID id = event.getPlayer().getUniqueId();
        Server server = event.getPlayer().getServer();
        scheduler.laterGlobal(switches.quitWait(), () -> {
            if (switches.showsHeldQuit(id)) {
                server.sendMessage(line);
            }
        });
    }

    private static void apply(
            ResolvedMessage resolved,
            java.util.function.Consumer<@org.jspecify.annotations.Nullable Component> setter) {
        if (resolved.hasTemplate()) {
            setter.accept(MINI.deserialize(resolved.template().orElseThrow()));
        } else if (resolved.suppressVanilla()) {
            setter.accept(null);
        }
    }

    private static int onlineCount(Player joining) {
        return joining.getServer().getOnlinePlayers().size();
    }
}
