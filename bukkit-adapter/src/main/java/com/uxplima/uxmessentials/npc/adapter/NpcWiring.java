package com.uxplima.uxmessentials.npc.adapter;

import java.time.Clock;
import java.time.Duration;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Supplier;

import org.bukkit.event.Listener;
import org.bukkit.plugin.Plugin;

import com.uxplima.uxmessentials.npc.adapter.inbound.command.NpcCommand;
import com.uxplima.uxmessentials.npc.adapter.inbound.command.NpcSkinByName;
import com.uxplima.uxmessentials.npc.adapter.inbound.gui.NpcEditorSubLayouts;
import com.uxplima.uxmessentials.npc.adapter.inbound.gui.NpcEditorView;
import com.uxplima.uxmessentials.npc.adapter.inbound.gui.NpcListMenu;
import com.uxplima.uxmessentials.npc.adapter.inbound.listener.NpcInteractionListener;
import com.uxplima.uxmessentials.npc.adapter.inbound.listener.NpcLifecycleListener;
import com.uxplima.uxmessentials.npc.adapter.outbound.CompositeSkinService;
import com.uxplima.uxmessentials.npc.adapter.outbound.EquipmentPayloads;
import com.uxplima.uxmessentials.npc.adapter.outbound.NpcRenderer;
import com.uxplima.uxmessentials.npc.adapter.outbound.NpcViewSpawner;
import com.uxplima.uxmessentials.npc.adapter.outbound.RepositoryNpcPlaceholders;
import com.uxplima.uxmessentials.npc.application.AddNpcAction;
import com.uxplima.uxmessentials.npc.application.CenterNpc;
import com.uxplima.uxmessentials.npc.application.ClearNpcActions;
import com.uxplima.uxmessentials.npc.application.CopyNpc;
import com.uxplima.uxmessentials.npc.application.CreateNpc;
import com.uxplima.uxmessentials.npc.application.DeleteNpc;
import com.uxplima.uxmessentials.npc.application.DescribeNpc;
import com.uxplima.uxmessentials.npc.application.FixNpc;
import com.uxplima.uxmessentials.npc.application.InsertNpcAction;
import com.uxplima.uxmessentials.npc.application.ListNpcActions;
import com.uxplima.uxmessentials.npc.application.ListNpcEquipment;
import com.uxplima.uxmessentials.npc.application.ListNpcTypeData;
import com.uxplima.uxmessentials.npc.application.ListNpcs;
import com.uxplima.uxmessentials.npc.application.MoveNpc;
import com.uxplima.uxmessentials.npc.application.MoveNpcAction;
import com.uxplima.uxmessentials.npc.application.MoveNpcTo;
import com.uxplima.uxmessentials.npc.application.NearbyNpcs;
import com.uxplima.uxmessentials.npc.application.NpcQuota;
import com.uxplima.uxmessentials.npc.application.NpcSettings;
import com.uxplima.uxmessentials.npc.application.RemoveNpcAction;
import com.uxplima.uxmessentials.npc.application.ScopedNpcView;
import com.uxplima.uxmessentials.npc.application.SetNpcAction;
import com.uxplima.uxmessentials.npc.application.SetNpcClickCommand;
import com.uxplima.uxmessentials.npc.application.SetNpcCollidable;
import com.uxplima.uxmessentials.npc.application.SetNpcDisplayName;
import com.uxplima.uxmessentials.npc.application.SetNpcEntityType;
import com.uxplima.uxmessentials.npc.application.SetNpcEquipment;
import com.uxplima.uxmessentials.npc.application.SetNpcGlowing;
import com.uxplima.uxmessentials.npc.application.SetNpcInteractionCooldown;
import com.uxplima.uxmessentials.npc.application.SetNpcLookAtPlayer;
import com.uxplima.uxmessentials.npc.application.SetNpcMirrorSkin;
import com.uxplima.uxmessentials.npc.application.SetNpcPose;
import com.uxplima.uxmessentials.npc.application.SetNpcRange;
import com.uxplima.uxmessentials.npc.application.SetNpcScale;
import com.uxplima.uxmessentials.npc.application.SetNpcScope;
import com.uxplima.uxmessentials.npc.application.SetNpcShowInTab;
import com.uxplima.uxmessentials.npc.application.SetNpcSkin;
import com.uxplima.uxmessentials.npc.application.SetNpcSkinSlim;
import com.uxplima.uxmessentials.npc.application.SetNpcState;
import com.uxplima.uxmessentials.npc.application.SetNpcTypeData;
import com.uxplima.uxmessentials.npc.application.TeleportToNpc;
import com.uxplima.uxmessentials.npc.application.port.NpcRepository;
import com.uxplima.uxmessentials.npc.application.port.NpcView;
import com.uxplima.uxmessentials.npc.application.port.SkinService;
import com.uxplima.uxmessentials.npc.domain.Npc;
import com.uxplima.uxmessentials.npc.domain.NpcMessageKey;
import com.uxplima.uxmessentials.persistence.npc.NpcRepositories;
import com.uxplima.uxmessentials.persistence.runtime.Persistence;
import com.uxplima.uxmessentials.shared.adapter.inbound.command.CommandRegistration;
import com.uxplima.uxmessentials.shared.adapter.inbound.gui.GuiLayouts;
import com.uxplima.uxmessentials.shared.adapter.inbound.gui.GuiText;
import com.uxplima.uxmessentials.shared.adapter.inbound.gui.ManagementGuiEntry;
import com.uxplima.uxmessentials.shared.adapter.inbound.gui.ManagementGuiRegistry;
import com.uxplima.uxmessentials.shared.adapter.outbound.EngineLog;
import com.uxplima.uxmessentials.shared.adapter.outbound.action.BlockedCommands;
import com.uxplima.uxmessentials.shared.adapter.outbound.action.BukkitClickActionRunner;
import com.uxplima.uxmessentials.shared.adapter.outbound.action.BukkitClickCommandRunner;
import com.uxplima.uxmessentials.shared.adapter.outbound.action.BukkitServerConnector;
import com.uxplima.uxmessentials.shared.adapter.outbound.action.ClickActionRunner;
import com.uxplima.uxmessentials.shared.adapter.outbound.action.ClickCommandRunner;
import com.uxplima.uxmessentials.shared.adapter.outbound.action.FilteredClickCommandRunner;
import com.uxplima.uxmessentials.shared.adapter.outbound.bus.NetworkConfig;
import com.uxplima.uxmessentials.shared.adapter.outbound.papi.NpcPlaceholders;
import com.uxplima.uxmessentials.shared.adapter.outbound.skin.HttpClientFetcher;
import com.uxplima.uxmessentials.shared.adapter.outbound.skin.MineSkinService;
import com.uxplima.uxmessentials.shared.adapter.outbound.teleport.BukkitDirectTeleporter;
import com.uxplima.uxmessentials.shared.application.message.Notifier;
import com.uxplima.uxmessentials.shared.application.module.KernelPorts;
import com.uxplima.uxmessentials.shared.application.module.ModuleContext;
import com.uxplima.uxmessentials.shared.application.permission.ContentPermissions;
import com.uxplima.uxmessentials.shared.application.port.ClickActionEconomy;
import com.uxplima.uxmessentials.shared.domain.LocalServer;
import com.uxplima.uxmlib.bedrock.BedrockDetector;
import com.uxplima.uxmlib.gui.input.TextInput;
import com.uxplima.uxmlib.menu.EntityEditorLayout;
import com.uxplima.uxmlib.menu.Menus;
import com.uxplima.uxmlib.menu.binding.MenuBindings;
import com.uxplima.uxmlib.packet.npc.NpcPackets;
import com.uxplima.uxmlib.packet.npc.internal.NmsNpcPackets;
import com.uxplima.uxmlib.pipeline.ChannelResolver;
import com.uxplima.uxmlib.pipeline.PacketSender;
import com.uxplima.uxmlib.scheduler.PaperScheduler;
import com.uxplima.uxmlib.text.style.Theme;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
public final class NpcWiring {

