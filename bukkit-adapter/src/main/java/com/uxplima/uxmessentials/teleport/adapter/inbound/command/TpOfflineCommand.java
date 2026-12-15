package com.uxplima.uxmessentials.teleport.adapter.inbound.command;

import java.util.Objects;

import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;

import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.tree.LiteralCommandNode;
import com.uxplima.uxmessentials.shared.adapter.inbound.command.CommandRegistration;
import com.uxplima.uxmessentials.shared.adapter.inbound.command.CommandSuggestions;
import com.uxplima.uxmessentials.shared.application.permission.TeleportPermissions;
import com.uxplima.uxmessentials.shared.application.port.Messages;
import com.uxplima.uxmessentials.teleport.adapter.TeleportRefs;
import com.uxplima.uxmessentials.teleport.adapter.TeleportServices;
import com.uxplima.uxmessentials.teleport.domain.TeleportMessageKey;
import com.uxplima.uxmlib.command.Gate;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class TpOfflineCommand extends TeleportCommandSupport implements CommandRegistration {

    private static final String PERMISSION = TeleportPermissions.TP_OFFLINE;

    public enum Pull {
        GO,
        BRING
    }

    private final String literal;
    private final String description;
    private final Pull pull;

    public TpOfflineCommand(
            TeleportServices services, Messages messages, String literal, String description, Pull pull) {
        super(services, messages);
        this.literal = Objects.requireNonNull(literal, "literal");
        this.description = Objects.requireNonNull(description, "description");
        this.pull = Objects.requireNonNull(pull, "pull");
    }

    @Override
    public LiteralCommandNode<CommandSourceStack> build() {
        return Commands.literal(literal)
                .requires(Gate.permission(PERMISSION))
                .then(CommandSuggestions.playerArgument("player").executes(this::run))
                .build();
    }

    @Override
    public String description() {
        return description;
    }

    private int run(CommandContext<CommandSourceStack> ctx) {
        Player sender = player(ctx);
        if (sender == null) {
            return 0;
        }
        String name = ctx.getArgument("player", String.class);
        if (pull == Pull.GO) {
            services.offlineTeleport().goTo(ref(sender), name);
        } else {
            if (!standing(sender)) {
                services.notifier()
                        .send(ref(sender), TeleportMessageKey.TPOFFLINE_AIRBORNE, java.util.Map.of("player", name));
                return 0;
            }
            services.offlineTeleport().bring(ref(sender), name, TeleportRefs.positionOf(sender));
        }
        return Command.SINGLE_SUCCESS;
    }

    private static boolean standing(Player player) {
        Entity body = player;
        return body.isOnGround()
                && !player.isFlying()
                && !player.isGliding()
                && !player.isSwimming()
                && !player.isInWater()
                && !player.isInLava()
                && !player.isInsideVehicle();
    }
}
