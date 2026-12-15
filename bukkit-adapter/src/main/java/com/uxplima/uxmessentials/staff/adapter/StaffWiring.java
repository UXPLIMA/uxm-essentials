package com.uxplima.uxmessentials.staff.adapter;

import java.time.Clock;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.Listener;
import org.bukkit.plugin.Plugin;

import com.uxplima.uxmessentials.messaging.application.port.StaffAudience;
import com.uxplima.uxmessentials.moderation.application.Freeze;
import com.uxplima.uxmessentials.moderation.application.port.Sanctions;
import com.uxplima.uxmessentials.persistence.runtime.Persistence;
import com.uxplima.uxmessentials.persistence.runtime.PersistenceException;
import com.uxplima.uxmessentials.persistence.staff.StaffLoadoutAdoption;
import com.uxplima.uxmessentials.persistence.staff.StaffStores;
import com.uxplima.uxmessentials.playerstate.application.OpenContainer;
import com.uxplima.uxmessentials.shared.adapter.inbound.command.CommandRegistration;
import com.uxplima.uxmessentials.shared.adapter.inbound.gui.ManagementGuiEntry;
import com.uxplima.uxmessentials.shared.adapter.inbound.gui.ManagementGuiRegistry;
import com.uxplima.uxmessentials.shared.adapter.outbound.bus.Bus;
import com.uxplima.uxmessentials.shared.adapter.outbound.bus.StaffActions;
import com.uxplima.uxmessentials.shared.adapter.outbound.event.InProcessDomainEventPublisher;
import com.uxplima.uxmessentials.shared.adapter.outbound.lookup.VisibleNetwork;
import com.uxplima.uxmessentials.shared.application.message.Notifier;
import com.uxplima.uxmessentials.shared.application.module.KernelPorts;
import com.uxplima.uxmessentials.shared.application.module.ModuleContext;
import com.uxplima.uxmessentials.shared.application.permission.EnforcementPermissions;
import com.uxplima.uxmessentials.shared.domain.DomainEvent;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.staff.adapter.inbound.command.StaffChatCommand;
import com.uxplima.uxmessentials.staff.adapter.inbound.command.StaffListCommand;
import com.uxplima.uxmessentials.staff.adapter.inbound.command.StaffModeCommand;
import com.uxplima.uxmessentials.staff.adapter.inbound.gui.StaffExamineMenu;
import com.uxplima.uxmessentials.staff.adapter.inbound.gui.StaffPlayerMenu;
import com.uxplima.uxmessentials.staff.adapter.inbound.listener.StaffGadgetActions;
import com.uxplima.uxmessentials.staff.adapter.inbound.listener.StaffJoinListener;
import com.uxplima.uxmessentials.staff.adapter.inbound.listener.StaffModeListener;
import com.uxplima.uxmessentials.staff.adapter.outbound.BukkitStaffLoadoutCapture;
import com.uxplima.uxmessentials.staff.adapter.outbound.BusStaffChatNetwork;
import com.uxplima.uxmessentials.staff.adapter.outbound.MessagingStaffChannel;
import com.uxplima.uxmessentials.staff.adapter.outbound.ModerationStaffFreeze;
import com.uxplima.uxmessentials.staff.adapter.outbound.PlayerstateStaffInspector;
import com.uxplima.uxmessentials.staff.adapter.outbound.StaffFollowService;
import com.uxplima.uxmessentials.staff.adapter.outbound.StaffModeStoreImpl;
import com.uxplima.uxmessentials.staff.adapter.outbound.TeleportStaffTeleport;
import com.uxplima.uxmessentials.staff.adapter.outbound.VanishStaffVanish;
import com.uxplima.uxmessentials.staff.application.EnterStaffMode;
import com.uxplima.uxmessentials.staff.application.ExitStaffMode;
import com.uxplima.uxmessentials.staff.application.RecoverStaffLoadout;
import com.uxplima.uxmessentials.staff.application.SendStaffChat;
import com.uxplima.uxmessentials.staff.application.port.StaffLoadoutRepository;
import com.uxplima.uxmessentials.staff.domain.StaffMessageKey;
import com.uxplima.uxmessentials.teleport.application.CrossServerStaffTeleport;
import com.uxplima.uxmessentials.teleport.application.TeleportEngine;
import com.uxplima.uxmessentials.vanish.application.ToggleVanish;
import com.uxplima.uxmlib.menu.Menus;
import com.uxplima.uxmlib.menu.binding.MenuBindings;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
public final class StaffWiring {

    private static final String STAFF_LIST_PERMISSION = EnforcementPermissions.STAFF_LIST;

    private StaffWiring() {}

