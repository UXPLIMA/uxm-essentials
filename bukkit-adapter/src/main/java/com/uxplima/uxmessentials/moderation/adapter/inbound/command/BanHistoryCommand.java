package com.uxplima.uxmessentials.moderation.adapter.inbound.command;

import java.util.Objects;
import java.util.Optional;

import org.bukkit.entity.Player;

import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.tree.LiteralCommandNode;
import com.uxplima.uxmessentials.moderation.adapter.ModerationServices;
import com.uxplima.uxmessentials.moderation.adapter.inbound.gui.ModerationGuiViews;
import com.uxplima.uxmessentials.moderation.domain.ModerationMessageKey;
import com.uxplima.uxmessentials.shared.adapter.inbound.command.CommandRegistration;
import com.uxplima.uxmessentials.shared.adapter.inbound.command.CommandSuggestions;
import com.uxplima.uxmessentials.shared.adapter.inbound.gui.PlayerPickerView;
import com.uxplima.uxmessentials.shared.adapter.outbound.BukkitRefs;
import com.uxplima.uxmessentials.shared.application.permission.EnforcementPermissions;
import com.uxplima.uxmessentials.shared.application.port.MessageSink;
import com.uxplima.uxmessentials.shared.application.port.Messages;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmlib.command.Gate;
import com.uxplima.uxmlib.command.Sender;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
public final class BanHistoryCommand extends ModerationCommandSupport implements CommandRegistration {

    private static final String PERMISSION = EnforcementPermissions.MODERATION_BAN;

    private final Scheduler scheduler;
    private final @Nullable PlayerPickerView picker;
    private final @Nullable ModerationGuiViews views;

    public BanHistoryCommand(
            ModerationServices services,
            Messages messages,
            MessageSink sink,
            Scheduler scheduler,
            @Nullable PlayerPickerView picker,
            @Nullable ModerationGuiViews views) {
        super(services, messages, sink);
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.picker = picker;
        this.views = views;
    }

    @Override
    public LiteralCommandNode<CommandSourceStack> build() {
        return Commands.literal("banhistory")
                .requires(Gate.permission(PERMISSION))
                .then(CommandSuggestions.playerArgument("player").executes(this::run))
                .build();
    }

    @Override
    public String description() {
        return "Review a player's ban history.";
    }

    @Override
    public Optional<Command<CommandSourceStack>> guiRoot() {
        if (picker == null || views == null) {
            return Optional.empty();
        }
        return Optional.of(ctx -> {
            if (Sender.audience(ctx.getSource()) instanceof Player sender) {
                PlayerRef viewer = BukkitRefs.toRef(sender);
                picker.open(sender, viewer, pickRequest(sender, viewer));
            }
            return Command.SINGLE_SUCCESS;
        });
    }

    private PlayerPickerView.Request pickRequest(Player sender, PlayerRef viewer) {
        return new PlayerPickerView.Request(
                ModerationMessageKey.MOD_GUI_PICK_HISTORY_TITLE,
                target -> Objects.requireNonNull(views).openHistory(sender, viewer, target),
                name -> services.targets().resolve(name),
                ModerationMessageKey.UNKNOWN_TARGET);
    }

    private int run(CommandContext<CommandSourceStack> ctx) {
        PlayerRef actor = actor(ctx);
        Optional<PlayerRef> target = targetByName(ctx, ctx.getArgument("player", String.class));
        target.ifPresent(to -> scheduler.async(() -> services.reviewBanHistory().review(actor, to)));
        return Command.SINGLE_SUCCESS;
    }
}
