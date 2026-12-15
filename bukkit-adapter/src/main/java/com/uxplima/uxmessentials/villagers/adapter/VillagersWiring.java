package com.uxplima.uxmessentials.villagers.adapter;

import java.nio.file.Path;
import java.time.Clock;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;

import org.bukkit.Server;
import org.bukkit.entity.Player;
import org.bukkit.event.Listener;

import com.uxplima.uxmessentials.shared.adapter.inbound.command.CommandRegistration;
import com.uxplima.uxmessentials.shared.adapter.inbound.gui.GuiText;
import com.uxplima.uxmessentials.shared.adapter.outbound.papi.VillagersPlaceholders;
import com.uxplima.uxmessentials.shared.application.module.KernelPorts;
import com.uxplima.uxmessentials.shared.application.module.ModuleContext;
import com.uxplima.uxmessentials.shared.application.permission.ContentPermissions;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.villagers.adapter.inbound.command.VillagerCommand;
import com.uxplima.uxmessentials.villagers.adapter.inbound.command.VillagerProtectToggle;
import com.uxplima.uxmessentials.villagers.adapter.inbound.gui.VillagerManagerView;
import com.uxplima.uxmessentials.villagers.adapter.inbound.gui.VillagerManagerWindow;
import com.uxplima.uxmessentials.villagers.adapter.inbound.listener.ClickToTradeListener;
import com.uxplima.uxmessentials.villagers.adapter.inbound.listener.DisableTradesListener;
import com.uxplima.uxmessentials.villagers.adapter.inbound.listener.VillagerBucketListener;
import com.uxplima.uxmessentials.villagers.adapter.inbound.listener.VillagerLeashListener;
import com.uxplima.uxmessentials.villagers.adapter.inbound.listener.VillagerProtectionListener;
import com.uxplima.uxmessentials.villagers.adapter.inbound.listener.VillagerRecipeReapplyListener;
import com.uxplima.uxmessentials.villagers.adapter.inbound.listener.VillagerTradeListener;
import com.uxplima.uxmessentials.villagers.adapter.outbound.FollowVillagersPlaceholders;
import com.uxplima.uxmessentials.villagers.adapter.outbound.PathfinderVillagerMover;
import com.uxplima.uxmessentials.villagers.adapter.outbound.PdcVillagerFlags;
import com.uxplima.uxmessentials.villagers.adapter.outbound.VillagerBucketItem;
import com.uxplima.uxmessentials.villagers.adapter.outbound.VillagerFollowService;
import com.uxplima.uxmessentials.villagers.adapter.outbound.VillagerRecipeStore;
import com.uxplima.uxmessentials.villagers.adapter.outbound.VillagerRestockSweep;
import com.uxplima.uxmessentials.villagers.application.VillagersConfig;
import com.uxplima.uxmessentials.villagers.domain.RestockPolicy;
import com.uxplima.uxmessentials.villagers.domain.VillagerProtectionPolicy;
import com.uxplima.uxmlib.menu.Menus;
import com.uxplima.uxmlib.menu.binding.MenuBindings;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
public final class VillagersWiring {

    private static final String MANAGER_PERMISSION = ContentPermissions.VILLAGERS_MANAGER;
    private static final String TRADE_PERMISSION = ContentPermissions.VILLAGERS_TRADE;
    private static final String PROTECT_PERMISSION = ContentPermissions.VILLAGERS_PROTECT;
    private static final String BUCKET_PERMISSION = ContentPermissions.VILLAGERS_BUCKET;
    private static final String FOLLOW_PERMISSION = ContentPermissions.VILLAGERS_FOLLOW;
    private static final String LEASH_PERMISSION = ContentPermissions.VILLAGERS_LEASH;

    private VillagersWiring() {}

