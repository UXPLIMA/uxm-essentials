package com.uxplima.uxmessentials.presence.adapter;

import java.time.Clock;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;
import java.util.function.Predicate;

import org.bukkit.event.Listener;
import org.bukkit.plugin.Plugin;

import com.uxplima.uxmessentials.persistence.lookup.PlayerNameRepositories;
import com.uxplima.uxmessentials.persistence.presence.PresenceStores;
import com.uxplima.uxmessentials.persistence.runtime.Persistence;
import com.uxplima.uxmessentials.presence.adapter.inbound.command.PresenceCommands;
import com.uxplima.uxmessentials.presence.adapter.inbound.command.PresenceSettingsCommand;
import com.uxplima.uxmessentials.presence.adapter.inbound.gui.OnlinePlayerListView;
import com.uxplima.uxmessentials.presence.adapter.inbound.gui.PresenceSettingsView;
import com.uxplima.uxmessentials.presence.adapter.inbound.listener.AfkPickupListener;
import com.uxplima.uxmessentials.presence.adapter.inbound.listener.NickJoinListener;
import com.uxplima.uxmessentials.presence.adapter.inbound.listener.PresenceActivityListener;
import com.uxplima.uxmessentials.presence.adapter.inbound.listener.PresenceLifecycleListener;
import com.uxplima.uxmessentials.presence.adapter.inbound.listener.SleepExclusionListener;
import com.uxplima.uxmessentials.presence.adapter.outbound.AfkSweep;
import com.uxplima.uxmessentials.presence.adapter.outbound.BukkitNickDisplay;
import com.uxplima.uxmessentials.presence.adapter.outbound.BukkitPresenceAudience;
import com.uxplima.uxmessentials.presence.adapter.outbound.InMemoryPresenceStore;
import com.uxplima.uxmessentials.presence.application.ClearAfkOnActivity;
import com.uxplima.uxmessentials.presence.application.ClearNick;
import com.uxplima.uxmessentials.presence.application.MarkAfk;
import com.uxplima.uxmessentials.presence.application.NickOwners;
import com.uxplima.uxmessentials.presence.application.PlayerNicks;
import com.uxplima.uxmessentials.presence.application.SetNick;
import com.uxplima.uxmessentials.presence.application.port.NickRecords;
import com.uxplima.uxmessentials.presence.application.port.PresenceAudience;
import com.uxplima.uxmessentials.presence.application.port.PresenceStore;
import com.uxplima.uxmessentials.shared.adapter.inbound.command.CommandRegistration;
import com.uxplima.uxmessentials.shared.adapter.inbound.gui.GuiLayouts;
import com.uxplima.uxmessentials.shared.adapter.inbound.gui.GuiText;
import com.uxplima.uxmessentials.shared.adapter.inbound.gui.ManagementGuiEntry;
import com.uxplima.uxmessentials.shared.adapter.inbound.gui.ManagementGuiRegistry;
import com.uxplima.uxmessentials.shared.adapter.inbound.settings.HeldSettingsListener;
import com.uxplima.uxmessentials.shared.adapter.outbound.bus.Bus;
import com.uxplima.uxmessentials.shared.adapter.outbound.bus.PlayerSettingsSync;
import com.uxplima.uxmessentials.shared.adapter.outbound.lookup.VisibleNetwork;
import com.uxplima.uxmessentials.shared.application.message.Notifier;
import com.uxplima.uxmessentials.shared.application.module.KernelPorts;
import com.uxplima.uxmessentials.shared.application.module.ModuleContext;
import com.uxplima.uxmessentials.shared.application.permission.SocialPermissions;
import com.uxplima.uxmessentials.shared.application.settings.SettingsSessions;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmlib.menu.Menus;
import com.uxplima.uxmlib.scheduler.PaperScheduler;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class PresenceWiring {

    private PresenceWiring() {}

    public static Wired wire(
            Plugin plugin,
            ModuleContext ctx,
            Predicate<UUID> vanishLookup,
            Consumer<PlayerRef> vanishToggle,
            GuiLayouts guiLayouts,
            ManagementGuiRegistry guiRegistry,
            Menus menus,
            Persistence persistence,
            Bus bus,
            VisibleNetwork network) {
        Objects.requireNonNull(plugin, "plugin");
        Objects.requireNonNull(persistence, "persistence");
        Objects.requireNonNull(bus, "bus");
        Objects.requireNonNull(ctx, "ctx");
        Objects.requireNonNull(vanishLookup, "vanishLookup");
        Objects.requireNonNull(vanishToggle, "vanishToggle");
        Objects.requireNonNull(guiLayouts, "guiLayouts");
        Objects.requireNonNull(guiRegistry, "guiRegistry");
        Objects.requireNonNull(menus, "menus");
        Objects.requireNonNull(network, "network");
        KernelPorts kernel = ctx.kernel();
        PresenceSettings settings = new PresenceSettings(ctx.config());
        Clock clock = Clock.systemUTC();
        AtomicBoolean running = new AtomicBoolean(true);

        InMemoryPresenceStore store = new InMemoryPresenceStore(clock, vanishLookup);
        PresenceAudience audience = new BukkitPresenceAudience();
        Notifier notifier = new Notifier(kernel.messages(), kernel.messageSink());
        NickRecords nickRecords = PresenceStores.nicks(persistence);
        PlayerNicks nicks = new PlayerNicks(
                nickRecords,
                PlayerNameRepositories.jooq(persistence),
                new BukkitNickDisplay(plugin.getServer(), kernel.scheduler()),
                kernel.scheduler(),
                kernel.log(),
                PlayerSettingsSync.announcer(bus.publisher()));
        PlayerSettingsSync.register(bus.registry(), nicks.settings());
        HeldSettingsListener heldNicks = new HeldSettingsListener(
                new SettingsSessions(nicks.settings(), kernel.scheduler()), kernel.playerLookup());
        heldNicks.adoptOnline(plugin.getServer().getOnlinePlayers());

        PresenceServices services = assemble(kernel, store, audience, notifier, nicks, nickRecords);
        AfkSweep sweep = new AfkSweep(
                kernel.scheduler(),
                store,
                services.markAfk(),
                kernel.log(),
                settings.sweepInterval(),
                settings.idleThreshold(),
                running::get,
                clock);
        GuiText guiText = new GuiText(kernel.messages());
        PresenceSettingsView settingsView = new PresenceSettingsView(
                guiText,
                new PaperScheduler(plugin),
                guiLayouts,
                kernel.messages(),
                services,
                store,
                vanishToggle,
                menus,
                guiRegistry.trail());
        guiRegistry.register(new ManagementGuiEntry(
                "presence",
                com.uxplima.uxmessentials.presence.domain.PresenceMessageKey.GUI_SETTINGS_TITLE,
                org.bukkit.Material.CLOCK,
                SocialPermissions.PRESENCE_GUI,
                settingsView::open));
        com.uxplima.uxmessentials.shared.adapter.inbound.gui.EntityListLayout listLayout = guiLayouts.loadEntityList(
                "presence",
                "list",
                com.uxplima.uxmessentials.shared.adapter.inbound.gui.EntityListLayout.paginatedDefault(
                        org.bukkit.Material.PLAYER_HEAD));
        OnlinePlayerListView listView = new OnlinePlayerListView(menus, guiText, kernel.scheduler(), listLayout);
        List<CommandRegistration> commands = new ArrayList<>(PresenceCommands.all(
                services, kernel.messages(), kernel.scheduler(), listView, kernel.playerLookup(), network));
        commands.add(new PresenceSettingsCommand(services, kernel.messages(), kernel.scheduler(), settingsView));
        List<Listener> listeners = new ArrayList<>(listeners(kernel, settings, services, store, notifier));
        listeners.add(heldNicks);
        listeners.add(new NickJoinListener(plugin, nicks, kernel.scheduler(), kernel.log()));
        return new Wired(commands, List.copyOf(listeners), sweep, store, services, nicks, running, clock);
    }

    private static List<Listener> listeners(
            KernelPorts kernel,
            PresenceSettings settings,
            PresenceServices services,
            InMemoryPresenceStore store,
            Notifier notifier) {
        List<Listener> listeners = new ArrayList<>();
        listeners.add(new PresenceActivityListener(
                services.clearAfk(), kernel.scheduler(), settings.activityPolicy(), settings.moveThresholdBlocks()));
        listeners.add(new PresenceLifecycleListener(store));
        if (settings.disablePickupWhileAfk()) {
            listeners.add(new AfkPickupListener(store, notifier));
        }
        if (settings.sleepIgnoresAfk()) {
            listeners.add(new SleepExclusionListener(store, kernel.scheduler()));
        }
        return List.copyOf(listeners);
    }

    private static PresenceServices assemble(
            KernelPorts kernel,
            PresenceStore store,
            PresenceAudience audience,
            Notifier notifier,
            PlayerNicks nicks,
            NickRecords nickRecords) {
        var events = kernel.events();
        Clock clock = Clock.systemUTC();
        MarkAfk markAfk = new MarkAfk(store, audience, notifier, events, clock);
        ClearAfkOnActivity clearAfk = new ClearAfkOnActivity(store, audience, notifier, events, clock);
        SetNick setNick = new SetNick(nicks, kernel.scheduler(), notifier, kernel.log());
        ClearNick clearNick = new ClearNick(nicks, kernel.scheduler(), notifier, kernel.log());
        return new PresenceServices(
                markAfk, clearAfk, setNick, clearNick, new NickOwners(nickRecords, kernel.playerLookup()));
    }

    public record Wired(
            List<CommandRegistration> commands,
            List<Listener> listeners,
            AfkSweep afkSweep,
            InMemoryPresenceStore store,
            PresenceServices services,
            PlayerNicks nicks,
            AtomicBoolean running,
            Clock clock) {

        public Wired {
            commands = List.copyOf(commands);
            listeners = List.copyOf(listeners);
            Objects.requireNonNull(afkSweep, "afkSweep");
            Objects.requireNonNull(store, "store");
            Objects.requireNonNull(services, "services");
            Objects.requireNonNull(nicks, "nicks");
            Objects.requireNonNull(running, "running");
            Objects.requireNonNull(clock, "clock");
        }

        public void startBackgroundWork() {
            afkSweep.start();
        }

        public void stop() {
            running.set(false);
            store.clear();
        }
    }
}
