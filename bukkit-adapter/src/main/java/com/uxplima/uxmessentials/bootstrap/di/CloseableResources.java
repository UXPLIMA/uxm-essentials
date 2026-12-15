package com.uxplima.uxmessentials.bootstrap.di;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Objects;
import java.util.function.Supplier;
import java.util.logging.Level;
import java.util.logging.Logger;

import org.bukkit.event.Listener;

import com.uxplima.uxmessentials.shared.adapter.inbound.command.CatalogBinding;
import com.uxplima.uxmessentials.shared.adapter.inbound.command.CommandRegistration;
import com.uxplima.uxmessentials.shared.adapter.inbound.command.GateBinding;
import com.uxplima.uxmessentials.shared.adapter.inbound.command.GuiRootBinding;
import com.uxplima.uxmessentials.shared.adapter.inbound.command.LocaleBinding;
import com.uxplima.uxmessentials.shared.adapter.inbound.command.UsageBinding;
import com.uxplima.uxmessentials.shared.adapter.inbound.window.FormReportingScreen;
import com.uxplima.uxmessentials.shared.adapter.outbound.action.ServerConnector;
import com.uxplima.uxmessentials.shared.adapter.outbound.bedrock.ProxyBedrock;
import com.uxplima.uxmessentials.shared.adapter.outbound.currency.Currencies;
import com.uxplima.uxmessentials.shared.adapter.outbound.style.EngineTheme;
import com.uxplima.uxmessentials.shared.application.port.PlayerDataStore;
import com.uxplima.uxmessentials.shared.application.reload.ReloadTask;
import com.uxplima.uxmessentials.worlds.adapter.outbound.WorldGeneratorResolver;
import com.uxplima.uxmlib.bedrock.BedrockDetector;
import com.uxplima.uxmlib.bedrock.BedrockScreen;
import com.uxplima.uxmlib.hook.Integrations;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
public final class CloseableResources implements AutoCloseable {

    private final Deque<Runnable> stopHooks = new ArrayDeque<>();
    private final List<CommandRegistration> commands = new ArrayList<>();
    private final List<Listener> listeners = new ArrayList<>();
    private final List<ReloadTask> reloadTasks = new ArrayList<>();
    private final Logger log;
    private boolean closed;
    private @Nullable LocaleBinding localeBinding;
    private @Nullable CatalogBinding catalogBinding;
    private @Nullable GuiRootBinding guiRootBinding;
    private @Nullable UsageBinding usageBinding;
    private @Nullable GateBinding gateBinding;
    private @Nullable WorldGeneratorResolver worldGeneratorResolver;
    private @Nullable WorldPhase worldPhase;
    private @Nullable Integrations hooks;
    private @Nullable Currencies currencies;
    private @Nullable Supplier<List<String>> menuNames;
    private @Nullable PlayerDataStore playerData;
    private @Nullable ServerConnector serverConnector;
    private @Nullable BedrockDetector bedrock;
    private @Nullable BedrockScreen bedrockScreen;
    private @Nullable ProxyBedrock proxyBedrock;
    private @Nullable FormReportingScreen menuForms;

    private @Nullable EngineTheme engineTheme;

    public CloseableResources(Logger log) {
        this.log = Objects.requireNonNull(log, "log");
    }

    CloseableResources() {
        this(silentLogger());
    }

    private static Logger silentLogger() {
        Logger logger = Logger.getLogger(CloseableResources.class.getName() + ".silent");
        logger.setUseParentHandlers(false);
        return logger;
    }

    public void onClose(Runnable hook) {
        stopHooks.push(Objects.requireNonNull(hook, "hook"));
    }

    public void addCommand(CommandRegistration command) {
        commands.add(Objects.requireNonNull(command, "command"));
    }

    public void addListener(Listener listener) {
        listeners.add(Objects.requireNonNull(listener, "listener"));
    }

    public void addReloadTask(ReloadTask task) {
        reloadTasks.add(Objects.requireNonNull(task, "task"));
    }

    public List<ReloadTask> reloadTasks() {
        return List.copyOf(reloadTasks);
    }

    public void gateBinding(GateBinding binding) {
        this.gateBinding = binding;
    }

    public void localeBinding(LocaleBinding binding) {
        this.localeBinding = Objects.requireNonNull(binding, "binding");
    }

    public void catalogBinding(CatalogBinding binding) {
        this.catalogBinding = Objects.requireNonNull(binding, "binding");
    }

    public void guiRootBinding(GuiRootBinding binding) {
        this.guiRootBinding = Objects.requireNonNull(binding, "binding");
    }

    public void usageBinding(UsageBinding binding) {
        this.usageBinding = Objects.requireNonNull(binding, "binding");
    }

    public void worldGeneratorResolver(WorldGeneratorResolver resolver) {
        this.worldGeneratorResolver = Objects.requireNonNull(resolver, "resolver");
    }

    public @Nullable WorldGeneratorResolver worldGeneratorResolver() {
        return worldGeneratorResolver;
    }

