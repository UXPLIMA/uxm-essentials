package com.uxplima.uxmessentials.ranks.adapter;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import org.bukkit.Material;
import org.bukkit.plugin.Plugin;

import com.uxplima.uxmessentials.persistence.playerstate.PlaytimeRepositories;
import com.uxplima.uxmessentials.persistence.ranks.PlayerRankRepositories;
import com.uxplima.uxmessentials.persistence.runtime.Persistence;
import com.uxplima.uxmessentials.playerstate.application.port.PlaytimeRepository;
import com.uxplima.uxmessentials.ranks.adapter.inbound.command.PrestigeCommand;
import com.uxplima.uxmessentials.ranks.adapter.inbound.command.RanksCommand;
import com.uxplima.uxmessentials.ranks.adapter.inbound.command.RankupCommand;
import com.uxplima.uxmessentials.ranks.adapter.inbound.command.SetRankCommand;
import com.uxplima.uxmessentials.ranks.adapter.inbound.gui.RanksPanelMenu;
import com.uxplima.uxmessentials.ranks.adapter.inbound.listener.RankCacheListener;
import com.uxplima.uxmessentials.ranks.adapter.outbound.AutorankScan;
import com.uxplima.uxmessentials.ranks.adapter.outbound.BukkitRankActionRunner;
import com.uxplima.uxmessentials.ranks.adapter.outbound.BukkitRankRequirementEvaluator;
import com.uxplima.uxmessentials.ranks.adapter.outbound.api.RanksApiWrites;
import com.uxplima.uxmessentials.ranks.application.CachedPlayerRankRepository;
import com.uxplima.uxmessentials.ranks.application.CurrentRank;
import com.uxplima.uxmessentials.ranks.application.Prestige;
import com.uxplima.uxmessentials.ranks.application.RankActions;
import com.uxplima.uxmessentials.ranks.application.RankLadders;
import com.uxplima.uxmessentials.ranks.application.RanksConfig;
import com.uxplima.uxmessentials.ranks.application.Rankup;
import com.uxplima.uxmessentials.ranks.application.SetRank;
import com.uxplima.uxmessentials.ranks.application.port.OwedCredits;
import com.uxplima.uxmessentials.ranks.application.port.PlayerRankRepository;
import com.uxplima.uxmessentials.ranks.application.port.RankActionRunner;
import com.uxplima.uxmessentials.ranks.application.port.RankEconomy;
import com.uxplima.uxmessentials.ranks.application.port.RankRequirementEvaluator;
import com.uxplima.uxmessentials.ranks.domain.RankLadder;
import com.uxplima.uxmessentials.ranks.domain.RanksMessageKey;
import com.uxplima.uxmessentials.shared.adapter.inbound.command.CommandRegistration;
import com.uxplima.uxmessentials.shared.adapter.inbound.gui.ManagementGuiEntry;
import com.uxplima.uxmessentials.shared.adapter.inbound.gui.ManagementGuiRegistry;
import com.uxplima.uxmessentials.shared.adapter.outbound.action.BlockedCommands;
import com.uxplima.uxmessentials.shared.adapter.outbound.action.BukkitClickActionRunner;
import com.uxplima.uxmessentials.shared.adapter.outbound.action.BukkitClickCommandRunner;
import com.uxplima.uxmessentials.shared.adapter.outbound.action.BukkitServerConnector;
import com.uxplima.uxmessentials.shared.adapter.outbound.action.ClickActionRunner;
import com.uxplima.uxmessentials.shared.adapter.outbound.action.ClickCommandRunner;
import com.uxplima.uxmessentials.shared.adapter.outbound.action.FilteredClickCommandRunner;
import com.uxplima.uxmessentials.shared.adapter.outbound.bus.Bus;
import com.uxplima.uxmessentials.shared.adapter.outbound.bus.RankSync;
import com.uxplima.uxmessentials.shared.application.module.KernelPorts;
import com.uxplima.uxmessentials.shared.application.module.ModuleContext;
import com.uxplima.uxmessentials.shared.application.permission.EconomyPermissions;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmlib.bedrock.BedrockDetector;
import com.uxplima.uxmlib.item.SerializedItems;
import com.uxplima.uxmlib.menu.Menus;
import com.uxplima.uxmlib.menu.binding.MenuBindings;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class RanksWiring {

    private static final String RANKS_GUI_PERMISSION = EconomyPermissions.RANKS_GUI;

    private RanksWiring() {}

    public static Wired wire(
            Plugin plugin,
            ModuleContext ctx,
            Persistence persistence,
            Optional<RankEconomy> economy,
            Optional<OwedCredits> owed,
            Bus bus,
            ManagementGuiRegistry guiRegistry,
            Menus menus,
            MenuBindings menuBindings,
            BedrockDetector bedrock) {
        Objects.requireNonNull(plugin, "plugin");
        Objects.requireNonNull(ctx, "ctx");
        Objects.requireNonNull(persistence, "persistence");
        Objects.requireNonNull(economy, "economy");
        Objects.requireNonNull(owed, "owed");
        Objects.requireNonNull(bus, "bus");
        Objects.requireNonNull(guiRegistry, "guiRegistry");
        Objects.requireNonNull(menus, "menus");
        Objects.requireNonNull(menuBindings, "menuBindings");
        KernelPorts kernel = ctx.kernel();
        RanksConfig config = RanksConfig.from(ctx.config());
        RankLadder ladder = RankLadders.from(ctx.config());
        CachedPlayerRankRepository cache = new CachedPlayerRankRepository(
                PlayerRankRepositories.jooq(persistence), kernel.scheduler(), kernel.log());
        bus.registry().register(RankSync.listener(cache));
        bus.registry().registerPlayerCacheDrop(cache::refreshOnline);
        PlayerRankRepository repository = RankSync.repository(cache, bus.publisher(), kernel.log());
        CurrentRank currentRank = new CurrentRank(cache, ladder);
        RankRequirementEvaluator requirements = requirementEvaluator(plugin, kernel, persistence, currentRank, economy);
        RankActions actions = new RankActions(
                actionRunner(plugin, kernel, bedrock),
                RankSync.pendingActions(
                        PlayerRankRepositories.pendingActions(persistence), bus.publisher(), kernel.log()),
                kernel.scheduler(),
                kernel.log());
        bus.registry().register(RankSync.actionsListener(actions, kernel.playerLookup()));
        Rankup rankup = new Rankup(
                currentRank,
                repository,
                ladder,
                requirements,
                actions,
                economy,
                owed,
                kernel.events(),
                kernel.scheduler(),
                kernel.log());
        SetRank setRank = new SetRank(repository, ladder, kernel.events());
        Optional<RanksPanelMenu> panel =
                ladderPanel(plugin, kernel, config, menus, menuBindings, rankup, currentRank, ladder, economy);
        panel.ifPresent(menu -> guiRegistry.register(new ManagementGuiEntry(
                "ranks", RanksMessageKey.RANKS_GUI_TITLE, Material.DIAMOND, RANKS_GUI_PERMISSION, menu::open)));
        List<CommandRegistration> commands = new ArrayList<>(List.of(
                new RankupCommand(rankup, kernel.messages()),
                new RanksCommand(
                        setRank,
                        ladder,
                        panel,
                        currentRank,
                        kernel.playerLookup(),
                        kernel.scheduler(),
                        kernel.log(),
                        kernel.messages()),
                new SetRankCommand(
                        setRank, ladder, kernel.playerLookup(), kernel.scheduler(), kernel.log(), kernel.messages())));
        Optional<Prestige> prestige = Optional.empty();
        if (config.prestige().enabled()) {
            prestige = Optional.of(new Prestige(
                    currentRank,
                    repository,
                    ladder,
                    requirements,
                    actions,
                    economy,
                    owed,
                    config.prestige(),
                    kernel.events(),
                    kernel.scheduler(),
                    kernel.log()));
            commands.add(new PrestigeCommand(prestige.orElseThrow(), kernel.messages()));
        }
        AutorankScan autorank =
                new AutorankScan(plugin.getServer(), kernel.scheduler(), rankup, config.autorank(), kernel.log());
        AutoCloseable autorankTask = autorank.start();
        Runnable stop = () -> cancelAutorank(autorankTask, kernel.log());
        return new Wired(
                List.copyOf(commands),
                new RankCacheListener(cache, actions, kernel.playerLookup()),
                config,
                currentRank,
                ladder,
                requirements,
                new RanksApiWrites(rankup, setRank, prestige),
                stop);
    }

    private static Optional<RanksPanelMenu> ladderPanel(
            Plugin plugin,
            KernelPorts kernel,
            RanksConfig config,
            Menus menus,
            MenuBindings menuBindings,
            Rankup rankup,
            CurrentRank currentRank,
            RankLadder ladder,
            Optional<RankEconomy> economy) {
        if (!config.gui().enabled()) {
            return Optional.empty();
        }
        RanksPanelMenu panel =
                new RanksPanelMenu(menus, rankup, currentRank, ladder, kernel.scheduler(), kernel.messages(), economy);
        panel.register(menuBindings, plugin.getDataFolder().toPath(), kernel.log());
        return Optional.of(panel);
    }

    private static void cancelAutorank(AutoCloseable task, Logger log) {
        try {
            task.close();
        } catch (Exception failure) {
            log.error("failed to cancel the autorank scan task", failure);
        }
    }

    private static RankRequirementEvaluator requirementEvaluator(
            Plugin plugin,
            KernelPorts kernel,
            Persistence persistence,
            CurrentRank currentRank,
            Optional<RankEconomy> economy) {
        PlaytimeRepository playtime = PlaytimeRepositories.jooq(persistence);
        return new BukkitRankRequirementEvaluator(
                plugin.getServer(), kernel.permissions(), playtime, currentRank, economy, kernel.log());
    }

    private static RankActionRunner actionRunner(Plugin plugin, KernelPorts kernel, BedrockDetector bedrock) {
        ClickCommandRunner commandRunner = new FilteredClickCommandRunner(
                new BukkitClickCommandRunner(), BlockedCommands.of(List.of()), kernel.log());
        ClickActionRunner clickRunner = new BukkitClickActionRunner(
                commandRunner,
                new BukkitServerConnector(plugin, kernel.log()),
                kernel.scheduler(),
                kernel.permissions(),
                Optional.empty(),
                kernel.messages(),
                RanksMessageKey.RANKS_RANKUP_COST,
                SerializedItems::decode,
                kernel.log(),
                bedrock);
        return new BukkitRankActionRunner(plugin.getServer(), clickRunner, kernel.log());
    }

    public record Wired(
            List<CommandRegistration> commands,
            RankCacheListener cacheListener,
            RanksConfig config,
            CurrentRank currentRank,
            RankLadder ladder,
            RankRequirementEvaluator requirements,
            RanksApiWrites apiWrites,
            Runnable stop) {

        public Wired {
            commands = List.copyOf(commands);
            Objects.requireNonNull(cacheListener, "cacheListener");
            Objects.requireNonNull(config, "config");
            Objects.requireNonNull(currentRank, "currentRank");
            Objects.requireNonNull(ladder, "ladder");
            Objects.requireNonNull(requirements, "requirements");
            Objects.requireNonNull(apiWrites, "apiWrites");
            Objects.requireNonNull(stop, "stop");
        }
    }
}
