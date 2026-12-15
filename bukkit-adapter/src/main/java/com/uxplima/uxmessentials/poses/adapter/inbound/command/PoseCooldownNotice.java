package com.uxplima.uxmessentials.poses.adapter.inbound.command;

import java.time.Duration;
import java.util.Map;
import java.util.Objects;

import org.bukkit.command.CommandSender;

import com.uxplima.uxmessentials.poses.application.PoseCooldown;
import com.uxplima.uxmessentials.shared.adapter.inbound.command.CommandFeedback;
import com.uxplima.uxmessentials.shared.application.port.Messages;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.message.SharedMessageKey;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class PoseCooldownNotice {

    private final PoseCooldown cooldown;
    private final CommandFeedback feedback;

    public PoseCooldownNotice(PoseCooldown cooldown, Messages messages) {
        this.cooldown = Objects.requireNonNull(cooldown, "cooldown");
        this.feedback = new CommandFeedback(Objects.requireNonNull(messages, "messages"));
    }

    public void send(CommandSender sender, PlayerRef who) {
        Objects.requireNonNull(sender, "sender");
        Objects.requireNonNull(who, "who");
        long seconds = Math.max(1, cooldown.remaining(who).orElse(Duration.ZERO).toSeconds());
        feedback.send(sender, SharedMessageKey.COOLDOWN_ACTIVE, Map.of("seconds", Long.toString(seconds)));
    }
}
