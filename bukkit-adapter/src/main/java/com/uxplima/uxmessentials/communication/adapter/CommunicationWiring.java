package com.uxplima.uxmessentials.communication.adapter;

import java.nio.file.Path;
import java.time.Clock;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

import org.bukkit.entity.Player;
import org.bukkit.event.Listener;
import org.bukkit.plugin.Plugin;

import com.uxplima.uxmessentials.communication.adapter.inbound.command.CommunicationCommands;
import com.uxplima.uxmessentials.communication.adapter.inbound.command.CommunicationGuiCommand;
import com.uxplima.uxmessentials.communication.adapter.inbound.gui.AnnouncementEditorView;
import com.uxplima.uxmessentials.communication.adapter.inbound.gui.CommunicationAdminMenu;
import com.uxplima.uxmessentials.communication.adapter.inbound.listener.AdvancementMessageListener;
import com.uxplima.uxmessentials.communication.adapter.inbound.listener.ChatFormatListener;
import com.uxplima.uxmessentials.communication.adapter.inbound.listener.ChatLockListener;
import com.uxplima.uxmessentials.communication.adapter.inbound.listener.ConnectionMessageListener;
import com.uxplima.uxmessentials.communication.adapter.inbound.listener.DeathMessageListener;
import com.uxplima.uxmessentials.communication.adapter.outbound.AnnouncerTask;
import com.uxplima.uxmessentials.communication.adapter.outbound.AtomicSequenceCounter;
import com.uxplima.uxmessentials.communication.adapter.outbound.BukkitAnnouncerBroadcaster;
import com.uxplima.uxmessentials.communication.adapter.outbound.BukkitInfoSender;
import com.uxplima.uxmessentials.communication.adapter.outbound.ChatMetaSource;
import com.uxplima.uxmessentials.communication.adapter.outbound.ChatMetaSources;
import com.uxplima.uxmessentials.communication.adapter.outbound.ChatPlaceholderExpander;
import com.uxplima.uxmessentials.communication.adapter.outbound.ThreadLocalRandomSource;
import com.uxplima.uxmessentials.communication.application.BroadcastOptOut;
import com.uxplima.uxmessentials.communication.application.InfoRegistry;
import com.uxplima.uxmessentials.communication.application.MergeAnnouncements;
import com.uxplima.uxmessentials.communication.application.NextAnnouncement;
import com.uxplima.uxmessentials.communication.application.ResolveConnectionMessage;
import com.uxplima.uxmessentials.communication.application.ResolveDeathMessage;
import com.uxplima.uxmessentials.communication.application.ResolveJoinMessage;
import com.uxplima.uxmessentials.communication.application.ResolveQuitMessage;
import com.uxplima.uxmessentials.communication.application.ServerSwitches;
import com.uxplima.uxmessentials.communication.application.SharedBroadcastOptOut;
import com.uxplima.uxmessentials.communication.application.port.AnnouncementStore;
import com.uxplima.uxmessentials.communication.application.port.AnnouncerSettingsStore;
import com.uxplima.uxmessentials.communication.application.port.BroadcastOptOutStore;
import com.uxplima.uxmessentials.communication.application.port.RandomSource;
import com.uxplima.uxmessentials.communication.domain.AnnouncerConfig;
import com.uxplima.uxmessentials.shared.adapter.inbound.command.CommandRegistration;
import com.uxplima.uxmessentials.shared.adapter.inbound.gui.GuiLayouts;
import com.uxplima.uxmessentials.shared.adapter.inbound.gui.GuiText;
import com.uxplima.uxmessentials.shared.adapter.inbound.settings.HeldSettingsListener;
import com.uxplima.uxmessentials.shared.adapter.inbound.settings.LegacySwitches;
import com.uxplima.uxmessentials.shared.adapter.outbound.bus.BroadcastSync;
import com.uxplima.uxmessentials.shared.adapter.outbound.bus.Bus;
import com.uxplima.uxmessentials.shared.adapter.outbound.bus.PlayerSettingsSync;
import com.uxplima.uxmessentials.shared.adapter.outbound.chat.UxmChatStepBack;
import com.uxplima.uxmessentials.shared.adapter.outbound.hud.ChannelBroadcaster;
import com.uxplima.uxmessentials.shared.adapter.outbound.hud.HudText;
import com.uxplima.uxmessentials.shared.adapter.outbound.papi.PlaceholderApiSupport;
import com.uxplima.uxmessentials.shared.adapter.outbound.permission.CatalogPermissionCheck;
import com.uxplima.uxmessentials.shared.application.FirstJoins;
import com.uxplima.uxmessentials.shared.application.message.Notifier;
import com.uxplima.uxmessentials.shared.application.module.KernelPorts;
import com.uxplima.uxmessentials.shared.application.module.ModuleContext;
import com.uxplima.uxmessentials.shared.application.port.NetworkPresence;
import com.uxplima.uxmessentials.shared.application.port.PlayerSwitchStore;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.application.settings.PlayerSwitches;
import com.uxplima.uxmessentials.shared.application.settings.SettingsSessions;
import com.uxplima.uxmessentials.shared.display.ConditionContext;
import com.uxplima.uxmlib.gui.input.TextInput;
import com.uxplima.uxmlib.menu.Menus;
import com.uxplima.uxmlib.menu.binding.MenuBindings;
import com.uxplima.uxmlib.scheduler.PaperScheduler;
import com.uxplima.uxmlib.text.style.Theme;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class CommunicationWiring {

    private static final String MODULE_DIR = "modules/communication";

    private CommunicationWiring() {}

    public static Wired wire(
            Plugin plugin,
            ModuleContext ctx,
            AnnouncementStore announcementStore,
            AnnouncerSettingsStore announcerSettingsStore,
            PlayerSwitchStore switchStore,
            Bus bus,
            Network network,
            Supplier<Theme> theme,
            GuiLayouts guiLayouts,
            TextInput textInput,
            Menus menus,
            MenuBindings menuBindings) {
        Objects.requireNonNull(plugin, "plugin");
        Objects.requireNonNull(ctx, "ctx");
        Objects.requireNonNull(announcementStore, "announcementStore");
        Objects.requireNonNull(announcerSettingsStore, "announcerSettingsStore");
        Objects.requireNonNull(switchStore, "switchStore");
        Objects.requireNonNull(bus, "bus");
        Objects.requireNonNull(network, "network");
        Objects.requireNonNull(theme, "theme");
        Objects.requireNonNull(guiLayouts, "guiLayouts");
        Objects.requireNonNull(textInput, "textInput");
        Objects.requireNonNull(menus, "menus");
        Objects.requireNonNull(menuBindings, "menuBindings");
        KernelPorts kernel = ctx.kernel();
        Path dir = plugin.getDataFolder().toPath().resolve(MODULE_DIR);
        CommunicationSettings settings = new CommunicationSettings(dir, kernel.log());
        AtomicBoolean running = new AtomicBoolean(true);

        PlayerSwitches switches = new PlayerSwitches(
                SharedBroadcastOptOut.NAMES,
                switchStore,
                Clock.systemUTC(),
                kernel.scheduler(),
                kernel.log(),
                PlayerSettingsSync.announcer(bus.publisher()));
        PlayerSettingsSync.register(bus.registry(), switches);
        BroadcastOptOutStore optOutStore = new SharedBroadcastOptOut(switches);
        HeldSettingsListener heldSwitches =
                new HeldSettingsListener(new SettingsSessions(switches, kernel.scheduler()), kernel.playerLookup());
        heldSwitches.adoptOnline(plugin.getServer().getOnlinePlayers());
        RandomSource random = new ThreadLocalRandomSource();
        BukkitInfoSender infoSender = new BukkitInfoSender(kernel.messageSink());
        Notifier notifier = new Notifier(kernel.messages(), kernel.messageSink());
        InfoRegistry registry = settings.infoRegistry();
        ChatLock chatLock = new ChatLock();

        MergeAnnouncements merge = new MergeAnnouncements(announcementStore, announcerSettingsStore);
        Supplier<AnnouncerConfig> mergedConfig = () -> merge.merge(settings.announcerConfig());

        CommunicationServices services = assemble(kernel, settings, mergedConfig, optOutStore, random, notifier);
        ChannelBroadcaster channelBroadcaster = new ChannelBroadcaster(kernel.scheduler(), settings.announcerDisplay());
        BukkitAnnouncerBroadcaster broadcaster = new BukkitAnnouncerBroadcaster(
                kernel.messageSink(),
                kernel.messages(),
                optOutStore,
                channelBroadcaster,
                CommunicationWiring::conditionContext,
                kernel.scheduler(),
                BroadcastSync.publisher(bus.publisher()));
        BroadcastSync.register(bus.registry(), broadcaster::broadcastHere);
        UxmChatStepBack chat = new UxmChatStepBack(plugin.getServer());
        AnnouncerTask announcer = new AnnouncerTask(
                kernel.scheduler(),
                services.nextAnnouncement(),
                broadcaster,
                mergedConfig,
                running::get,
                () -> chat.covers(UxmChatStepBack.ANNOUNCEMENTS));
        GuiText guiText = new GuiText(kernel.messages());
        AnnouncementEditorView editorView = new AnnouncementEditorView(
                menus,
                guiText,
                theme,
                new PaperScheduler(plugin),
                kernel.messages(),
                announcementStore,
                announcerSettingsStore,
                guiLayouts,
                textInput);
        CommunicationAdminMenu adminMenu = new CommunicationAdminMenu(
                menus,
                guiText,
                kernel.scheduler(),
                kernel.messages(),
                chatLock,
                broadcaster,
                mergedConfig,
                notifier,
                kernel.messageSink(),
                textInput);
        adminMenu.register(menuBindings, plugin.getDataFolder().toPath(), kernel.log());
        List<CommandRegistration> commands = new ArrayList<>(CommunicationCommands.all(
                services.broadcastOptOut(),
                registry,
                infoSender,
                notifier,
                kernel.messages(),
                broadcaster,
                announcer,
                mergedConfig,
                kernel.scheduler(),
                kernel.messageSink(),
                chatLock,
                settings,
                editorView));
        commands.add(new CommunicationGuiCommand(adminMenu, kernel.messages()));
        ChatMetaSource chatMeta = ChatMetaSources.create(plugin.getServer());
        ChatPlaceholderExpander chatPlaceholders = ChatPlaceholderExpander.create();
        List<Listener> listeners = new ArrayList<>(listeners(
                services,
                registry,
                infoSender,
                settings,
                chatLock,
                notifier,
                channelBroadcaster,
                optOutStore,
                kernel.scheduler(),
                chatMeta,
                chatPlaceholders,
                chat,
                new ServerSwitches(network.presence(), settings::serverSwitches, network::networked),
                network.firstJoins()));
        listeners.add(heldSwitches);
        listeners.add(
                new LegacySwitches(plugin, switches, Map.of("broadcast-opt-out", SharedBroadcastOptOut.BROADCASTS)));
        Runnable reload = () -> {
            settings.reload();
            announcer.rearmOverrides();
        };
        return new Wired(
                List.copyOf(commands), listeners, announcer, running, chatLock, optOutStore, adminMenu, reload);
    }

    private static ConditionContext conditionContext(Player player) {
        return new ConditionContext(
                node -> CatalogPermissionCheck.has(player, node),
                player.getWorld().getName(),
                player.getGameMode().name(),
                PlaceholderApiSupport.markupBridge(player.getUniqueId()));
    }

    private static CommunicationServices assemble(
            KernelPorts kernel,
            CommunicationSettings settings,
            Supplier<AnnouncerConfig> mergedConfig,
            BroadcastOptOutStore optOutStore,
            RandomSource random,
            Notifier notifier) {
        ResolveConnectionMessage engine = new ResolveConnectionMessage(new AtomicSequenceCounter(), random);
        return new CommunicationServices(
                new ResolveJoinMessage(engine, settings::joinPolicies, settings::firstJoinPolicy),
                new ResolveQuitMessage(engine, settings::quitPolicy),
                new ResolveDeathMessage(engine, settings::deathCausePolicies),
                new NextAnnouncement(() -> mergedConfig.get().rotating(), random),
                new BroadcastOptOut(optOutStore, notifier, kernel.events(), Clock.systemUTC()));
    }

    private static List<Listener> listeners(
            CommunicationServices services,
            InfoRegistry registry,
            BukkitInfoSender infoSender,
            CommunicationSettings settings,
            ChatLock chatLock,
            Notifier notifier,
            ChannelBroadcaster channelBroadcaster,
            BroadcastOptOutStore optOutStore,
            Scheduler scheduler,
            ChatMetaSource chatMeta,
            ChatPlaceholderExpander chatPlaceholders,
            UxmChatStepBack chat,
            ServerSwitches switches,
            FirstJoins firstJoins) {
        BooleanSupplier lines = () -> chat.covers(UxmChatStepBack.JOIN_QUIT);
        return List.of(
                new ConnectionMessageListener(
                        services.resolveJoin(),
                        services.resolveQuit(),
                        settings,
                        infoSender,
                        chatMeta,
                        lines,
                        switches,
                        firstJoins,
                        scheduler,
                        CommunicationWiring::probeVanished),
                new DeathMessageListener(services.resolveDeath(), registry, infoSender, settings, lines),
                new AdvancementMessageListener(
                        settings::advancementNotices,
                        channelBroadcaster,
                        optOutStore,
                        CommunicationWiring::probeVanished,
                        scheduler,
                        Locale.ENGLISH,
                        lines),
                new ChatLockListener(chatLock, notifier),
                new ChatFormatListener(
                        settings::chatFormatPolicy,
                        chatMeta,
                        chatPlaceholders,
                        HudText::lineFor,
                        () -> chat.covers(UxmChatStepBack.CHAT_FORMAT)));
    }

    private static boolean probeVanished(Player earner) {
        for (Player other : earner.getServer().getOnlinePlayers()) {
            if (!other.equals(earner) && !other.canSee(earner)) {
                return true;
            }
        }
        return false;
    }

    public record Network(NetworkPresence presence, boolean networked, FirstJoins firstJoins) {

        public Network {
            Objects.requireNonNull(presence, "presence");
            Objects.requireNonNull(firstJoins, "firstJoins");
        }
    }

    public record Wired(
            List<CommandRegistration> commands,
            List<Listener> listeners,
            AnnouncerTask announcer,
            AtomicBoolean running,
            ChatLock chatLock,
            BroadcastOptOutStore optOutStore,
            CommunicationAdminMenu adminMenu,
            Runnable reload) {

        public Wired {
            commands = List.copyOf(commands);
            listeners = List.copyOf(listeners);
            Objects.requireNonNull(announcer, "announcer");
            Objects.requireNonNull(running, "running");
            Objects.requireNonNull(chatLock, "chatLock");
            Objects.requireNonNull(optOutStore, "optOutStore");
            Objects.requireNonNull(adminMenu, "adminMenu");
            Objects.requireNonNull(reload, "reload");
        }

        public void startBackgroundWork() {
            announcer.start();
        }

        public void stop() {
            running.set(false);
            announcer.stop();
        }
    }
}
