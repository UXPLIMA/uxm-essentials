package com.uxplima.uxmessentials.customcommands.adapter;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.atomic.AtomicReference;

import org.bukkit.event.Listener;

import com.uxplima.uxmessentials.customcommands.adapter.inbound.command.CreateWizard;
import com.uxplima.uxmessentials.customcommands.adapter.inbound.command.CustomCommandCommand;
import com.uxplima.uxmessentials.customcommands.adapter.inbound.command.CustomCommandRegistration;
import com.uxplima.uxmessentials.customcommands.adapter.inbound.command.WizardPrompt;
import com.uxplima.uxmessentials.customcommands.adapter.inbound.listener.CommandWarmupTracker;
import com.uxplima.uxmessentials.customcommands.adapter.outbound.CurrenciesCommandFee;
import com.uxplima.uxmessentials.customcommands.adapter.outbound.MenuActionRunner;
import com.uxplima.uxmessentials.customcommands.adapter.outbound.MenuRequirementCheck;
import com.uxplima.uxmessentials.customcommands.adapter.outbound.MessageRunFeedback;
import com.uxplima.uxmessentials.customcommands.adapter.outbound.TrackingCommandWarmups;
import com.uxplima.uxmessentials.customcommands.application.CustomCommandsConfig;
import com.uxplima.uxmessentials.customcommands.application.RunCustomCommand;
import com.uxplima.uxmessentials.customcommands.application.port.CommandFee;
import com.uxplima.uxmessentials.customcommands.domain.ChainDepth;
import com.uxplima.uxmessentials.customcommands.domain.CustomCommand;
import com.uxplima.uxmessentials.shared.adapter.inbound.command.CommandFeedback;
import com.uxplima.uxmessentials.shared.adapter.inbound.command.CommandRegistration;
import com.uxplima.uxmessentials.shared.adapter.outbound.action.BukkitClickCommandRunner;
import com.uxplima.uxmessentials.shared.adapter.outbound.currency.Currencies;
import com.uxplima.uxmessentials.shared.application.module.ModuleContext;
import com.uxplima.uxmlib.menu.Menus;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class CustomCommandsWiring {

    private static final String DEFINITIONS_DIRECTORY = "commands/custom";

    private CustomCommandsWiring() {}

    public record Wired(List<CommandRegistration> commands, List<Listener> listeners) {

        public Wired {
            commands = List.copyOf(Objects.requireNonNull(commands, "commands"));
            listeners = List.copyOf(Objects.requireNonNull(listeners, "listeners"));
        }
    }

    public static Wired wire(
            ModuleContext ctx, Menus menus, Currencies currencies, Path dataFolder, WizardPrompt prompt) {
        Objects.requireNonNull(ctx, "ctx");
        Objects.requireNonNull(menus, "menus");
        Objects.requireNonNull(currencies, "currencies");
        Objects.requireNonNull(dataFolder, "dataFolder");
        Objects.requireNonNull(prompt, "prompt");
        CustomCommandsConfig config =
                CustomCommandsConfig.from(ctx.config(), ctx.kernel().log());
        Path directory = dataFolder.resolve(DEFINITIONS_DIRECTORY);
        CustomCommandLoader loader = new CustomCommandLoader(ctx.kernel().log());
        CustomCommandLoader.LoadResult initial = loader.loadFrom(directory, config.chainLimits());
        AtomicReference<CustomCommandLoader.LoadResult> state = new AtomicReference<>(initial);

        CommandFee fee = new CurrenciesCommandFee(currencies, config::currency);
        MenuActionRunner actions = new MenuActionRunner(
                menus,
                new BukkitClickCommandRunner(),
                ctx.kernel().scheduler(),
                ctx.kernel().log(),
                () -> new MenuActionRunner.PrivilegedActions(
                        config.allowConsoleActions(), config.allowOpActions(), config.logPrivilegedActions()));
        CommandWarmupTracker warmups = new CommandWarmupTracker();
        RunCustomCommand runner = new RunCustomCommand(
                ctx.kernel().permissions(),
                ctx.kernel().cooldowns(),
                new TrackingCommandWarmups(
                        ctx.kernel().warmups(), warmups, ctx.kernel().playerLocator()),
                actions,
                new MenuRequirementCheck(menus),
                fee,
                config.onBackendMissing(),
                new MessageRunFeedback(ctx.kernel().messages(), ctx.kernel().messageSink(), fee),
                new ChainDepth(config.maxChainDepth()),
                ctx.kernel().log());

        List<CommandRegistration> commands = new ArrayList<>();
        for (CustomCommand command : initial.catalog().commands()) {
            String id = command.id().value();
            commands.add(new CustomCommandRegistration(
                    command,
                    initial.argumentSpecs().getOrDefault(id, List.of()),
                    runner,
                    () -> Objects.requireNonNull(state.get(), "state")
                            .catalog()
                            .byId(id)
                            .orElse(command),
                    new CommandFeedback(ctx.kernel().messages())));
        }
        CreateWizard wizard = new CreateWizard(
                prompt,
                directory,
                () -> Set.copyOf(
                        Objects.requireNonNull(state.get(), "state").catalog().ids()),
                new CommandFeedback(ctx.kernel().messages()),
                id -> state.set(loader.loadFrom(directory, config.chainLimits())),
                ctx.kernel().log());
        commands.add(new CustomCommandCommand(
                state,
                () -> loader.loadFrom(directory, config.chainLimits()),
                id -> loader.loadOne(directory.resolve(id + ".conf"), config.chainLimits()),
                runner,
                ctx.kernel().scheduler(),
                ctx.kernel().messages(),
                wizard,
                id -> delete(directory, id, state, loader, config)));
        return new Wired(commands, List.of(warmups));
    }

    private static String delete(
            Path directory,
            String id,
            AtomicReference<CustomCommandLoader.LoadResult> state,
            CustomCommandLoader loader,
            CustomCommandsConfig config) {
        try {
            if (!Files.deleteIfExists(directory.resolve(id + ".conf"))) {
                return "no file named '" + id + ".conf'";
            }
        } catch (IOException failure) {
            return String.valueOf(failure.getMessage());
        }
        state.set(loader.loadFrom(directory, config.chainLimits()));
        return "";
    }
}