    private static final Duration REFRESH_PERIOD = Duration.ofSeconds(1);
    private static final double RENDER_RANGE = 48.0;

    private NpcWiring() {}

    public static Wired wire(
            Plugin plugin,
            ModuleContext ctx,
            Persistence persistence,
            com.uxplima.uxmessentials.shared.adapter.outbound.bus.Bus bus,
            NetworkConfig network,
            Optional<ClickActionEconomy> economy,
            GuiText guiText,
            Supplier<Theme> theme,
            GuiLayouts guiLayouts,
            TextInput textInput,
            ManagementGuiRegistry guiRegistry,
            Menus menus,
            MenuBindings menuBindings,
            BedrockDetector bedrock) {
        Objects.requireNonNull(plugin, "plugin");
        Objects.requireNonNull(ctx, "ctx");
        Objects.requireNonNull(persistence, "persistence");
        Objects.requireNonNull(bus, "bus");
        Objects.requireNonNull(economy, "economy");
        Objects.requireNonNull(guiText, "guiText");
        Objects.requireNonNull(guiLayouts, "guiLayouts");
        Objects.requireNonNull(textInput, "textInput");
        Objects.requireNonNull(guiRegistry, "guiRegistry");
        Objects.requireNonNull(menus, "menus");
        Objects.requireNonNull(menuBindings, "menuBindings");
        KernelPorts kernel = ctx.kernel();
        NpcSettings settings = new NpcSettings(ctx.config());
        com.uxplima.uxmessentials.persistence.npc.CachedNpcRepository cached =
                NpcRepositories.cachedConcrete(persistence);
        NpcRepository repository =
                com.uxplima.uxmessentials.shared.adapter.outbound.bus.NpcSync.repository(cached, bus.publisher());
        NpcPackets packets = new NmsNpcPackets(new PacketSender(new ChannelResolver()));
        NpcViewSpawner spawner = new NpcViewSpawner(packets, kernel.log());
        NpcRenderer renderer =
                new NpcRenderer(packets, spawner, kernel.scheduler(), RENDER_RANGE, settings.lookRange());
        LocalServer local = network.localServer();
        NpcView view = new ScopedNpcView(renderer, local);
        bus.registry()
                .register(com.uxplima.uxmessentials.shared.adapter.outbound.bus.NpcSync.listener(
                        cached, view, kernel.scheduler()));
        bus.registry()
                .registerResync(com.uxplima.uxmessentials.shared.adapter.outbound.bus.NpcSync.resync(cached, view));
        Notifier notifier = new Notifier(kernel.messages(), kernel.messageSink());
        NpcQuota quota = new NpcQuota(kernel.permissions(), settings.defaultLimit());
        NpcServices services = assemble(kernel, repository, view, notifier, quota, local);
        MineSkinService mineSkins = new MineSkinService(
                kernel.scheduler(),
                kernel.log(),
                new HttpClientFetcher(kernel.log(), MineSkinService.GENERATE_TIMEOUT),
                settings.mineSkinApiKey());
        SkinService skinService = new CompositeSkinService(kernel.skins(), mineSkins);
        NpcSkinByName skinByName =
                new NpcSkinByName(skinService, services.skin(), repository, notifier, kernel.scheduler());
        NpcListMenu listMenu = buildGui(
                plugin, kernel, repository, services, skinByName, guiText, guiLayouts, textInput, theme, menus);
        listMenu.register(menuBindings, plugin.getDataFolder().toPath(), kernel.log());
        guiRegistry.register(new ManagementGuiEntry(
                "npc",
                NpcMessageKey.NPC_GUI_LIST_TITLE,
                org.bukkit.Material.PLAYER_HEAD,
                ContentPermissions.NPC_GUI,
                listMenu::open));
        java.util.function.Supplier<List<String>> npcNames =
                () -> repository.all().stream().map(npc -> npc.name().value()).toList();
        List<CommandRegistration> commands = List.of(new NpcCommand(
                services,
                npcNames,
                skinByName,
                kernel.messages(),
                listMenu,
                kernel.scheduler(),
                kernel.playerLookup()));
        ClickCommandRunner commandRunner = new FilteredClickCommandRunner(
                new BukkitClickCommandRunner(), BlockedCommands.of(settings.blockedCommands()), kernel.log());
        BukkitServerConnector connector = new BukkitServerConnector(plugin, kernel.log());
        ClickActionRunner actionRunner = new BukkitClickActionRunner(
                commandRunner,
                connector,
                kernel.scheduler(),
                kernel.permissions(),
                economy,
                kernel.messages(),
                NpcMessageKey.NPC_ACTION_COST_DENIED,
                EquipmentPayloads::resolve,
                kernel.log(),
                bedrock);
        NpcInteractionListener interaction = new NpcInteractionListener(
                renderer,
                repository,
                commandRunner,
                actionRunner,
                kernel.scheduler(),
                kernel.log(),
                settings.clickCooldown(),
                bedrock);
        List<Listener> listeners = List.of(new NpcLifecycleListener(renderer), interaction);
        AutoCloseable refreshTask = kernel.scheduler().repeatGlobal(renderer::refresh, REFRESH_PERIOD, REFRESH_PERIOD);
        Duration lookPeriod = settings.lookPeriod();
        AutoCloseable lookTask = kernel.scheduler().repeatGlobal(renderer::lookTick, lookPeriod, lookPeriod);
        return new Wired(
                commands,
                listeners,
                renderer,
                view,
                repository,
                services,
                connector,
                refreshTask,
                lookTask,
                new RepositoryNpcPlaceholders(repository, quota));
    }

