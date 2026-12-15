package com.uxplima.uxmessentials.itemworld.adapter.inbound.command;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.bukkit.entity.Player;

import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import io.papermc.paper.command.brigadier.argument.resolvers.selector.PlayerSelectorArgumentResolver;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.tree.LiteralCommandNode;
import com.uxplima.uxmessentials.itemworld.adapter.ItemworldServices;
import com.uxplima.uxmessentials.itemworld.domain.ItemworldMessageKey;
import com.uxplima.uxmessentials.itemworld.domain.SubFeatureGroup;
import com.uxplima.uxmessentials.shared.adapter.inbound.command.CommandRegistration;
import com.uxplima.uxmessentials.shared.adapter.inbound.command.CommandSuggestions;
import com.uxplima.uxmessentials.shared.adapter.inbound.command.PlayerArgument;
import com.uxplima.uxmessentials.shared.application.permission.ItemworldPermissions;
import com.uxplima.uxmessentials.shared.domain.message.MessageLine;
import com.uxplima.uxmessentials.shared.domain.message.SharedMessageKey;
import com.uxplima.uxmlib.command.Gate;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class WorkstationCommand extends ItemworldCommandSupport implements CommandRegistration {

    private static final String OTHERS_PERMISSION = ItemworldPermissions.WORKSTATION_OTHERS;

    private final Workstation station;

    public WorkstationCommand(Workstation station, ItemworldServices services) {
        super(
                services,
                station.literal(),
                SubFeatureGroup.WORKSTATIONS,
                "Open a virtual " + station.displayName() + ".");
        this.station = station;
    }

    @Override
    public LiteralCommandNode<CommandSourceStack> build() {
        return Commands.literal(literal())
                .requires(Gate.permission(station.permission()))
                .executes(this::run)
                .then(Commands.argument("player", PlayerArgument.player())
                        .suggests(CommandSuggestions.singlePlayerTarget())
                        .executes(this::run))
                .build();
    }

    @Override
    public String description() {
        return describe();
    }

    @Override
    public List<String> aliases() {
        return station.aliases();
    }

    private int run(CommandContext<CommandSourceStack> ctx) {
        if (!enabled(ctx)) {
            return Command.SINGLE_SUCCESS;
        }
        Player sender = player(ctx);
        if (sender == null) {
            return Command.SINGLE_SUCCESS;
        }
        Optional<PlayerSelectorArgumentResolver> selector = selector(ctx);
        if (selector.isEmpty()) {
            openForSelf(ctx, sender);
            return Command.SINGLE_SUCCESS;
        }
        openForOther(ctx, sender, selector.get());
        return Command.SINGLE_SUCCESS;
    }

    private void openForSelf(CommandContext<CommandSourceStack> ctx, Player sender) {
        services.kernel().scheduler().onEntity(ref(sender), () -> {
            if (station.open(sender)) {
                reply(ctx, ItemworldMessageKey.WORKSTATION_OPENED, Map.of("station", stationName(ctx)));
            }
        });
    }

    private void openForOther(
            CommandContext<CommandSourceStack> ctx, Player sender, PlayerSelectorArgumentResolver selector) {
        if (!sender.hasPermission(OTHERS_PERMISSION)) {
            reply(ctx, SharedMessageKey.COMMAND_NO_PERMISSION);
            return;
        }
        Optional<Player> target = resolveTarget(ctx, selector);
        if (target.isEmpty()) {
            MessageLine miss = PlayerArgument.miss(ctx, "player", SharedMessageKey.COMMAND_UNKNOWN_PLAYER);
            reply(ctx, miss.key(), miss.args());
            return;
        }
        Player other = target.get();
        services.kernel().scheduler().onEntity(ref(other), () -> {
            if (station.open(other)) {
                reply(
                        ctx,
                        ItemworldMessageKey.WORKSTATION_OPENED_FOR,
                        Map.of("station", stationName(ctx), "player", other.getName()));
            }
        });
    }

    private String stationName(CommandContext<CommandSourceStack> ctx) {
        return services.kernel().messages().resolve(actor(ctx), station.nameKey(), Map.of());
    }

    private Optional<PlayerSelectorArgumentResolver> selector(CommandContext<CommandSourceStack> ctx) {
        try {
            return Optional.of(ctx.getArgument("player", PlayerSelectorArgumentResolver.class));
        } catch (IllegalArgumentException absent) {
            return Optional.empty();
        }
    }

    private static Optional<Player> resolveTarget(
            CommandContext<CommandSourceStack> ctx, PlayerSelectorArgumentResolver selector) {
        try {
            List<Player> resolved = selector.resolve(ctx.getSource());
            return resolved.isEmpty() ? Optional.empty() : Optional.of(resolved.get(0));
        } catch (CommandSyntaxException unmatched) {
            return Optional.empty();
        }
    }
}
