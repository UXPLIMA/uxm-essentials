package com.uxplima.uxmessentials.custommenus.adapter.inbound.command;

import java.util.List;
import java.util.Objects;

import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.tree.LiteralCommandNode;
import com.uxplima.uxmessentials.custommenus.domain.CustomMenusMessageKey;
import com.uxplima.uxmessentials.shared.adapter.inbound.command.ArgumentNodes;
import com.uxplima.uxmessentials.shared.adapter.inbound.command.CatalogGate;
import com.uxplima.uxmessentials.shared.adapter.inbound.command.CommandFeedback;
import com.uxplima.uxmessentials.shared.adapter.inbound.command.CommandRegistration;
import com.uxplima.uxmessentials.shared.adapter.inbound.command.PlayerArgument;
import com.uxplima.uxmessentials.shared.adapter.outbound.permission.CatalogPermissionCheck;
import com.uxplima.uxmessentials.shared.adapter.outbound.style.StyledText;
import com.uxplima.uxmessentials.shared.application.port.Messages;
import com.uxplima.uxmessentials.shared.domain.message.SharedMessageKey;
import com.uxplima.uxmlib.command.Sender;
import com.uxplima.uxmlib.menu.Menus;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class MenuOpenCommand implements CommandRegistration {

    private final Menus menus;
    private final String menuId;
    private final OpenCommandSpec spec;
    private final CommandFeedback feedback;

    public MenuOpenCommand(Menus menus, String menuId, OpenCommandSpec spec, Messages messages) {
        this.menus = Objects.requireNonNull(menus, "menus");
        this.menuId = Objects.requireNonNull(menuId, "menuId");
        this.spec = Objects.requireNonNull(spec, "spec");
        this.feedback = new CommandFeedback(Objects.requireNonNull(messages, "messages"));
    }

    @Override
    public LiteralCommandNode<CommandSourceStack> build() {
        LiteralArgumentBuilder<CommandSourceStack> literal = Commands.literal(spec.name());
        spec.permission().ifPresent(permission -> literal.requires(CatalogGate.permission(permission)));
        if (spec.arguments().isEmpty()) {
            return literal.executes(this::open).build();
        }
        return literal.then(ArgumentNodes.chain(spec.arguments(), this::open)).build();
    }

    @Override
    public List<String> aliases() {
        return spec.aliases();
    }

    @Override
    public boolean declared() {
        return false;
    }

    @Override
    public String description() {
        return spec.usage().orElseGet(() -> "Opens the " + menuId + " custom menu.");
    }

    private int open(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        CommandSender sender = Sender.audience(ctx.getSource());
        if (!(sender instanceof Player) && !spec.consoleAllowed()) {
            feedback.send(sender, CustomMenusMessageKey.MENU_CONSOLE_DENIED);
            return 0;
        }
        if (spec.permission().isPresent()
                && !CatalogPermissionCheck.has(sender, spec.permission().get())) {
            denyPermission(sender);
            return 0;
        }
        if (!(sender instanceof Player player)) {
            feedback.send(sender, SharedMessageKey.COMMAND_PLAYERS_ONLY);
            return 0;
        }
        ArgumentNodes.Reading reading = ArgumentNodes.read(ctx, spec.arguments());
        if (reading instanceof ArgumentNodes.Reading.Unmatched unmatched) {
            feedback.send(
                    sender, PlayerArgument.miss(ctx, unmatched.argument(), SharedMessageKey.COMMAND_UNKNOWN_PLAYER));
            return 0;
        }
        menus.open(player, menuId, null, 0, ((ArgumentNodes.Reading.Values) reading).values());
        return Command.SINGLE_SUCCESS;
    }

    private void denyPermission(CommandSender sender) {
        spec.denyMessage()
                .ifPresentOrElse(
                        line -> sender.sendMessage(StyledText.render(line)),
                        () -> feedback.send(sender, SharedMessageKey.COMMAND_NO_PERMISSION));
    }
}