    private static final List<Integer> EDITOR_PROPERTY_SLOTS =
            List.of(10, 11, 12, 13, 14, 15, 16, 19, 20, 21, 22, 23, 24, 25, 28, 29, 30, 31, 32);

    private static NpcListMenu buildGui(
            Plugin plugin,
            KernelPorts kernel,
            NpcRepository repository,
            NpcServices services,
            NpcSkinByName skinByName,
            GuiText guiText,
            GuiLayouts guiLayouts,
            TextInput textInput,
            Supplier<Theme> theme,
            Menus menus) {
        NpcEditorSubLayouts subLayouts =
                NpcEditorSubLayouts.load(plugin.getDataFolder().toPath(), "npc", "npc-editor", kernel.log());
        EntityEditorLayout editorLayout = guiLayouts.loadEntityEditor("npc", "npc-editor", editorCodeDefault());
        com.uxplima.uxmlib.menu.property.colour.ColourPickerLayout colourPicker =
                com.uxplima.uxmlib.menu.property.colour.ColourPickerLayout.load(
                        plugin.getDataFolder().toPath(), EngineLog.of(kernel.log()));
        NpcListMenu[] listHolder = new NpcListMenu[1];
        NpcEditorView editor = new NpcEditorView(
                menus,
                guiText,
                theme,
                new PaperScheduler(plugin),
                repository,
                services,
                skinByName,
                textInput,
                kernel.messages(),
                editorLayout,
                subLayouts,
                colourPicker,
                (player, viewer) -> listHolder[0].open(player, viewer));
        NpcListMenu listMenu = new NpcListMenu(menus, kernel.scheduler(), repository, services, textInput, editor);
        listHolder[0] = listMenu;
        return listMenu;
    }

