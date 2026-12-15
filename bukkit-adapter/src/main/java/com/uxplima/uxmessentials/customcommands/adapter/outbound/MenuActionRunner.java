package com.uxplima.uxmessentials.customcommands.adapter.outbound;

import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Supplier;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import com.uxplima.uxmessentials.customcommands.application.port.ActionRunner;
import com.uxplima.uxmessentials.customcommands.domain.ActionChain;
import com.uxplima.uxmessentials.customcommands.domain.ActionStep;
import com.uxplima.uxmessentials.customcommands.domain.ChainArguments;
import com.uxplima.uxmessentials.customcommands.domain.CommandLineArguments;
import com.uxplima.uxmessentials.shared.adapter.inbound.gui.menu.vocab.CommandActions;
import com.uxplima.uxmessentials.shared.adapter.outbound.LivePlayers;
import com.uxplima.uxmessentials.shared.adapter.outbound.action.ClickCommandRunner;
import com.uxplima.uxmessentials.shared.adapter.outbound.style.StyledText;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.message.TypedText;
import com.uxplima.uxmlib.menu.Menus;
import com.uxplima.uxmlib.menu.runtime.ActionArguments;
import com.uxplima.uxmlib.menu.spec.Ref;

public final class MenuActionRunner implements ActionRunner {

    private static final String CONSOLE_HEAD = "console";

    private static final String CONSOLE_RANDOM_HEAD = "console-random";

    private static final Set<String> CONSOLE_HEADS = Set.of(CONSOLE_HEAD, CONSOLE_RANDOM_HEAD);

    private static final Set<String> OP_HEADS = Set.of("command-as-op", "command-op");

    private static final String BROADCAST_HEAD = "broadcast";

    private static final String MESSAGE_HEAD = "message";

    private static final Set<String> CONSOLE_SAFE_HEADS =
            Set.of(CONSOLE_HEAD, CONSOLE_RANDOM_HEAD, BROADCAST_HEAD, MESSAGE_HEAD);

    private static final Pattern ARGUMENT = Pattern.compile("%(?:args|arg_([^%\\s]+))%");

    private static final Set<String> STYLED_TEXT_HEADS =
            Set.of(BROADCAST_HEAD, MESSAGE_HEAD, "message-to", "whisper", "action-bar", "actionbar", "title", "toast");

    private static final String JSON_HEAD = "broadcast-json";

    private static final String LEGACY_HEAD = "broadcast-legacy";

    private static final String VALUE = "value";

    private final Menus menus;
    private final ClickCommandRunner commands;
    private final Scheduler scheduler;
    private final Logger log;
    private final Supplier<PrivilegedActions> policy;

    public MenuActionRunner(
            Menus menus,
            ClickCommandRunner commands,
            Scheduler scheduler,
            Logger log,
            Supplier<PrivilegedActions> policy) {
        this.menus = Objects.requireNonNull(menus, "menus");
        this.commands = Objects.requireNonNull(commands, "commands");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.log = Objects.requireNonNull(log, "log");
        this.policy = Objects.requireNonNull(policy, "policy");
    }

    public record PrivilegedActions(boolean console, boolean op, boolean audit) {

        public static PrivilegedActions defaults() {
            return new PrivilegedActions(true, false, true);
        }
    }

    @Override
    public void run(PlayerRef actor, ActionChain chain, ChainArguments arguments) {
        Objects.requireNonNull(actor, "actor");
        Objects.requireNonNull(chain, "chain");
        Objects.requireNonNull(arguments, "arguments");
        PrivilegedActions allowed = policy.get();
        if (actor.isSystem()) {
            runAsSystem(actor, chain, arguments, allowed);
            return;
        }
        for (ActionStep step : chain.steps()) {
            Map<String, String> source = sourceFor(head(step.token()), arguments);
            String token = withoutLeadingSpace(expand(step.token(), source));
            Map<String, String> values = forStep(head(step.token()), source);
            if (!permitted(token, allowed)) {
                log.warn(
                        "skipping the '{}' action for {}: it is disabled in modules/customcommands/config.conf",
                        head(token),
                        actor.name());
                continue;
            }
            audit(token, actor, allowed);
            String head = head(token);
            if (CONSOLE_HEADS.contains(head) || OP_HEADS.contains(head)) {
                runPrivileged(actor, head, withEngineTokens(value(token), values), step.offset());
                continue;
            }
            Ref ref = Ref.parse(token);
            Map<String, String> engine = escapesTyped(head) ? source : values;
            if (step.offset().isZero()) {
                LivePlayers.of(actor).ifPresent(live -> menus.execute(live, ref, engine));
            } else {
                scheduler.asyncAfter(
                        step.offset(), () -> LivePlayers.of(actor).ifPresent(live -> menus.execute(live, ref, engine)));
            }
        }
    }

    private void runAsSystem(PlayerRef actor, ActionChain chain, ChainArguments arguments, PrivilegedActions allowed) {
        for (ActionStep step : chain.steps()) {
            String token = expand(step.token(), sourceFor(head(step.token()), arguments));
            String head = head(token);
            if (!permitted(token, allowed)) {
                log.warn(
                        "skipping the '{}' action for {}: it is disabled in modules/customcommands/config.conf",
                        head,
                        actor.name());
                continue;
            }
            if (!CONSOLE_SAFE_HEADS.contains(head)) {
                log.info("skipping the '{}' action of a console run: it needs a player", head);
                continue;
            }
            audit(token, actor, allowed);
            Runnable effect = () -> dispatchAsSystem(head, value(token));
            if (step.offset().isZero()) {
                scheduler.onGlobal(effect);
            } else {
                scheduler.asyncAfter(step.offset(), () -> scheduler.onGlobal(effect));
            }
        }
    }

