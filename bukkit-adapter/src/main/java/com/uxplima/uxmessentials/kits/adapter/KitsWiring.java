package com.uxplima.uxmessentials.kits.adapter;

import java.nio.file.Path;
import java.time.Clock;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import org.bukkit.Material;
import org.bukkit.event.Listener;
import org.bukkit.plugin.Plugin;

import com.uxplima.uxmessentials.kits.adapter.inbound.command.KitCommands;
import com.uxplima.uxmessentials.kits.adapter.inbound.gui.KitBrowseMenu;
import com.uxplima.uxmessentials.kits.adapter.inbound.gui.KitCategoryManagerMenu;
import com.uxplima.uxmessentials.kits.adapter.inbound.gui.KitCategoryParentSelectorMenu;
import com.uxplima.uxmessentials.kits.adapter.inbound.gui.KitCategorySelectorMenu;
import com.uxplima.uxmessentials.kits.adapter.inbound.gui.KitCategorySettingsView;
import com.uxplima.uxmessentials.kits.adapter.inbound.gui.KitCreatePrompt;
import com.uxplima.uxmessentials.kits.adapter.inbound.gui.KitEditorListener;
import com.uxplima.uxmessentials.kits.adapter.inbound.gui.KitEditorView;
import com.uxplima.uxmessentials.kits.adapter.inbound.gui.KitManagerMenu;
import com.uxplima.uxmessentials.kits.adapter.inbound.gui.KitPreviewListener;
import com.uxplima.uxmessentials.kits.adapter.inbound.gui.KitPreviewView;
import com.uxplima.uxmessentials.kits.adapter.inbound.gui.KitSettingsView;
import com.uxplima.uxmessentials.kits.adapter.inbound.listener.KitsJoinListener;
import com.uxplima.uxmessentials.kits.adapter.inbound.listener.LocalKitClaimsListener;
import com.uxplima.uxmessentials.kits.adapter.outbound.BukkitKitActionRunner;
import com.uxplima.uxmessentials.kits.adapter.outbound.BukkitKitGranter;
import com.uxplima.uxmessentials.kits.adapter.outbound.ConfigurateKitCategoryRepository;
import com.uxplima.uxmessentials.kits.adapter.outbound.ConfigurateKitRepository;
import com.uxplima.uxmessentials.kits.adapter.outbound.FileKitStockStore;
import com.uxplima.uxmessentials.kits.adapter.outbound.PapiRequirementEvaluator;
import com.uxplima.uxmessentials.kits.adapter.outbound.PdcKitClaims;
import com.uxplima.uxmessentials.kits.adapter.outbound.PdcKitUnlocks;
import com.uxplima.uxmessentials.kits.application.ClaimKit;
import com.uxplima.uxmessentials.kits.application.CreateKit;
import com.uxplima.uxmessentials.kits.application.DelKit;
import com.uxplima.uxmessentials.kits.application.KitAccess;
import com.uxplima.uxmessentials.kits.application.KitEditor;
import com.uxplima.uxmessentials.kits.application.KitReset;
import com.uxplima.uxmessentials.kits.application.ListKits;
import com.uxplima.uxmessentials.kits.application.LocalKitClaims;
import com.uxplima.uxmessentials.kits.application.NetworkKitClaims;
import com.uxplima.uxmessentials.kits.application.ShowKit;
import com.uxplima.uxmessentials.kits.application.port.KitActionRunner;
import com.uxplima.uxmessentials.kits.application.port.KitCategoryRepository;
import com.uxplima.uxmessentials.kits.application.port.KitClaimStore;
import com.uxplima.uxmessentials.kits.application.port.KitEconomy;
import com.uxplima.uxmessentials.kits.application.port.KitGranter;
import com.uxplima.uxmessentials.kits.application.port.KitRepository;
import com.uxplima.uxmessentials.kits.application.port.KitStockStore;
import com.uxplima.uxmessentials.kits.application.port.KitUnlockStore;
import com.uxplima.uxmessentials.kits.application.port.PendingKitResets;
import com.uxplima.uxmessentials.shared.adapter.inbound.command.CommandRegistration;
import com.uxplima.uxmessentials.shared.adapter.inbound.command.ListDisplayMode;
import com.uxplima.uxmessentials.shared.adapter.inbound.gui.GuiLayout;
import com.uxplima.uxmessentials.shared.adapter.inbound.gui.GuiLayouts;
import com.uxplima.uxmessentials.shared.adapter.inbound.gui.GuiText;
import com.uxplima.uxmessentials.shared.application.FirstJoins;
import com.uxplima.uxmessentials.shared.application.ledger.NetworkClaims;
import com.uxplima.uxmessentials.shared.application.message.Notifier;
import com.uxplima.uxmessentials.shared.application.module.KernelPorts;
import com.uxplima.uxmessentials.shared.application.module.ModuleContext;
import com.uxplima.uxmessentials.shared.application.port.PlayerClaimLedger;
import com.uxplima.uxmlib.bedrock.BedrockDetector;
import com.uxplima.uxmlib.gui.input.TextInput;
import com.uxplima.uxmlib.menu.Menus;
import com.uxplima.uxmlib.menu.binding.MenuBindings;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class KitsWiring {

    private static final String LEGACY_KITS_FILE = "kits.conf";
    private static final String SHOWKIT_DISPLAY_KEY = "showkit-display";

    private KitsWiring() {}

    public static Wired wire(
            Plugin plugin,
            ModuleContext ctx,
            Optional<KitEconomy> economy,
            Optional<NetworkClaims> networkClaims,
            PlayerClaimLedger ledger,
            FirstJoins firstJoins,
            PendingKitResets pendingResets,
            GuiLayouts guiLayouts,
            TextInput textInput,
            Menus menus,
            MenuBindings menuBindings,
            BedrockDetector bedrock) {
        Objects.requireNonNull(plugin, "plugin");
        Objects.requireNonNull(ctx, "ctx");
        Objects.requireNonNull(economy, "economy");
        Objects.requireNonNull(networkClaims, "networkClaims");
        Objects.requireNonNull(ledger, "ledger");
        Objects.requireNonNull(firstJoins, "firstJoins");
        Objects.requireNonNull(pendingResets, "pendingResets");
        Objects.requireNonNull(guiLayouts, "guiLayouts");
        Objects.requireNonNull(textInput, "textInput");
        Objects.requireNonNull(menus, "menus");
        Objects.requireNonNull(menuBindings, "menuBindings");
        KernelPorts kernel = ctx.kernel();
        Path dataFolder = plugin.getDataFolder().toPath();
        Path kitsDir = dataFolder.resolve("modules").resolve("kits").resolve("kits");
        Path legacy = dataFolder.resolve(LEGACY_KITS_FILE);
        KitRepository repository = ConfigurateKitRepository.load(kitsDir, legacy, kernel.log());
        Path categoriesDir = dataFolder.resolve("modules").resolve("kits").resolve("categories");
        KitCategoryRepository categoryRepository = ConfigurateKitCategoryRepository.load(categoriesDir, kernel.log());
        Optional<LocalKitClaims> localClaims = networkClaims.isPresent()
                ? Optional.empty()
                : Optional.of(new LocalKitClaims(
                        new PdcKitClaims(plugin),
                        ledger,
                        pendingResets,
                        kernel.playerLookup(),
                        kernel.scheduler(),
                        kernel.log()));
        KitClaimStore claims =
                networkClaims.<KitClaimStore>map(NetworkKitClaims::new).orElseGet(localClaims::orElseThrow);
        KitUnlockStore unlocks = new PdcKitUnlocks(plugin);
        KitGranter granter = new BukkitKitGranter(kernel.log());
        KitActionRunner actionRunner = new BukkitKitActionRunner(kernel.scheduler(), kernel.log(), bedrock);
        Notifier notifier = new Notifier(kernel.messages(), kernel.messageSink());
        GuiLayout menuLayout = guiLayouts.load("kits", "kits-menu", GuiLayout.paginatedDefault(Material.CHEST));
        GuiLayout previewLayout = guiLayouts.load(
                "kits",
                "kits-preview",
                new GuiLayout(6, Material.GRAY_STAINED_GLASS_PANE, Material.ARROW, 0, 1, List.of()));

        GuiText guiText = new GuiText(kernel.messages());
        KitEditor kitEditor = new KitEditor(repository, notifier);
        DelKit delKit = new DelKit(repository, notifier);
        KitEditorView kitEditorView = new KitEditorView(kernel.messages(), kitEditor, kernel.scheduler());
        KitManagerMenu[] managerHolder = new KitManagerMenu[1];
        KitSettingsView settingsView = new KitSettingsView(
                menus,
                guiText,
                kernel.messages(),
                textInput,
                kitEditor,
                delKit,
                kitEditorView,
                (player, viewer) -> managerHolder[0].open(player, viewer));
        settingsView.register(menuBindings, dataFolder, kernel.log());
        KitCategoryManagerMenu categoryManagerView =
                new KitCategoryManagerMenu(menus, kernel.messages(), kernel.scheduler(), categoryRepository, textInput);
        categoryManagerView.register(menuBindings, dataFolder, kernel.log());
        KitCategorySettingsView categorySettingsView = new KitCategorySettingsView(
                menus,
                guiText,
                kernel.messages(),
                textInput,
                categoryRepository,
                (player, viewer) -> categoryManagerView.open(player, viewer));
        categorySettingsView.register(menuBindings, dataFolder, kernel.log());
        KitCategoryParentSelectorMenu categoryParentSelectorView = new KitCategoryParentSelectorMenu(
                menus, kernel.messages(), kernel.scheduler(), categoryRepository, categorySettingsView);
        categoryParentSelectorView.register(menuBindings, dataFolder, kernel.log());
        categorySettingsView.bind(categoryParentSelectorView);
        categoryManagerView.bind(categorySettingsView, (player, viewer) -> managerHolder[0].open(player, viewer));
        KitCreatePrompt createPrompt = new KitCreatePrompt(
                kernel.messages(), textInput, new CreateKit(repository, notifier), repository, settingsView);
        KitManagerMenu kitManager = new KitManagerMenu(
                menus,
                kernel.scheduler(),
                repository,
                kernel.messages(),
                settingsView,
                categoryManagerView,
                createPrompt.boundTo((player, viewer) -> managerHolder[0].open(player, viewer)));
        managerHolder[0] = kitManager;
        kitManager.register(menuBindings, dataFolder, kernel.log());
        KitCategorySelectorMenu categorySelectorView = new KitCategorySelectorMenu(
                menus, kernel.messages(), kernel.scheduler(), categoryRepository, kitEditor, settingsView);
        categorySelectorView.register(menuBindings, dataFolder, kernel.log());
        settingsView.bind(categorySelectorView);

        Optional<com.uxplima.uxmessentials.kits.application.port.RequirementEvaluator> requirements =
                PapiRequirementEvaluator.isPresent() ? Optional.of(new PapiRequirementEvaluator()) : Optional.empty();
        Path stockFile = dataFolder.resolve("modules").resolve("kits").resolve("stock.properties");
        KitStockStore stockStore = new FileKitStockStore(kernel.scheduler(), kernel.log(), stockFile);
        KitAccess access = new KitAccess(
                kernel.permissions(),
                kernel.cooldowns(),
                claims,
                economy,
                requirements,
                Optional.of(stockStore),
                Optional.of(unlocks));
        KitServices services = assemble(
                kernel,
                repository,
                categoryRepository,
                access,
                claims,
                granter,
                actionRunner,
                notifier,
                economy,
                kitEditor,
                delKit,
                kitEditorView,
                menuLayout,
                previewLayout,
                kitManager,
                categoryManagerView,
                categorySettingsView,
                categorySelectorView,
                categoryParentSelectorView,
                menus,
                menuBindings,
                dataFolder);

        List<CommandRegistration> commands = KitCommands.all(
                services,
                kernel.messages(),
                () -> ListDisplayMode.from(ctx.config()),
                () -> ListDisplayMode.from(ctx.config(), SHOWKIT_DISPLAY_KEY),
                kernel.scheduler());

        List<Listener> listeners = new ArrayList<>(List.of(
                new KitPreviewListener(),
                new KitEditorListener(services.kitEditorView()),
                new KitsJoinListener(
                        new com.uxplima.uxmessentials.kits.application.GrantFirstJoinKits(
                                repository, granter, access, kernel.log()),
                        firstJoins)));
        localClaims.ifPresent(local -> {
            LocalKitClaimsListener listener = new LocalKitClaimsListener(local);
            listeners.add(listener);
            listener.adoptOnline(plugin.getServer().getOnlinePlayers());
        });

        return new Wired(
                commands,
                listeners,
                services.kitEditorView(),
                repository,
                access,
                services.listKits(),
                services.kitMenu(),
                () -> {},
                granter,
                services.claimKit(),
                localClaims);
    }

    private static KitServices assemble(
            KernelPorts kernel,
            KitRepository repository,
            KitCategoryRepository categoryRepository,
            KitAccess access,
            KitClaimStore claims,
            KitGranter granter,
            KitActionRunner actionRunner,
            Notifier notifier,
            Optional<KitEconomy> economy,
            KitEditor kitEditor,
            DelKit delKit,
            KitEditorView kitEditorView,
            GuiLayout menuLayout,
            GuiLayout previewLayout,
            KitManagerMenu kitManager,
            KitCategoryManagerMenu categoryManagerView,
            KitCategorySettingsView categorySettingsView,
            KitCategorySelectorMenu categorySelectorView,
            KitCategoryParentSelectorMenu categoryParentSelectorView,
            Menus menus,
            MenuBindings menuBindings,
            Path dataFolder) {
        Clock clock = Clock.system(ZoneId.systemDefault());
        ClaimKit claimKit = new ClaimKit(
                repository,
                access,
                granter,
                notifier,
                kernel.events(),
                clock,
                economy,
                Optional.of(actionRunner),
                kernel.gate(),
                kernel.log());
        KitPreviewView kitPreview = new KitPreviewView(kernel.messages(), kernel.scheduler(), previewLayout);
        KitBrowseMenu kitMenu = new KitBrowseMenu(
                menus,
                kernel.scheduler(),
                claimKit,
                notifier,
                categoryRepository,
                access,
                kitPreview,
                kernel.messages(),
                menuLayout,
                clock);
        kitMenu.register(menuBindings, dataFolder, kernel.log());
        return new KitServices(
                claimKit,
                new ListKits(repository, kernel.permissions(), claims, notifier),
                new ShowKit(repository, notifier),
                new CreateKit(repository, notifier),
                delKit,
                kitEditor,
                new KitReset(repository, claims, notifier),
                kitMenu,
                kitPreview,
                kitEditorView,
                kitManager,
                kernel.playerLookup(),
                categoryManagerView,
                categorySettingsView,
                categorySelectorView,
                categoryParentSelectorView);
    }

    public record Wired(
            List<CommandRegistration> commands,
            List<Listener> listeners,
            KitEditorView kitEditorView,
            KitRepository repository,
            KitAccess access,
            ListKits listKits,
            KitBrowseMenu kitMenu,
            Runnable stopAction,
            KitGranter granter,
            ClaimKit claimKit,
            Optional<LocalKitClaims> localClaims) {

        public Wired {
            commands = List.copyOf(commands);
            listeners = List.copyOf(listeners);
            Objects.requireNonNull(kitEditorView, "kitEditorView");
            Objects.requireNonNull(repository, "repository");
            Objects.requireNonNull(access, "access");
            Objects.requireNonNull(listKits, "listKits");
            Objects.requireNonNull(kitMenu, "kitMenu");
            Objects.requireNonNull(stopAction, "stopAction");
            Objects.requireNonNull(granter, "granter");
            Objects.requireNonNull(claimKit, "claimKit");
            Objects.requireNonNull(localClaims, "localClaims");
        }

        public void stop() {
            kitEditorView.flushAll();
            stopAction.run();
        }
    }
}
