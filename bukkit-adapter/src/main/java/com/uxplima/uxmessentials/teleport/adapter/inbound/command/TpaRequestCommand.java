package com.uxplima.uxmessentials.teleport.adapter.inbound.command;

import java.util.Objects;
import java.util.Optional;

import org.bukkit.entity.Player;

import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.tree.LiteralCommandNode;
import com.uxplima.uxmessentials.shared.adapter.inbound.command.CommandRegistration;
import com.uxplima.uxmessentials.shared.adapter.inbound.command.CommandSuggestions;
import com.uxplima.uxmessentials.shared.adapter.inbound.command.PlayerArgument;
import com.uxplima.uxmessentials.shared.application.port.Messages;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.Result;
import com.uxplima.uxmessentials.shared.domain.message.SharedMessageKey;
import com.uxplima.uxmessentials.teleport.adapter.TeleportRefs;
import com.uxplima.uxmessentials.teleport.adapter.TeleportServices;
import com.uxplima.uxmessentials.teleport.domain.RequestDirection;
import com.uxplima.uxmessentials.teleport.domain.TeleportError;
import com.uxplima.uxmessentials.teleport.domain.TeleportRequest;
import com.uxplima.uxmlib.command.Gate;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class TpaRequestCommand extends TeleportCommandSupport implements CommandRegistration {

    private final String literal;
    private final String permission;
    private final String description;
    private final RequestDirection direction;

    public TpaRequestCommand(
            TeleportServices services,
            Messages messages,
            String literal,
            String permission,
            String description,
            RequestDirection direction) {
        super(services, messages);
        this.literal = Objects.requireNonNull(literal, "literal");
        this.permission = Objects.requireNonNull(permission, "permission");
        this.description = Objects.requireNonNull(description, "description");
        this.direction = Objects.requireNonNull(direction, "direction");
    }

    @Override
    public LiteralCommandNode<CommandSourceStack> build() {
        return Commands.literal(literal)
                .requires(Gate.permission(permission))
                .then(Commands.argument("player", PlayerArgument.player())
                        .suggests(CommandSuggestions.singlePlayerTarget())
                        .executes(this::run))
                .build();
    }

    @Override
    public String description() {
        return description;
    }

    private int run(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        Player sender = player(ctx);
        if (sender == null) {
            return 0;
        }
        Optional<Player> resolved =
                resolveHere(ctx, "player").filter(found -> !services.hidden().hides(ref(found), ref(sender)));
        if (resolved.isEmpty() && services.crossServerRequests().enabled()) {
            Optional<String> elsewhere = typedName(ctx, "player");
            if (elsewhere.isPresent()) {
                services.crossServerRequests().request(ref(sender), elsewhere.get(), direction);
                return Command.SINGLE_SUCCESS;
            }
        }
        if (resolved.isEmpty()) {
            services.notifier()
                    .send(ref(sender), PlayerArgument.miss(ctx, "player", SharedMessageKey.COMMAND_UNKNOWN_PLAYER));
            return 0;
        }
        Player targetPlayer = resolved.get();
        PlayerRef target = ref(targetPlayer);
        Result<TeleportRequest, TeleportError> opened =
                services.requestTeleport().request(ref(sender), target, direction);
        if (opened.isOk() && services.flags().autoAccepts(target)) {
            autoAccept(target, targetPlayer);
        }
        return Command.SINGLE_SUCCESS;
    }

    private void autoAccept(PlayerRef target, Player targetPlayer) {
        services.scheduler()
                .onEntity(
                        target, () -> services.acceptTeleport().accept(target, TeleportRefs.positionOf(targetPlayer)));
    }
}
