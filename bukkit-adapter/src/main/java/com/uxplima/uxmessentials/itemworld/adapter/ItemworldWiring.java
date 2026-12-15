package com.uxplima.uxmessentials.itemworld.adapter;

import java.util.List;
import java.util.Objects;
import java.util.function.Supplier;

import org.bukkit.Material;
import org.bukkit.event.Listener;
import org.bukkit.plugin.Plugin;

import com.uxplima.uxmessentials.itemworld.adapter.inbound.command.ItemworldGroupACommands;
import com.uxplima.uxmessentials.itemworld.adapter.inbound.command.ItemworldGroupBCommands;
import com.uxplima.uxmessentials.itemworld.adapter.inbound.command.ItemworldGuiCommand;
import com.uxplima.uxmessentials.itemworld.adapter.inbound.gui.EntityCountMenu;
import com.uxplima.uxmessentials.itemworld.adapter.inbound.gui.ItemEditView;
import com.uxplima.uxmessentials.itemworld.adapter.inbound.gui.ItemworldHubMenu;
import com.uxplima.uxmessentials.itemworld.adapter.inbound.gui.RecipeGridMenu;
import com.uxplima.uxmessentials.itemworld.adapter.inbound.gui.ShulkerBoxListener;
import com.uxplima.uxmessentials.itemworld.adapter.inbound.gui.ShulkerBoxView;
import com.uxplima.uxmessentials.itemworld.adapter.inbound.listener.PowertoolInteractListener;
import com.uxplima.uxmessentials.itemworld.adapter.inbound.listener.UnlimitedPlacementListener;
import com.uxplima.uxmessentials.itemworld.adapter.outbound.LoggingItemworldAudit;
import com.uxplima.uxmessentials.itemworld.adapter.outbound.OfflineContainers;
import com.uxplima.uxmessentials.itemworld.adapter.outbound.PdcPowertoolStore;
import com.uxplima.uxmessentials.itemworld.adapter.outbound.PowertoolToggleStore;
import com.uxplima.uxmessentials.itemworld.adapter.outbound.StoreItemworldPlaceholders;
import com.uxplima.uxmessentials.itemworld.adapter.outbound.UnlimitedPlacementStore;
import com.uxplima.uxmessentials.itemworld.application.ItemworldConfig;
import com.uxplima.uxmessentials.itemworld.application.PowertoolPolicy;
import com.uxplima.uxmessentials.itemworld.application.PurgePolicy;
import com.uxplima.uxmessentials.itemworld.application.port.ItemworldAudit;
import com.uxplima.uxmessentials.playerstate.adapter.outbound.OfflinePlayerStorage;
import com.uxplima.uxmessentials.shared.adapter.inbound.command.CommandFeedback;
import com.uxplima.uxmessentials.shared.adapter.inbound.command.CommandRegistration;
import com.uxplima.uxmessentials.shared.adapter.inbound.command.NetworkTargets;
import com.uxplima.uxmessentials.shared.adapter.inbound.command.PlayerArgument;
import com.uxplima.uxmessentials.shared.adapter.inbound.gui.GuiLayout;
import com.uxplima.uxmessentials.shared.adapter.inbound.gui.GuiLayouts;
import com.uxplima.uxmessentials.shared.adapter.outbound.log.AuditChannel;
import com.uxplima.uxmessentials.shared.adapter.outbound.papi.ItemworldPlaceholders;
import com.uxplima.uxmessentials.shared.adapter.outbound.skin.HeadTextures;
import com.uxplima.uxmessentials.shared.application.module.KernelPorts;
import com.uxplima.uxmessentials.shared.application.module.ModuleContext;
import com.uxplima.uxmessentials.shared.application.port.NetworkPresence;
import com.uxplima.uxmlib.gui.input.TextInput;
import com.uxplima.uxmlib.menu.Menus;
import com.uxplima.uxmlib.menu.binding.MenuBindings;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class ItemworldWiring {

    private static final int DISPOSAL_ROWS = 6;

    private ItemworldWiring() {}

    public static Wired wire(
            Plugin plugin,
            ModuleContext ctx,
            AuditChannel auditChannel,
            GuiLayouts guiLayouts,
            TextInput textInput,
            Menus menus,
            MenuBindings menuBindings,
            HeadTextures.StoredSkins storedSkins,
            NetworkPresence presence,
            PlayerArgument.Visibility visibility,
            Supplier<OfflinePlayerStorage> offlineStorage) {
        Objects.requireNonNull(plugin, "plugin");
        Objects.requireNonNull(ctx, "ctx");
        Objects.requireNonNull(guiLayouts, "guiLayouts");
        Objects.requireNonNull(textInput, "textInput");
        Objects.requireNonNull(menus, "menus");
        Objects.requireNonNull(menuBindings, "menuBindings");
        Objects.requireNonNull(storedSkins, "storedSkins");
        Objects.requireNonNull(presence, "presence");
        Objects.requireNonNull(visibility, "visibility");
        Objects.requireNonNull(offlineStorage, "offlineStorage");
        KernelPorts kernel = ctx.kernel();
        ItemworldConfig config = ItemworldConfig.from(ctx.config());
        ItemworldAudit audit = new LoggingItemworldAudit(auditChannel.logger(), config);
        GuiLayout disposalLayout = guiLayouts.load("itemworld", "disposal", GuiLayout.storageDefault(DISPOSAL_ROWS));
        HeadTextures heads = new HeadTextures(kernel.playerLookup(), storedSkins, kernel.skins());
        NetworkTargets targets = new NetworkTargets(
                kernel.playerLookup(),
                kernel.scheduler(),
                presence,
                visibility,
                new CommandFeedback(kernel.messages()));
        ItemworldServices services = new ItemworldServices(
                kernel, audit, config, disposalLayout, heads, targets, new OfflineContainers(offlineStorage));

        PowertoolPolicy powertoolPolicy = new PowertoolPolicy();
        PurgePolicy purgePolicy = new PurgePolicy(config);
        PdcPowertoolStore powertoolStore = new PdcPowertoolStore(plugin);
        PowertoolToggleStore powertoolToggles = new PowertoolToggleStore();
        UnlimitedPlacementStore unlimited = new UnlimitedPlacementStore();

        java.nio.file.Path dataFolder = plugin.getDataFolder().toPath();
        ItemworldHubMenu hubView =
                new ItemworldHubMenu(menus, kernel.messages(), kernel.scheduler(), services, purgePolicy);
        hubView.register(menuBindings, dataFolder, kernel.log());
        EntityCountMenu entityCountView = new EntityCountMenu(menus);
        entityCountView.register(menuBindings, dataFolder, kernel.log());
        RecipeGridMenu recipeView = new RecipeGridMenu(menus, kernel.messages(), Material.GRAY_STAINED_GLASS_PANE);
        recipeView.register(menuBindings, dataFolder, kernel.log());
        ItemEditView itemEditView = new ItemEditView(menus, services, textInput);
        itemEditView.register(menuBindings, dataFolder, kernel.log());

        List<CommandRegistration> commands =
                new java.util.ArrayList<>(ItemworldGroupACommands.all(services, recipeView, itemEditView));
        commands.addAll(ItemworldGroupBCommands.all(
                services, powertoolPolicy, purgePolicy, powertoolStore, powertoolToggles, unlimited, entityCountView));
        commands.add(new ItemworldGuiCommand(hubView, kernel.messages(), kernel.messageSink()));

        ShulkerBoxView shulkerView = new ShulkerBoxView(kernel.messages(), kernel.scheduler());
        List<Listener> listeners = List.of(
                new PowertoolInteractListener(powertoolStore, powertoolToggles, config),
                new UnlimitedPlacementListener(unlimited, config),
                new ShulkerBoxListener(shulkerView, config));
        return new Wired(
                List.copyOf(commands),
                listeners,
                hubView,
                shulkerView,
                powertoolStore,
                new StoreItemworldPlaceholders(plugin.getServer(), powertoolStore, powertoolToggles, unlimited));
    }

    public record Wired(
            List<CommandRegistration> commands,
            List<Listener> listeners,
            ItemworldHubMenu hubView,
            ShulkerBoxView shulkerView,
            PdcPowertoolStore powertools,
            ItemworldPlaceholders placeholders) {

        public Wired {
            commands = List.copyOf(commands);
            listeners = List.copyOf(listeners);
            Objects.requireNonNull(hubView, "hubView");
            Objects.requireNonNull(shulkerView, "shulkerView");
            Objects.requireNonNull(powertools, "powertools");
            Objects.requireNonNull(placeholders, "placeholders");
        }
    }
}
