package com.uxplima.uxmessentials.shared.adapter.inbound.command;

import java.util.Map;
import java.util.Objects;

import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import com.uxplima.uxmessentials.shared.adapter.outbound.BukkitRefs;
import com.uxplima.uxmessentials.shared.adapter.outbound.style.StyledText;
import com.uxplima.uxmessentials.shared.application.port.Messages;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.message.SharedMessageKey;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class CommandUsage {

    private CommandUsage() {}

    public static void send(Messages messages, CommandSender sender, String command, String usage, String english) {
        Objects.requireNonNull(messages, "messages");
        Objects.requireNonNull(sender, "sender");
        Objects.requireNonNull(command, "command");
        Objects.requireNonNull(usage, "usage");
        Objects.requireNonNull(english, "english");
        PlayerRef reader =
                sender instanceof Player player ? BukkitRefs.toRef(player) : PlayerRef.system(sender.getName());
        String described = CommandDescriptions.of(messages, reader, root(command), english);
        Map<String, String> placeholders = Map.of(
                "command", command,
                "usage", usage,
                "description", described);
        String rendered = messages.resolve(reader, SharedMessageKey.COMMAND_USAGE, placeholders);
        sender.sendMessage(StyledText.render(rendered));
    }

    private static String root(String command) {
        int space = command.indexOf(' ');
        return space < 0 ? command : command.substring(0, space);
    }
}
