package com.uxplima.uxmessentials.servertweaks.adapter;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import org.bukkit.event.Listener;
import org.bukkit.plugin.Plugin;

import com.uxplima.uxmessentials.servertweaks.adapter.inbound.SignedVelocityChannelListener;
import com.uxplima.uxmessentials.servertweaks.adapter.inbound.listener.ServerBrandJoinListener;
import com.uxplima.uxmessentials.servertweaks.adapter.inbound.listener.SignedVelocityChatListener;
import com.uxplima.uxmessentials.servertweaks.adapter.inbound.listener.SignedVelocityCommandListener;
import com.uxplima.uxmessentials.servertweaks.adapter.inbound.listener.SignedVelocityQuitListener;
import com.uxplima.uxmessentials.servertweaks.adapter.inbound.listener.UnsignedChatListener;
import com.uxplima.uxmessentials.servertweaks.adapter.outbound.ConsoleFilterInstaller;
import com.uxplima.uxmessentials.servertweaks.adapter.outbound.ConsoleSpamFilter;
import com.uxplima.uxmessentials.servertweaks.adapter.outbound.PluginMessageBrandSender;
import com.uxplima.uxmessentials.servertweaks.application.ServerTweaksConfig;
import com.uxplima.uxmessentials.servertweaks.application.SignedDirectiveQueue;
import com.uxplima.uxmessentials.shared.application.module.ModuleContext;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class ServerTweaksWiring {

    private ServerTweaksWiring() {}

    public static Wired wire(Plugin plugin, ModuleContext ctx) {
        Objects.requireNonNull(plugin, "plugin");
        Objects.requireNonNull(ctx, "ctx");
        ServerTweaksConfig config = ServerTweaksConfig.from(ctx.config());
        Logger log = ctx.kernel().log();
        List<Listener> listeners = new ArrayList<>();
        List<Runnable> stops = new ArrayList<>();
        wireF3Brand(plugin, config.f3Brand(), ctx.kernel().scheduler(), listeners, stops);
        wireConsoleFilter(config.consoleFilter(), log, stops);
        wireNoChatReports(config.noChatReports(), listeners);
        wireSignedVelocity(plugin, config.signedVelocity(), log, listeners, stops);
        return new Wired(List.copyOf(listeners), List.copyOf(stops));
    }

    private static void wireF3Brand(
            Plugin plugin,
            ServerTweaksConfig.F3Brand f3Brand,
            Scheduler scheduler,
            List<Listener> listeners,
            List<Runnable> stops) {
        if (!f3Brand.enabled()) {
            return;
        }
        plugin.getServer().getMessenger().registerOutgoingPluginChannel(plugin, PluginMessageBrandSender.BRAND_CHANNEL);
        PluginMessageBrandSender sender = new PluginMessageBrandSender(plugin, f3Brand.brand());
        listeners.add(new ServerBrandJoinListener(true, sender, scheduler));
        stops.add(() -> plugin.getServer()
                .getMessenger()
                .unregisterOutgoingPluginChannel(plugin, PluginMessageBrandSender.BRAND_CHANNEL));
    }

    private static void wireConsoleFilter(
            ServerTweaksConfig.ConsoleFilter consoleFilter, Logger log, List<Runnable> stops) {
        if (!consoleFilter.enabled()) {
            return;
        }
        ConsoleFilterInstaller installer =
                new ConsoleFilterInstaller(new ConsoleSpamFilter(consoleFilter.toPolicy()), log);
        installer.install();
        stops.add(installer::uninstall);
    }

    private static void wireNoChatReports(ServerTweaksConfig.NoChatReports noChatReports, List<Listener> listeners) {
        if (!noChatReports.enabled()) {
            return;
        }
        listeners.add(new UnsignedChatListener(noChatReports.toPolicy()));
    }

    private static void wireSignedVelocity(
            Plugin plugin,
            ServerTweaksConfig.SignedVelocity signedVelocity,
            Logger log,
            List<Listener> listeners,
            List<Runnable> stops) {
        if (!signedVelocity.enabled()) {
            return;
        }
        SignedDirectiveQueue queue = new SignedDirectiveQueue();
        SignedVelocityChannelListener channel = new SignedVelocityChannelListener(queue, log);
        plugin.getServer()
                .getMessenger()
                .registerIncomingPluginChannel(plugin, SignedVelocityChannelListener.CHANNEL, channel);
        listeners.add(new SignedVelocityChatListener(queue));
        listeners.add(new SignedVelocityCommandListener(queue));
        listeners.add(new SignedVelocityQuitListener(queue));
        stops.add(() -> {
            plugin.getServer()
                    .getMessenger()
                    .unregisterIncomingPluginChannel(plugin, SignedVelocityChannelListener.CHANNEL, channel);
            queue.clear();
        });
    }

    public record Wired(List<Listener> listeners, List<Runnable> stops) {

        public Wired {
            listeners = List.copyOf(listeners);
            stops = List.copyOf(stops);
        }

        public void stop() {
            for (int i = stops.size() - 1; i >= 0; i--) {
                stops.get(i).run();
            }
        }
    }
}
