package com.uxplima.uxmessentials.teleport.adapter.inbound.command;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

import org.bukkit.entity.Player;

import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.tree.LiteralCommandNode;
import com.uxplima.uxmessentials.shared.adapter.inbound.command.CommandRegistration;
import com.uxplima.uxmessentials.shared.application.permission.TeleportPermissions;
import com.uxplima.uxmessentials.shared.application.port.Messages;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.Position;
import com.uxplima.uxmessentials.teleport.adapter.TeleportRefs;
import com.uxplima.uxmessentials.teleport.adapter.TeleportServices;
import com.uxplima.uxmessentials.teleport.domain.Destination;
import com.uxplima.uxmessentials.teleport.domain.TeleportKind;
import com.uxplima.uxmessentials.teleport.domain.TeleportMessageKey;
import com.uxplima.uxmlib.command.Gate;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class TpRandomPlayerCommand extends TeleportCommandSupport implements CommandRegistration {

    private static final String PERMISSION = TeleportPermissions.TP_USE;

    public TpRandomPlayerCommand(TeleportServices services, Messages messages) {
        super(services, messages);
    }

    @Override
    public LiteralCommandNode<CommandSourceStack> build() {
        return Commands.literal("tprandomplayer")
                .requires(Gate.permission(PERMISSION))
                .executes(this::run)
                .build();
    }

    @Override
    public String description() {
        return "Teleport to a random online player.";
    }

    @Override
    public List<String> aliases() {
        return List.of("tprp");
    }

    private int run(CommandContext<CommandSourceStack> ctx) {
        Player sender = player(ctx);
        if (sender == null) {
            return 0;
        }
        List<Player> candidates = visibleOthers(sender);
        if (candidates.isEmpty()) {
            services.notifier().send(ref(sender), TeleportMessageKey.TPRANDOM_NONE);
            return Command.SINGLE_SUCCESS;
        }
        Player target = candidates.get(ThreadLocalRandom.current().nextInt(candidates.size()));
        PlayerRef actor = ref(sender);
        PlayerRef subject = ref(target);
        services.scheduler().onEntity(subject, () -> {
            Player live = sender.getServer().getPlayer(subject.uuid());
            if (live == null || !live.isOnline()) {
                return;
            }
            Position to = TeleportRefs.positionOf(live);
            services.executor().teleport(actor, Destination.at(to), TeleportKind.ADMIN);
            services.notifier().send(actor, TeleportMessageKey.TP_DONE);
        });
        return Command.SINGLE_SUCCESS;
    }

    private static List<Player> visibleOthers(Player sender) {
        List<Player> others = new ArrayList<>();
        for (Player online : sender.getServer().getOnlinePlayers()) {
            if (!online.getUniqueId().equals(sender.getUniqueId()) && sender.canSee(online)) {
                others.add(online);
            }
        }
        return others;
    }
}