    public static Wired wire(
            ModuleContext ctx, Server server, Menus menus, MenuBindings menuBindings, Path dataFolder) {
        Objects.requireNonNull(ctx, "ctx");
        Objects.requireNonNull(server, "server");
        Objects.requireNonNull(menus, "menus");
        Objects.requireNonNull(menuBindings, "menuBindings");
        Objects.requireNonNull(dataFolder, "dataFolder");
        KernelPorts kernel = ctx.kernel();
        VillagersConfig config = VillagersConfig.from(ctx.config());
        PdcVillagerFlags flags = new PdcVillagerFlags();
        VillagerRecipeStore recipeStore = new VillagerRecipeStore();
        GuiText guiText = new GuiText(kernel.messages());

        List<Listener> listeners = new ArrayList<>();
        List<CommandRegistration> commands = new ArrayList<>();
        if (config.infiniteTrading().enabled() || config.instantRestock().enabled()) {
            listeners.add(new VillagerTradeListener(
                    config.infiniteTrading().enabled(), config.instantRestock().enabled()));
        }
        listeners.add(new DisableTradesListener(config.disableTrades().enabled(), flags, kernel.messages()));

        VillagerManagerView managerView = null;
        if (config.tradeManager().enabled()) {
            VillagerManagerWindow window =
                    new VillagerManagerWindow(kernel.messages(), menus, dataFolder, kernel.log());
            managerView = new VillagerManagerView(kernel.scheduler(), flags, recipeStore, window);
            window.register(menuBindings, managerView);
            listeners.add(new VillagerRecipeReapplyListener(recipeStore));
        }
        if (config.clickToTrade().enabled()) {
            listeners.add(new ClickToTradeListener(
                    config.disableTrades().enabled(), TRADE_PERMISSION, flags, VillagersWiring::openTrade));
        }
        VillagerProtectToggle protectToggle = null;
        if (config.protect().enabled()) {
            VillagerProtectionPolicy protectPolicy = config.protect().policy();
            listeners.add(new VillagerProtectionListener(protectPolicy, flags));
            protectToggle = new VillagerProtectToggle(kernel.scheduler(), flags, protectPolicy, kernel.messages());
        }
        VillagerFollowService followService = null;
        if (config.follow().enabled()) {
            followService = new VillagerFollowService(
                    server,
                    kernel.scheduler(),
                    flags,
                    new PathfinderVillagerMover(),
                    config.follow().followRange(),
                    config.follow().speed(),
                    kernel.messages(),
                    true);
        }
        VillagerCommand villagerCommand = new VillagerCommand(
                managerView != null ? MANAGER_PERMISSION : null,
                managerView,
                protectToggle != null ? PROTECT_PERMISSION : null,
                protectToggle,
                followService != null ? FOLLOW_PERMISSION : null,
                followService,
                kernel.messages());
        commands.add(villagerCommand);
        if (config.leash().enabled()) {
            listeners.add(new VillagerLeashListener(true, LEASH_PERMISSION));
        }
        listeners.add(new VillagerBucketListener(
                config.bucket().enabled(), BUCKET_PERMISSION, new VillagerBucketItem(), guiText));

        RestockPolicy policy = new RestockPolicy(config.restock().interval());
        VillagerRestockSweep sweep = new VillagerRestockSweep(
                server,
                kernel.scheduler(),
                flags,
                policy,
                config.restock().interval(),
                Clock.systemUTC(),
                config.restock().enabled());
        AutoCloseable sweepTask = sweep.start();
        AutoCloseable followTask = followService != null ? followService.start() : () -> {};
        VillagerManagerView viewToDrain = managerView;
        Runnable stop = () -> stop(sweepTask, followTask, viewToDrain, kernel.log());
        VillagersPlaceholders placeholders =
                followService == null ? null : new FollowVillagersPlaceholders(followService);
        Consumer<Player> openManager = managerView != null ? villagerCommand::openManager : null;
        return new Wired(listeners, commands, stop, placeholders, openManager);
    }

    @SuppressWarnings("deprecation")
    private static void openTrade(org.bukkit.entity.Player player, org.bukkit.entity.Villager villager) {
        player.openMerchant((org.bukkit.inventory.Merchant) villager, true);
    }

    private static void stop(
            AutoCloseable sweepTask, AutoCloseable followTask, @Nullable VillagerManagerView managerView, Logger log) {
        if (managerView != null) {
            managerView.flushAll();
        }
        close(sweepTask, "failed to cancel the villager restock sweep", log);
        close(followTask, "failed to cancel the villager follow sweep", log);
    }

    private static void close(AutoCloseable task, String failureMessage, Logger log) {
        try {
            task.close();
        } catch (Exception failure) {
            log.error(failureMessage, failure);
        }
    }

    public record Wired(
            List<Listener> listeners,
            List<CommandRegistration> commands,
            Runnable stop,
            @Nullable VillagersPlaceholders placeholders,
            @Nullable Consumer<Player> openManager) {

        public Wired {
            listeners = List.copyOf(listeners);
            commands = List.copyOf(commands);
            Objects.requireNonNull(stop, "stop");
        }
    }
}