    public static Wired wire(
            Plugin plugin,
            ModuleContext ctx,
            Persistence persistence,
            Bus bus,
            StaffSeams seams,
            InProcessDomainEventPublisher events,
            ManagementGuiRegistry guiRegistry,
            Menus menus,
            MenuBindings menuBindings,
            VisibleNetwork network) {
        Objects.requireNonNull(plugin, "plugin");
        Objects.requireNonNull(network, "network");
        Objects.requireNonNull(ctx, "ctx");
        Objects.requireNonNull(persistence, "persistence");
        Objects.requireNonNull(bus, "bus");
        Objects.requireNonNull(seams, "seams");
        Objects.requireNonNull(events, "events");
        Objects.requireNonNull(guiRegistry, "guiRegistry");
        Objects.requireNonNull(menus, "menus");
        Objects.requireNonNull(menuBindings, "menuBindings");
        KernelPorts kernel = ctx.kernel();
        String serverId = bus.publisher().serverId();
        StaffSettings settings = new StaffSettings(ctx.config(), kernel.log());
        AtomicBoolean running = new AtomicBoolean(true);

        StaffGadgetItems gadgetItems = new StaffGadgetItems(plugin);
        StaffModeStoreImpl store = new StaffModeStoreImpl();
        StaffLoadoutRepository repository = StaffStores.loadouts(persistence, Clock.systemUTC(), serverId);
        AtomicBoolean adopted = new AtomicBoolean(false);
        adoptUnscopedLoadouts(persistence, serverId, kernel, adopted);
        Notifier notifier = new Notifier(kernel.messages(), kernel.messageSink());

        MutableStaffVanish vanish = new MutableStaffVanish();
        MutableStaffInspector inspector = new MutableStaffInspector();
        MutableStaffChannel channel = new MutableStaffChannel();
        MutableStaffFreeze freeze = new MutableStaffFreeze();
        MutableStaffTeleport teleport = new MutableStaffTeleport();
        bindSeams(seams, plugin, kernel, settings, vanish, inspector, channel, freeze, teleport);

        BukkitStaffLoadoutCapture capture = new BukkitStaffLoadoutCapture(settings, gadgetItems, vanish);
        RecoverStaffLoadout recover = new RecoverStaffLoadout(store, repository, capture, vanish, notifier);
        EnterStaffMode enter = new EnterStaffMode(
                store,
                repository,
                capture,
                vanish,
                notifier,
                kernel.events(),
                recover,
                StaffSettings.DEFAULT_MODE,
                settings.vanishOnEnter());
        ExitStaffMode exit = new ExitStaffMode(store, repository, capture, vanish, notifier, kernel.events());
        BusStaffChatNetwork staffChatNetwork = new BusStaffChatNetwork(bus.publisher());
        SendStaffChat staffChat = new SendStaffChat(channel, kernel.events(), staffChatNetwork, kernel.scheduler());
        staffChatNetwork.bind(staffChat);
        bus.registry().register(staffChatNetwork::onFrame);
        StaffServices services = new StaffServices(enter, exit, recover, staffChat, inspector, store);

        StaffFollowService followService = new StaffFollowService(
                plugin.getServer(),
                kernel.scheduler(),
                notifier,
                kernel.log(),
                staffId -> store.activePlayers().contains(staffId),
                settings.followIntervalTicks());
        java.nio.file.Path dataFolder = plugin.getDataFolder().toPath();
        StaffPlayerMenu playerMenu =
                new StaffPlayerMenu(menus, plugin.getServer(), kernel.messages(), kernel.messageSink(), teleport);
        playerMenu.register(menuBindings, dataFolder, kernel.log());
        StaffExamineMenu examineMenu =
                new StaffExamineMenu(menus, plugin.getServer(), kernel.messages(), kernel.messageSink(), inspector);
        examineMenu.register(menuBindings, dataFolder, kernel.log());
        StaffGadgetActions actions = new StaffGadgetActions(
                vanish,
                freeze,
                teleport,
                followService,
                examineMenu,
                playerMenu,
                kernel.scheduler(),
                plugin.getServer(),
                notifier);

        StaffListCommand staffList = new StaffListCommand(
                services,
                kernel.messages(),
                kernel.scheduler(),
                plugin.getServer(),
                kernel.messageSink(),
                playerMenu,
                network);
        guiRegistry.register(new ManagementGuiEntry(
                "staff", StaffMessageKey.STAFF_LIST_TITLE, Material.SHIELD, STAFF_LIST_PERMISSION, staffList::open));
        StaffActions staffActions = new StaffActions(bus.publisher());
        StaffModeCommand staffMode = new StaffModeCommand(
                services,
                kernel.messages(),
                kernel.scheduler(),
                kernel.playerLookup(),
                () -> running.get() && adopted.get(),
                network,
                staffActions);
        bus.registry().register(staffMode.listener());
        List<CommandRegistration> commands =
                List.of(staffMode, new StaffChatCommand(services, kernel.messages()), staffList);
        List<Listener> listeners = List.of(
                new StaffModeListener(services, gadgetItems, followService, actions),
                new StaffJoinListener(services, repository, kernel.scheduler()));

        @Nullable Consumer<DomainEvent> alertSubscriber =
                StaffAlertWiring.subscribe(seams, settings, kernel, events, bus, running::get);
        return new Wired(
                commands, listeners, services, followService, kernel.scheduler(), running, events, alertSubscriber);
    }

