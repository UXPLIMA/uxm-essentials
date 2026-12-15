package com.uxplima.uxmessentials.shared.adapter.inbound.command;

import java.util.Map;
import java.util.Objects;

import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;

import com.uxplima.uxmessentials.shared.adapter.outbound.BukkitRefs;
import com.uxplima.uxmessentials.shared.adapter.outbound.style.StyledText;
import com.uxplima.uxmessentials.shared.application.port.Messages;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.message.MessageKey;
import com.uxplima.uxmessentials.shared.domain.message.MessageLine;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class CommandFeedback {

    private static final MessageKey PREFIX = () -> "prefix";

    private final Messages messages;

    public CommandFeedback(Messages messages) {
        this.messages = Objects.requireNonNull(messages, "messages");
    }

    public void usage(CommandSender sender, String command, String usage, String english) {
        CommandUsage.send(messages, sender, command, usage, english);
    }

    public void send(CommandSender sender, MessageKey key) {
        send(sender, key, Map.of());
    }

    public void send(CommandSender sender, MessageKey key, Map<String, String> placeholders) {
        sender.sendMessage(render(sender, key, placeholders));
    }

    public void send(CommandSender sender, MessageLine line) {
        send(sender, line.key(), line.args());
    }

    public Component render(CommandSender sender, MessageKey key, Map<String, String> placeholders) {
        Objects.requireNonNull(sender, "sender");
        Objects.requireNonNull(key, "key");
        Objects.requireNonNull(placeholders, "placeholders");
        PlayerRef viewer = refOf(sender);
        return parse(viewer, messages.resolve(viewer, key, placeholders));
    }

    public void sendRendered(CommandSender sender, PlayerRef viewer, String rendered) {
        Objects.requireNonNull(sender, "sender");
        Objects.requireNonNull(viewer, "viewer");
        Objects.requireNonNull(rendered, "rendered");
        sender.sendMessage(parse(viewer, rendered));
    }

    private Component parse(PlayerRef viewer, String rendered) {
        TagResolver prefix = Placeholder.parsed("prefix", messages.resolve(viewer, PREFIX, Map.of()));
        return StyledText.render(rendered, prefix);
    }

    public static PlayerRef refOf(CommandSender sender) {
        return sender instanceof Player player ? BukkitRefs.toRef(player) : PlayerRef.system(sender.getName());
    }
}