    private static EntityEditorLayout editorCodeDefault() {
        return new EntityEditorLayout(
                6,
                EDITOR_PROPERTY_SLOTS,
                49,
                java.util.OptionalInt.of(53),
                org.bukkit.Material.FEATHER,
                org.bukkit.Material.BARRIER,
                org.bukkit.Material.GRAY_STAINED_GLASS_PANE);
    }

    private static NpcServices assemble(
            KernelPorts kernel,
            NpcRepository repository,
            NpcView renderer,
            Notifier notifier,
            NpcQuota quota,
            LocalServer local) {
        Clock clock = Clock.systemUTC();
        return new NpcServices(
                new CreateNpc(repository, renderer, notifier, kernel.events(), clock, quota),
                new DeleteNpc(repository, renderer, notifier, kernel.events()),
                new ListNpcs(repository, notifier),
                new NearbyNpcs(repository, notifier),
                new DescribeNpc(repository, notifier),
                new TeleportToNpc(repository, new BukkitDirectTeleporter(kernel.scheduler(), kernel.log()), notifier),
                new MoveNpc(repository, renderer, notifier, kernel.events()),
                new CopyNpc(repository, renderer, notifier, kernel.events(), clock),
                new CenterNpc(repository, renderer, notifier, kernel.events()),
                new FixNpc(repository, renderer, notifier),
                new SetNpcSkin(repository, renderer, notifier),
                new SetNpcEntityType(repository, renderer, notifier),
                new SetNpcClickCommand(repository, notifier),
                new SetNpcLookAtPlayer(repository, renderer, notifier),
                new SetNpcEquipment(repository, renderer, notifier),
                new ListNpcEquipment(repository, notifier),
                new SetNpcGlowing(repository, renderer, notifier),
                new SetNpcPose(repository, renderer, notifier),
                new SetNpcScale(repository, renderer, notifier),
                new AddNpcAction(repository, notifier),
                new ListNpcActions(repository, notifier),
                new RemoveNpcAction(repository, notifier),
                new ClearNpcActions(repository, notifier),
                new InsertNpcAction(repository, notifier),
                new SetNpcAction(repository, notifier),
                new MoveNpcAction(repository, notifier),
                new SetNpcTypeData(repository, renderer, notifier),
                new ListNpcTypeData(repository, notifier),
                new MoveNpcTo(repository, renderer, notifier, kernel.events()),
                new SetNpcDisplayName(repository, renderer, notifier),
                new SetNpcInteractionCooldown(repository, notifier),
                new SetNpcMirrorSkin(repository, renderer, notifier),
                new SetNpcCollidable(repository, renderer, notifier),
                new SetNpcShowInTab(repository, renderer, notifier),
                new SetNpcRange(repository, renderer, notifier),
                new SetNpcState(repository, renderer, notifier),
                new SetNpcSkinSlim(repository, renderer, notifier),
                new SetNpcScope(repository, renderer, notifier, kernel.events(), local));
    }

