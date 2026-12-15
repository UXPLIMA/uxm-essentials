package com.uxplima.uxmessentials.playerstate.adapter.inbound.command;

import java.util.Objects;
import java.util.Optional;

import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.tree.LiteralCommandNode;
import com.uxplima.uxmessentials.playerstate.adapter.PlayerStateServices;
import com.uxplima.uxmessentials.playerstate.adapter.PlaytimeAdmin;
import com.uxplima.uxmessentials.playerstate.adapter.inbound.gui.PlaytimeView;
import com.uxplima.uxmessentials.shared.adapter.inbound.command.CommandRegistration;
import com.uxplima.uxmessentials.shared.adapter.inbound.command.CommandSuggestions;
import com.uxplima.uxmessentials.shared.application.permission.PlayerstatePermissions;
import com.uxplima.uxmessentials.shared.application.port.Messages;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmlib.command.Gate;
import com.uxplima.uxmlib.command.Sender;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
public final class PlaytimeCommand extends PlayerstateCommandSupport implements CommandRegistration {

    private static final String PERMISSION = PlayerstatePermissions.PLAYTIME_USE;
    private static final String RESET_PERMISSION = PlayerstatePermissions.PLAYTIME_RESET;
    private static final String SET_PERMISSION = PlayerstatePermissions.PLAYTIME_SET;
    private static final String IMPORT_PERMISSION = PlayerstatePermissions.PLAYTIME_IMPORT;
    private static final String TIME = "time";

    private final @Nullable PlaytimeView view;
    private final PlaytimeAdmin admin;

    public PlaytimeCommand(
            PlayerStateServices services, Messages messages, @Nullable PlaytimeView view, PlaytimeAdmin admin) {
        super(services, messages);
        this.view = view;
        this.admin = Objects.requireNonNull(admin, "admin");
    }

    @Override
    String othersNode() {
        return PlayerstatePermissions.PLAYTIME_OTHERS;
    }

    @Override
    public LiteralCommandNode<CommandSourceStack> build() {
        return Commands.literal("playtime")
                .requires(Gate.permission(PERMISSION))
                .executes(this::showSelfChat)
                .then(Commands.literal("reset")
                        .requires(Gate.permission(RESET_PERMISSION))
                        .executes(this::reset)
                        .then(CommandSuggestions.playerArgument("player").executes(this::reset)))
                .then(Commands.literal("resetall")
                        .requires(Gate.permission(RESET_PERMISSION))
                        .executes(this::resetAll))
                .then(correction("set", admin::set))
                .then(correction("add", admin::add))
                .then(correction("take", admin::take))
                .then(Commands.literal("import")
                        .requires(Gate.permission(IMPORT_PERMISSION))
                        .then(Commands.literal("all").executes(this::importAll))
                        .then(CommandSuggestions.playerArgument("player").executes(this::importOne)))
                .then(CommandSuggestions.playerArgument("player").executes(this::showNamed))
                .build();
    }

    @Override
    public String description() {
        return "Show, correct, import or reset a player's playtime.";
    }

    private LiteralArgumentBuilder<CommandSourceStack> correction(String word, Correction action) {
        return Commands.literal(word)
                .requires(Gate.permission(SET_PERMISSION))
                .then(CommandSuggestions.playerArgument("player")
                        .then(Commands.argument(TIME, StringArgumentType.word()).executes(ctx -> {
                            PlayerRef actor = actor(ctx);
                            String amount = StringArgumentType.getString(ctx, TIME);
                            resolveStoredTarget(
                                    ctx,
                                    Sender.audience(ctx.getSource()),
                                    target -> action.apply(actor, target, amount));
                            return Command.SINGLE_SUCCESS;
                        })));
    }

    @FunctionalInterface
    private interface Correction {
        void apply(PlayerRef actor, PlayerRef subject, String amount);
    }

    @Override
    public Optional<Command<CommandSourceStack>> guiRoot() {
        if (view == null) {
            return Optional.empty();
        }
        return Optional.of(ctx -> {
            if (Sender.audience(ctx.getSource()) instanceof Player sender) {
                PlayerRef viewer = ref(sender);
                view.open(sender, viewer, viewer);
            }
            return Command.SINGLE_SUCCESS;
        });
    }

    private int showSelfChat(CommandContext<CommandSourceStack> ctx) {
        Player sender = player(ctx);
        if (sender == null) {
            return 0;
        }
        PlayerRef self = ref(sender);
        services.targets().async(() -> services.showPlaytime().show(self));
        return Command.SINGLE_SUCCESS;
    }

    private int showNamed(CommandContext<CommandSourceStack> ctx) {
        CommandSender sender = Sender.audience(ctx.getSource());
        PlayerRef viewer = actor(ctx);
        resolveStoredTarget(ctx, sender, target -> {
            if (view != null && sender instanceof Player player) {
                view.open(player, viewer, target);
            } else {
                services.showPlaytime().showFor(viewer, target);
            }
        });
        return Command.SINGLE_SUCCESS;
    }

    private int reset(CommandContext<CommandSourceStack> ctx) {
        PlayerRef actor = actor(ctx);
        resolveStoredTarget(
                ctx,
                Sender.audience(ctx.getSource()),
                target -> services.resetPlaytime().resetFor(actor, target));
        return Command.SINGLE_SUCCESS;
    }

    private int importOne(CommandContext<CommandSourceStack> ctx) {
        PlayerRef actor = actor(ctx);
        resolveStoredTarget(ctx, Sender.audience(ctx.getSource()), target -> admin.importOne(actor, target));
        return Command.SINGLE_SUCCESS;
    }

    private int importAll(CommandContext<CommandSourceStack> ctx) {
        admin.importAll(actor(ctx));
        return Command.SINGLE_SUCCESS;
    }

    private int resetAll(CommandContext<CommandSourceStack> ctx) {
        PlayerRef actor = actor(ctx);
        services.targets().async(() -> services.resetPlaytime().resetAll(actor));
        return Command.SINGLE_SUCCESS;
    }
}