    private static void adoptUnscopedLoadouts(
            Persistence persistence, String serverId, KernelPorts kernel, AtomicBoolean adopted) {
        kernel.scheduler().async(() -> {
            try {
                StaffLoadoutAdoption adoption = StaffStores.adoptLoadouts(persistence, serverId);
                if (adoption.moved() > 0) {
                    kernel.log().info("event=staff_loadout_adopted to={} rows={}", serverId, adoption.moved());
                }
                if (!adoption.leftBehind().isEmpty()) {
                    kernel.log()
                            .warn(
                                    "event=staff_loadout_left_unscoped server={} rows={} players={}",
                                    serverId,
                                    adoption.leftBehind().size(),
                                    adoption.leftBehind());
                }
            } catch (PersistenceException failure) {
                kernel.log().error("event=staff_loadout_adopt_failed server=" + serverId, failure);
            } finally {
                adopted.set(true);
            }
        });
    }

    private static void bindSeams(
            StaffSeams seams,
            Plugin plugin,
            KernelPorts kernel,
            StaffSettings settings,
            MutableStaffVanish vanish,
            MutableStaffInspector inspector,
            MutableStaffChannel channel,
            MutableStaffFreeze freeze,
            MutableStaffTeleport teleport) {
        seams.vanish().ifPresent(v -> vanish.bind(new VanishStaffVanish(v.toggleVanish())));
        seams.openContainer().ifPresent(open -> inspector.bind(new PlayerstateStaffInspector(open)));
        seams.staffAudience()
                .ifPresent(audience -> channel.bind(new MessagingStaffChannel(
                        audience, kernel.messages(), kernel.messageSink(), settings.staffChatNode())));
        seams.moderationFreeze().ifPresent(m -> freeze.bind(new ModerationStaffFreeze(m.freeze(), m.sanctions())));
        seams.teleport()
                .ifPresent(t -> teleport.bind(new TeleportStaffTeleport(
                        t.engine(), t.crossServer(), plugin.getServer(), kernel.scheduler())));
    }

    public record StaffSeams(
            Optional<VanishSeam> vanish,
            Optional<OpenContainer> openContainer,
            Optional<StaffAudience> staffAudience,
            Optional<ModerationFreezeSeam> moderationFreeze,
            Optional<TeleportSeam> teleport) {

        public StaffSeams {
            Objects.requireNonNull(vanish, "vanish");
            Objects.requireNonNull(openContainer, "openContainer");
            Objects.requireNonNull(staffAudience, "staffAudience");
            Objects.requireNonNull(moderationFreeze, "moderationFreeze");
            Objects.requireNonNull(teleport, "teleport");
        }

        public static StaffSeams none() {
            return new StaffSeams(
                    Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty());
        }
    }

    public record VanishSeam(ToggleVanish toggleVanish) {
        public VanishSeam {
            Objects.requireNonNull(toggleVanish, "toggleVanish");
        }
    }

    public record ModerationFreezeSeam(Freeze freeze, Sanctions sanctions) {
        public ModerationFreezeSeam {
            Objects.requireNonNull(freeze, "freeze");
            Objects.requireNonNull(sanctions, "sanctions");
        }
    }

    public record TeleportSeam(TeleportEngine engine, CrossServerStaffTeleport crossServer) {
        public TeleportSeam {
            Objects.requireNonNull(engine, "engine");
            Objects.requireNonNull(crossServer, "crossServer");
        }
    }

    public record Wired(
            List<CommandRegistration> commands,
            List<Listener> listeners,
            StaffServices services,
            StaffFollowService followService,
            com.uxplima.uxmessentials.shared.application.port.Scheduler scheduler,
            AtomicBoolean running,
            InProcessDomainEventPublisher eventBus,
            @Nullable Consumer<DomainEvent> alertSubscriber) {

        public Wired {
            commands = List.copyOf(commands);
            listeners = List.copyOf(listeners);
            Objects.requireNonNull(services, "services");
            Objects.requireNonNull(followService, "followService");
            Objects.requireNonNull(scheduler, "scheduler");
            Objects.requireNonNull(running, "running");
            Objects.requireNonNull(eventBus, "eventBus");
        }

        public void stop() {
            running.set(false);
            if (alertSubscriber != null) {
                eventBus.unsubscribe(alertSubscriber);
            }
            for (UUID id : services.store().activePlayers()) {
                Player player = Bukkit.getPlayer(id);
                if (player == null) {
                    continue;
                }
                PlayerRef who = new PlayerRef(player.getUniqueId(), player.getName());
                scheduler.onEntity(who, () -> services.exit().exit(who));
            }
            followService.shutdown();
        }
    }
}
