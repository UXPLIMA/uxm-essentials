package com.uxplima.uxmessentials.moderation.adapter.inbound.command;

import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import io.papermc.paper.command.brigadier.CommandSourceStack;

import com.mojang.brigadier.context.CommandContext;
import com.uxplima.uxmessentials.moderation.adapter.ModerationServices;
import com.uxplima.uxmessentials.moderation.domain.ModerationMessageKey;
import com.uxplima.uxmessentials.shared.adapter.outbound.BukkitRefs;
import com.uxplima.uxmessentials.shared.application.port.MessageSink;
import com.uxplima.uxmessentials.shared.application.port.Messages;
import com.uxplima.uxmessentials.shared.domain.NameMatch;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.Position;
import com.uxplima.uxmessentials.shared.domain.message.MessageKey;
import com.uxplima.uxmessentials.shared.domain.message.MessageLine;
import com.uxplima.uxmessentials.shared.domain.message.SharedMessageKey;
import com.uxplima.uxmlib.command.Sender;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
abstract class ModerationCommandSupport {

    static final MessageKey UNKNOWN_PLAYER = ModerationMessageKey.UNKNOWN_TARGET;

    final ModerationServices services;
    final Messages messages;
    final MessageSink sink;

    ModerationCommandSupport(ModerationServices services, Messages messages, MessageSink sink) {
        this.services = Objects.requireNonNull(services, "services");
        this.messages = Objects.requireNonNull(messages, "messages");
        this.sink = Objects.requireNonNull(sink, "sink");
    }

    final PlayerRef actor(CommandContext<CommandSourceStack> ctx) {
        CommandSender sender = Sender.audience(ctx.getSource());
        return sender instanceof Player player
                ? new PlayerRef(player.getUniqueId(), player.getName())
                : PlayerRef.system(sender.getName());
    }

    final Optional<PlayerRef> targetByName(CommandContext<CommandSourceStack> ctx, String name) {
        NameMatch match = services.targets().resolve(name);
        Optional<PlayerRef> target = match.player();
        if (target.isEmpty() && match instanceof NameMatch.Unknown) {
            target = services.targets().neverJoined(name);
            target.ifPresent(account -> notify(
                    ctx,
                    ModerationMessageKey.TARGET_NEVER_JOINED,
                    Map.of("player", account.name(), "uuid", account.uuid().toString())));
        }
        if (target.isEmpty()) {
            MessageLine miss = match.miss(UNKNOWN_PLAYER, Map.of("player", name));
            notify(ctx, miss.key(), miss.args());
        }
        return target;
    }

    static Optional<String> optionalReason(CommandContext<CommandSourceStack> ctx) {
        try {
            String raw = ctx.getArgument("reason", String.class);
            return raw.isBlank() ? Optional.empty() : Optional.of(raw.trim());
        } catch (IllegalArgumentException noReason) {
            return Optional.empty();
        }
    }

    static final String SILENT_TOKEN = "-s";

    static SilentReason silentReason(Optional<String> reason, boolean silentByDefault) {
        if (reason.isEmpty()) {
            return new SilentReason(silentByDefault, Optional.empty());
        }
        String raw = reason.get().trim();
        if (raw.equals(SILENT_TOKEN)) {
            return new SilentReason(true, Optional.empty());
        }
        if (raw.startsWith(SILENT_TOKEN + " ")) {
            String stripped = raw.substring(SILENT_TOKEN.length()).trim();
            return new SilentReason(true, stripped.isBlank() ? Optional.empty() : Optional.of(stripped));
        }
        return new SilentReason(silentByDefault, Optional.of(raw));
    }

    record SilentReason(boolean silent, Optional<String> reason) {

        SilentReason {
            Objects.requireNonNull(reason, "reason");
        }
    }

    final void notify(CommandContext<CommandSourceStack> ctx, MessageKey key, Map<String, String> placeholders) {
        sink.deliver(actor(ctx), messages.resolve(actor(ctx), key, placeholders));
    }

    final void tell(PlayerRef actor, MessageKey key, Map<String, String> placeholders) {
        sink.deliver(actor, messages.resolve(actor, key, placeholders));
    }

    final void offTick(PlayerRef actor, Runnable work) {
        services.lane().run(actor, work);
    }

    final void offTick(PlayerRef actor, PlayerRef target, Runnable work) {
        services.lane().run(actor, target, work);
    }

    final void offTickLift(PlayerRef actor, PlayerRef target, Runnable work) {
        services.lane().lift(actor, target, work);
    }

    static @Nullable Player onlinePlayer(CommandContext<CommandSourceStack> ctx, PlayerRef target) {
        return Sender.audience(ctx.getSource()).getServer().getPlayer(target.uuid());
    }

    final @Nullable Player player(CommandContext<CommandSourceStack> ctx) {
        CommandSender sender = Sender.audience(ctx.getSource());
        if (sender instanceof Player player) {
            return player;
        }
        notify(ctx, SharedMessageKey.COMMAND_PLAYERS_ONLY, Map.of());
        return null;
    }

    static Position position(Player player) {
        return BukkitRefs.toPosition(Objects.requireNonNull(player.getLocation(), "player location"));
    }
}