    public record Wired(
            List<CommandRegistration> commands,
            List<Listener> listeners,
            NpcRenderer renderer,
            NpcView view,
            NpcRepository repository,
            NpcServices services,
            BukkitServerConnector connector,
            AutoCloseable refreshTask,
            AutoCloseable lookTask,
            NpcPlaceholders placeholders) {

        public Wired {
            commands = List.copyOf(commands);
            listeners = List.copyOf(listeners);
            Objects.requireNonNull(renderer, "renderer");
            Objects.requireNonNull(view, "view");
            Objects.requireNonNull(repository, "repository");
            Objects.requireNonNull(services, "services");
            Objects.requireNonNull(connector, "connector");
            Objects.requireNonNull(refreshTask, "refreshTask");
            Objects.requireNonNull(lookTask, "lookTask");
            Objects.requireNonNull(placeholders, "placeholders");
        }

        public void spawnStored() {
            for (Npc npc : repository.all()) {
                view.render(npc);
            }
        }

        public void stop() {
            closeQuietly(refreshTask);
            closeQuietly(lookTask);
            connector.close();
            renderer.despawnAll();
        }

        private static void closeQuietly(@Nullable AutoCloseable task) {
            if (task == null) {
                return;
            }
            try {
                task.close();
            } catch (Exception cancellation) {
                // ignored
            }
        }
    }
}
