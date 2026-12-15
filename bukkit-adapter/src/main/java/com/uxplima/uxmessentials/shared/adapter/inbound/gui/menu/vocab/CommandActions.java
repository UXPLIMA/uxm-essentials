package com.uxplima.uxmessentials.shared.adapter.inbound.gui.menu.vocab;

import java.util.List;
import java.util.Objects;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Consumer;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;

import com.google.common.base.Splitter;
import com.uxplima.uxmessentials.shared.adapter.outbound.action.ClickCommandRunner;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmlib.menu.binding.MenuBindings;
import com.uxplima.uxmlib.menu.runtime.MenuActionContext;

public final class CommandActions {

    private CommandActions() {}

    public static void register(
            MenuBindings bindings,
            ClickCommandRunner commandRunner,
            boolean allowConsole,
            boolean allowOp,
            Logger log) {
        Objects.requireNonNull(bindings, "bindings");
        Objects.requireNonNull(commandRunner, "commandRunner");
        Objects.requireNonNull(log, "log");
        Consumer<MenuActionContext> chat = safe("chat-as-player", log, CommandActions::chatAsPlayer);
        bindings.action("chat-as-player", chat);
        bindings.action("chat", chat);
        Consumer<MenuActionContext> commandAsOp =
                gated("command-as-op", allowOp, "allow-op", log, ctx -> runAsOp(ctx, commandRunner));
        bindings.action("command-as-op", commandAsOp);
        bindings.action("command-op", commandAsOp);
        bindings.action("commandevent", safe("commandevent", log, CommandActions::commandEvent));
        bindings.action("command-random", safe("command-random", log, ctx -> commandRandom(ctx, commandRunner)));
        bindings.action(
                "console-random",
                gated("console-random", allowConsole, "allow-console", log, ctx -> consoleRandom(ctx, commandRunner)));
    }

    private static Consumer<MenuActionContext> safe(String action, Logger log, Consumer<MenuActionContext> body) {
        return ctx -> {
            try {
                body.accept(ctx);
            } catch (RuntimeException failure) {
                log.warn("event=menu_command_action_failed action={} value={}", action, ctx.arg());
            }
        };
    }

    private static Consumer<MenuActionContext> gated(
            String action, boolean allowed, String flag, Logger log, Consumer<MenuActionContext> body) {
        if (allowed) {
            return safe(action, log, body);
        }
        return ctx ->
                log.warn("menu {} action is disabled (custommenus.{}=false); ignored: {}", action, flag, ctx.arg());
    }

    private static void chatAsPlayer(MenuActionContext ctx) {
        String message = ctx.arg();
        if (message.isBlank()) {
            return;
        }
        ctx.player().chat(message);
    }

    private static void runAsOp(MenuActionContext ctx, ClickCommandRunner runner) {
        String command = stripSlash(ctx.arg());
        if (command.isBlank()) {
            return;
        }
        runner.runAsPlayerOp(ctx.player(), command);
    }

    private static void commandEvent(MenuActionContext ctx) {
        String command = stripSlash(ctx.arg());
        if (command.isBlank()) {
            return;
        }
        Player player = ctx.player();
        PlayerCommandPreprocessEvent event = new PlayerCommandPreprocessEvent(player, "/" + command);
        Bukkit.getPluginManager().callEvent(event);
        if (event.isCancelled()) {
            return;
        }
        player.performCommand(stripSlash(event.getMessage()));
    }

    private static void commandRandom(MenuActionContext ctx, ClickCommandRunner runner) {
        String choice = pickRandom(ctx.arg());
        if (choice.isEmpty()) {
            return;
        }
        runner.runAsPlayer(ctx.player(), stripSlash(choice));
    }

    private static void consoleRandom(MenuActionContext ctx, ClickCommandRunner runner) {
        String choice = pickRandom(ctx.arg());
        if (choice.isEmpty()) {
            return;
        }
        runner.runAsConsole(stripSlash(choice));
    }

    public static String pickRandom(String value) {
        List<String> choices = choices(value);
        if (choices.isEmpty()) {
            return "";
        }
        return choices.get(ThreadLocalRandom.current().nextInt(choices.size()));
    }

    public static List<String> choices(String value) {
        return Splitter.on(';').trimResults().omitEmptyStrings().splitToList(value);
    }

    public static String stripSlash(String command) {
        String trimmed = command.strip();
        return trimmed.startsWith("/") ? trimmed.substring(1) : trimmed;
    }
}
