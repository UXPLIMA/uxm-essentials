package com.uxplima.uxmessentials.moderation.adapter.inbound.command;

import java.util.Optional;

import org.bukkit.entity.Player;

import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.tree.LiteralCommandNode;
import com.uxplima.uxmessentials.moderation.adapter.ModerationServices;
import com.uxplima.uxmessentials.moderation.adapter.inbound.gui.JailGuiViews;
import com.uxplima.uxmessentials.moderation.domain.StoredJail;
import com.uxplima.uxmessentials.shared.adapter.inbound.command.CommandRegistration;
import com.uxplima.uxmessentials.shared.adapter.inbound.command.CommandSuggestions;
import com.uxplima.uxmessentials.shared.adapter.outbound.BukkitRefs;
import com.uxplima.uxmessentials.shared.application.permission.EnforcementPermissions;
import com.uxplima.uxmessentials.shared.application.port.MessageSink;
import com.uxplima.uxmessentials.shared.application.port.Messages;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmlib.command.Args;
import com.uxplima.uxmlib.command.Gate;
import com.uxplima.uxmlib.command.Sender;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
public final class JailCommand extends ModerationCommandSupport implements CommandRegistration {

    private static final String PERMISSION = EnforcementPermissions.MODERATION_JAIL;

    private final @Nullable JailGuiViews jailGui;

    public JailCommand(
            ModerationServices services, Messages messages, MessageSink sink, @Nullable JailGuiViews jailGui) {
        super(services, messages, sink);
        this.jailGui = jailGui;
    }

    @Override
    public LiteralCommandNode<CommandSourceStack> build() {
        return Commands.literal("jail")
                .requires(Gate.permission(PERMISSION))
                .then(Commands.literal("del")
                        .requires(Gate.permission(PERMISSION))
                        .then(Commands.argument("name", Args.token())
                                .suggests(CommandSuggestions.fromStrings(
                                        () -> services.listJails().suggestionNames()))
                                .executes(this::runDelete)))
                .then(CommandSuggestions.playerArgument("player")
                        .then(Commands.argument("jail", Args.token())
                                .suggests(CommandSuggestions.fromStrings(
                                        () -> services.listJails().suggestionNames()))
                                .executes(ctx -> run(ctx, "", Optional.empty()))
                                .then(Commands.argument("duration", Args.token())
                                        .executes(ctx ->
                                                run(ctx, ctx.getArgument("duration", String.class), Optional.empty()))
                                        .then(Commands.argument("reason", StringArgumentType.greedyString())
                                                .executes(ctx -> run(
                                                        ctx,
                                                        ctx.getArgument("duration", String.class),
                                                        optionalReason(ctx)))))))
                .build();
    }

    @Override
    public String description() {
        return "Confine a player to a jail, optionally for a duration.";
    }

    @Override
    public Optional<Command<CommandSourceStack>> guiRoot() {
        if (jailGui == null) {
            return Optional.empty();
        }
        return Optional.of(ctx -> {
            if (Sender.audience(ctx.getSource()) instanceof Player sender) {
                jailGui.openHub(sender, BukkitRefs.toRef(sender));
            }
            return Command.SINGLE_SUCCESS;
        });
    }

    private int run(CommandContext<CommandSourceStack> ctx, String duration, Optional<String> reason) {
        PlayerRef actor = actor(ctx);
        String jail = ctx.getArgument("jail", String.class);
        StoredJail.normalise(jail);
        Optional<PlayerRef> target = targetByName(ctx, ctx.getArgument("player", String.class));
        target.ifPresent(to -> offTick(actor, to, () -> services.jail().jail(actor, to, jail, duration, reason)));
        return Command.SINGLE_SUCCESS;
    }

    private int runDelete(CommandContext<CommandSourceStack> ctx) {
        PlayerRef actor = actor(ctx);
        String name = ctx.getArgument("name", String.class);
        StoredJail.normalise(name);
        offTick(actor, () -> services.delJail().delete(actor, name));
        return Command.SINGLE_SUCCESS;
    }
}