    private static String withEngineTokens(String value, Map<String, String> values) {
        return ActionArguments.resolve(Map.of(VALUE, value), values).getOrDefault(VALUE, value);
    }

    private void runPrivileged(PlayerRef actor, String head, String value, Duration offset) {
        if (CONSOLE_HEADS.contains(head)) {
            Runnable console = () -> onGlobalThread(() -> runAsConsole(head, value));
            if (offset.isZero()) {
                scheduler.onEntity(actor, console);
            } else {
                scheduler.asyncAfter(offset, () -> scheduler.onGlobal(() -> runAsConsole(head, value)));
            }
            return;
        }
        Runnable asOp = () -> LivePlayers.of(actor).ifPresent(live -> runAsOp(live, value));
        if (offset.isZero()) {
            scheduler.onEntity(actor, asOp);
        } else {
            scheduler.laterEntity(actor, offset, asOp);
        }
    }

    private void onGlobalThread(Runnable task) {
        if (scheduler.onGlobalThread()) {
            task.run();
        } else {
            scheduler.onGlobal(task);
        }
    }

    private void runAsConsole(String head, String value) {
        String command = CONSOLE_RANDOM_HEAD.equals(head) ? CommandActions.pickRandom(value) : value;
        String bare = CommandActions.stripSlash(command);
        if (!bare.isEmpty()) {
            commands.runAsConsole(bare);
        }
    }

    private void runAsOp(Player player, String value) {
        String bare = CommandActions.stripSlash(value);
        if (!bare.isEmpty()) {
            commands.runAsPlayerOp(player, bare);
        }
    }

    private void dispatchAsSystem(String head, String value) {
        if (value.isBlank()) {
            return;
        }
        switch (head) {
            case CONSOLE_HEAD, CONSOLE_RANDOM_HEAD -> runAsConsole(head, value);
            case BROADCAST_HEAD -> Bukkit.broadcast(StyledText.render(value));
            case MESSAGE_HEAD -> Bukkit.getConsoleSender().sendMessage(StyledText.render(value));
            default -> {}
        }
    }

    private static String withoutLeadingSpace(String token) {
        int colon = token.indexOf(':');
        return colon < 0
                ? token
                : token.substring(0, colon + 1) + token.substring(colon + 1).stripLeading();
    }

    private static String value(String token) {
        int colon = token.indexOf(':');
        return colon < 0 ? "" : token.substring(colon + 1).strip();
    }

    private static String expand(String token, Map<String, String> arguments) {
        if (token.indexOf('%') < 0) {
            return token;
        }
        String head = head(token);
        Matcher matcher = ARGUMENT.matcher(token);
        StringBuilder out = new StringBuilder(token.length() + 16);
        while (matcher.find()) {
            String name = matcher.group(1);
            String value = name == null ? arguments.getOrDefault("args", "") : arguments.get(name);
            String inserted = value == null ? matcher.group() : asTextFor(head, value);
            matcher.appendReplacement(out, Matcher.quoteReplacement(inserted));
        }
        matcher.appendTail(out);
        return out.toString();
    }

    private static Map<String, String> sourceFor(String head, ChainArguments arguments) {
        return CommandLineArguments.lineOf(head).map(arguments::forLine).orElseGet(arguments::typed);
    }

    private static boolean escapesTyped(String head) {
        return STYLED_TEXT_HEADS.contains(head) || JSON_HEAD.equals(head) || LEGACY_HEAD.equals(head);
    }

    private static Map<String, String> forStep(String head, Map<String, String> arguments) {
        Map<String, String> ready = new LinkedHashMap<>();
        arguments.forEach((name, value) -> ready.put(name, asTextFor(head, value)));
        return ready;
    }

    private static String asTextFor(String head, String value) {
        if (STYLED_TEXT_HEADS.contains(head)) {
            return StyledText.escape(value);
        }
        if (JSON_HEAD.equals(head)) {
            return TypedText.asJsonString(value);
        }
        if (LEGACY_HEAD.equals(head)) {
            return TypedText.withoutLegacyCodes(value);
        }
        return value;
    }

    private static boolean permitted(String token, PrivilegedActions allowed) {
        String head = head(token);
        if (CONSOLE_HEADS.contains(head)) {
            return allowed.console();
        }
        if (OP_HEADS.contains(head)) {
            return allowed.op();
        }
        return true;
    }

    private void audit(String token, PlayerRef actor, PrivilegedActions allowed) {
        String head = head(token);
        if (!allowed.audit() || (!CONSOLE_HEADS.contains(head) && !OP_HEADS.contains(head))) {
            return;
        }
        log.info("custom command action '{}' run for {}", head, actor.name());
    }

    private static String head(String token) {
        int colon = token.indexOf(':');
        String head = colon < 0 ? token : token.substring(0, colon);
        return head.strip().toLowerCase(Locale.ROOT);
    }
}