    public void worldPhase(WorldPhase phase) {
        this.worldPhase = Objects.requireNonNull(phase, "phase");
    }

    public WorldPhase worldPhase() {
        WorldPhase phase = this.worldPhase;
        if (phase == null) {
            throw new IllegalStateException("the world phase is set at the top of PluginModule.wire; "
                    + "a caller reached it before that, which means the wiring order changed");
        }
        return phase;
    }

    public void hooks(Integrations resolved) {
        this.hooks = Objects.requireNonNull(resolved, "resolved");
    }

    public @Nullable Integrations hooks() {
        return hooks;
    }

    public void currencies(Currencies resolved) {
        this.currencies = Objects.requireNonNull(resolved, "resolved");
    }

    public @Nullable Currencies currencies() {
        return currencies;
    }

    public void menuNames(Supplier<List<String>> names) {
        this.menuNames = Objects.requireNonNull(names, "names");
    }

    public @Nullable Supplier<List<String>> menuNames() {
        return menuNames;
    }

    public void playerData(PlayerDataStore resolved) {
        this.playerData = Objects.requireNonNull(resolved, "resolved");
    }

    public @Nullable PlayerDataStore playerData() {
        return playerData;
    }

    public void serverConnector(ServerConnector resolved) {
        this.serverConnector = Objects.requireNonNull(resolved, "resolved");
    }

    public @Nullable ServerConnector serverConnector() {
        return serverConnector;
    }

    public void bedrock(BedrockDetector resolved) {
        this.bedrock = Objects.requireNonNull(resolved, "resolved");
    }

    public @Nullable BedrockDetector bedrock() {
        return bedrock;
    }

    public void bedrockScreen(BedrockScreen resolved) {
        this.bedrockScreen = Objects.requireNonNull(resolved, "resolved");
    }

    public @Nullable BedrockScreen bedrockScreen() {
        return bedrockScreen;
    }

    public void proxyBedrock(ProxyBedrock relay) {
        this.proxyBedrock = Objects.requireNonNull(relay, "relay");
    }

    public @Nullable ProxyBedrock proxyBedrock() {
        return proxyBedrock;
    }

    public void menuForms(FormReportingScreen resolved) {
        this.menuForms = Objects.requireNonNull(resolved, "resolved");
    }

    public @Nullable FormReportingScreen menuForms() {
        return menuForms;
    }

    public void engineTheme(EngineTheme resolved) {
        this.engineTheme = Objects.requireNonNull(resolved, "resolved");
    }

    public @Nullable EngineTheme engineTheme() {
        return engineTheme;
    }

    List<CommandRegistration> registered() {
        return List.copyOf(commands);
    }

    public List<CommandRegistration> commands() {
        CatalogBinding catalog = this.catalogBinding;
        List<CommandRegistration> resolved =
                catalog == null ? List.copyOf(commands) : catalog.apply(List.copyOf(commands));
        GuiRootBinding guiRoot = this.guiRootBinding;
        if (guiRoot != null) {
            resolved = resolved.stream().map(guiRoot::wrap).toList();
        }
        UsageBinding usage = this.usageBinding;
        if (usage != null) {
            resolved = resolved.stream().map(usage::wrap).toList();
        }
        GateBinding gates = this.gateBinding;
        if (gates != null) {
            resolved = resolved.stream().map(gates::wrap).toList();
        }
        LocaleBinding binding = this.localeBinding;
        if (binding == null) {
            return resolved;
        }
        return resolved.stream()
                .map(binding::wrap)
                .map(CommandRegistration.class::cast)
                .toList();
    }

    public List<Listener> listeners() {
        return List.copyOf(listeners);
    }

    @Override
    public void close() {
        if (closed) {
            return;
        }
        closed = true;
        while (!stopHooks.isEmpty()) {
            runGuarded(stopHooks.pop());
        }
        commands.clear();
        listeners.clear();
        reloadTasks.clear();
        localeBinding = null;
        catalogBinding = null;
        guiRootBinding = null;
        usageBinding = null;
        worldGeneratorResolver = null;
        hooks = null;
        currencies = null;
        playerData = null;
        serverConnector = null;
        bedrock = null;
        bedrockScreen = null;
        menuForms = null;
    }

    private void runGuarded(Runnable hook) {
        try {
            hook.run();
        } catch (RuntimeException failure) {
            log.log(Level.SEVERE, "event=module_teardown_failed", failure);
        }
    }

    record Scope(int stopHooks, int commands, int listeners) {}

    Scope openScope() {
        return new Scope(stopHooks.size(), commands.size(), listeners.size());
    }

    void rollbackTo(Scope scope) {
        while (stopHooks.size() > scope.stopHooks()) {
            runGuarded(stopHooks.pop());
        }
        while (commands.size() > scope.commands()) {
            commands.remove(commands.size() - 1);
        }
        while (listeners.size() > scope.listeners()) {
            listeners.remove(listeners.size() - 1);
        }
    }
}
