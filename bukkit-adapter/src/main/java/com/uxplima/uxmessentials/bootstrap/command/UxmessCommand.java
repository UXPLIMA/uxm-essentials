package com.uxplima.uxmessentials.bootstrap.command;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.stream.Collectors;

import org.bukkit.command.CommandSender;
import org.bukkit.command.ConsoleCommandSender;

import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.tree.LiteralCommandNode;
import com.uxplima.uxmessentials.shared.adapter.inbound.command.CommandFeedback;
import com.uxplima.uxmessentials.shared.adapter.inbound.command.CommandRegistration;
import com.uxplima.uxmessentials.shared.application.health.HealthCheck;
import com.uxplima.uxmessentials.shared.application.health.HealthReport;
import com.uxplima.uxmessentials.shared.application.health.HealthStatus;
import com.uxplima.uxmessentials.shared.application.health.RepairResult;
import com.uxplima.uxmessentials.shared.application.health.RepairStatus;
import com.uxplima.uxmessentials.shared.application.health.RepairableHealthCheck;
import com.uxplima.uxmessentials.shared.application.message.TrustedMarkup;
import com.uxplima.uxmessentials.shared.application.module.FeatureModule;
import com.uxplima.uxmessentials.shared.application.module.ModuleId;
import com.uxplima.uxmessentials.shared.application.module.ModuleRegistry;
import com.uxplima.uxmessentials.shared.application.permission.SharedPermissions;
import com.uxplima.uxmessentials.shared.application.port.ConfigStore;
import com.uxplima.uxmessentials.shared.application.port.Messages;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.application.reload.ReloadReport;
import com.uxplima.uxmessentials.shared.application.reload.ReloadResult;
import com.uxplima.uxmessentials.shared.application.reload.ReloadStatus;
import com.uxplima.uxmessentials.shared.application.reload.ReloadTask;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.message.DoctorMessageKey;
import com.uxplima.uxmessentials.shared.domain.message.MessageKey;
import com.uxplima.uxmessentials.shared.domain.message.MessageLine;
import com.uxplima.uxmessentials.shared.domain.message.ReloadMessageKey;
import com.uxplima.uxmessentials.shared.domain.message.SharedMessageKey;
import com.uxplima.uxmlib.command.Args;
import com.uxplima.uxmlib.command.Gate;
import com.uxplima.uxmlib.command.Sender;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
public final class UxmessCommand implements CommandRegistration, AutoCloseable {

    private static final String ROOT_LITERAL = "uxmess";
    private static final List<String> ALIASES = List.of("uxmessentials", "uxe");
    private static final String DESCRIPTION = "uxmEssentials administration root.";

    private static final String PERMISSION_ADMIN = SharedPermissions.ADMIN;
    private static final String PERMISSION_RELOAD = SharedPermissions.ADMIN_RELOAD;
    private static final String PERMISSION_DOCTOR_REPAIR = SharedPermissions.ADMIN_DOCTOR_REPAIR;

    private static final String IMPORT_ARGUMENTS = "<source> [--dry-run]";

    private static final String CHECK_NAMES = "admin.doctor.check.";

    private final ModuleRegistry registry;

    private final ConfigStore config;
    private final MigrationImportNode importNode;
    private final GuiSubcommand guiNode;
    private final PermissionsSubcommand permissionsNode;
    private final PlaceholdersSubcommand placeholdersNode;
    private final Scheduler scheduler;
    private final List<HealthCheck> healthChecks;
    private final List<ReloadTask> reloadTasks;
    private final AtomicBoolean reloadInProgress = new AtomicBoolean();
    private final AtomicBoolean doctorInProgress = new AtomicBoolean();
    private final AtomicBoolean closed = new AtomicBoolean();
    private final CommandFeedback feedback;
    private final Messages messages;

    public UxmessCommand(
            ModuleRegistry registry,
            ConfigStore config,
            MigrationImportNode importNode,
            GuiSubcommand guiNode,
            PermissionsSubcommand permissionsNode,
            PlaceholdersSubcommand placeholdersNode,
            Scheduler scheduler,
            List<HealthCheck> healthChecks,
            List<ReloadTask> reloadTasks,
            Messages messages) {
        this.registry = Objects.requireNonNull(registry, "registry");
        this.config = Objects.requireNonNull(config, "config");
        this.importNode = Objects.requireNonNull(importNode, "importNode");
        this.guiNode = Objects.requireNonNull(guiNode, "guiNode");
        this.permissionsNode = Objects.requireNonNull(permissionsNode, "permissionsNode");
        this.placeholdersNode = Objects.requireNonNull(placeholdersNode, "placeholdersNode");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.healthChecks = List.copyOf(Objects.requireNonNull(healthChecks, "healthChecks"));
        this.reloadTasks = List.copyOf(Objects.requireNonNull(reloadTasks, "reloadTasks"));
        this.messages = Objects.requireNonNull(messages, "messages");
        this.feedback = new CommandFeedback(messages);
    }

    @Override
    public LiteralCommandNode<CommandSourceStack> build() {
        return Commands.literal(ROOT_LITERAL)
                .requires(Gate.permission(PERMISSION_ADMIN))
                .executes(this::runHelp)
                .then(Commands.literal("status").executes(this::runStatus))
                .then(doctorNode())
                .then(Commands.literal("help").executes(this::runHelp))
                .then(guiNode.build())
                .then(reloadNode())
                .then(importNode.build())
                .then(permissionsNode.build())
                .then(placeholdersNode.build())
                .build();
    }

    private com.mojang.brigadier.builder.LiteralArgumentBuilder<CommandSourceStack> doctorNode() {
        return Commands.literal("doctor")
                .executes(this::runDoctor)
                .then(Commands.literal("repair")
                        .requires(Gate.permission(PERMISSION_DOCTOR_REPAIR))
                        .executes(this::runRepairPreview)
                        .then(Commands.literal("confirm").executes(this::runRepairConfirmed)));
    }

    @Override
    public String description() {
        return DESCRIPTION;
    }

    @Override
    public List<String> aliases() {
        return ALIASES;
    }

    @Override
    public java.util.Optional<Command<CommandSourceStack>> guiRoot() {
        return java.util.Optional.of(guiNode.opener());
    }

    private com.mojang.brigadier.builder.LiteralArgumentBuilder<CommandSourceStack> reloadNode() {
        return Commands.literal("reload")
                .requires(Gate.permission(PERMISSION_RELOAD))
                .executes(this::runReloadAll)
                .then(Commands.argument("module", Args.token())
                        .suggests((context, builder) -> {
                            String remaining = builder.getRemainingLowerCase();
                            registry.all().stream()
                                    .map(module -> module.id().value())
                                    .filter(id -> id.startsWith(remaining))
                                    .forEach(builder::suggest);
                            return builder.buildFuture();
                        })
                        .executes(this::runReloadOne));
    }

    private int runStatus(CommandContext<CommandSourceStack> ctx) {
        CommandSender sender = Sender.audience(ctx.getSource());
        feedback.send(sender, SharedMessageKey.ADMIN_STATUS_HEADER);
        List<FeatureModule> modules = registry.all();
        if (modules.isEmpty()) {
            feedback.send(sender, SharedMessageKey.ADMIN_STATUS_NONE);
            return Command.SINGLE_SUCCESS;
        }
        for (FeatureModule module : modules) {
            sendModuleLine(sender, module);
        }
        return Command.SINGLE_SUCCESS;
    }

    private int runDoctor(CommandContext<CommandSourceStack> ctx) {
        CommandSender sender = Sender.audience(ctx.getSource());
        if (closed.get()) {
            feedback.send(sender, SharedMessageKey.ADMIN_CLOSED);
            return 0;
        }
        if (!doctorInProgress.compareAndSet(false, true)) {
            feedback.send(sender, SharedMessageKey.ADMIN_DOCTOR_BUSY);
            return 0;
        }
        feedback.send(sender, SharedMessageKey.ADMIN_DOCTOR_HEADER);
        feedback.send(sender, SharedMessageKey.ADMIN_DOCTOR_RUNNING);
        try {
            scheduler.async(() -> {
                if (closed.get()) {
                    doctorInProgress.set(false);
                    return;
                }
                HealthReport report = HealthReport.run(healthChecks);
                scheduleDoctorRender(() -> renderReport(sender, report));
            });
        } catch (RuntimeException schedulingFailure) {
            doctorInProgress.set(false);
            throw schedulingFailure;
        }
        return Command.SINGLE_SUCCESS;
    }

    private int runRepairPreview(CommandContext<CommandSourceStack> ctx) {
        CommandSender sender = Sender.audience(ctx.getSource());
        feedback.send(sender, SharedMessageKey.ADMIN_REPAIR_HEADER);
        feedback.send(sender, SharedMessageKey.ADMIN_REPAIR_PREVIEW);
        return Command.SINGLE_SUCCESS;
    }

    private int runRepairConfirmed(CommandContext<CommandSourceStack> ctx) {
        CommandSender sender = Sender.audience(ctx.getSource());
        if (closed.get()) {
            feedback.send(sender, SharedMessageKey.ADMIN_CLOSED);
            return 0;
        }
        if (!doctorInProgress.compareAndSet(false, true)) {
            feedback.send(sender, SharedMessageKey.ADMIN_DOCTOR_BUSY);
            return 0;
        }
        feedback.send(sender, SharedMessageKey.ADMIN_REPAIR_HEADER);
        feedback.send(sender, SharedMessageKey.ADMIN_REPAIR_STARTED);
        try {
            scheduler.async(() -> {
                if (closed.get()) {
                    doctorInProgress.set(false);
                    return;
                }
                List<RepairEntry> results = healthChecks.stream()
                        .filter(RepairableHealthCheck.class::isInstance)
                        .map(RepairableHealthCheck.class::cast)
                        .map(check -> new RepairEntry(check.name(), check.repairSafely()))
                        .toList();
                scheduleDoctorRender(() -> renderRepairs(sender, results));
            });
        } catch (RuntimeException schedulingFailure) {
            doctorInProgress.set(false);
            throw schedulingFailure;
        }
        return Command.SINGLE_SUCCESS;
    }

    private void scheduleDoctorRender(Runnable render) {
        try {
            scheduler.onGlobal(() -> {
                try {
                    if (!closed.get()) {
                        render.run();
                    }
                } finally {
                    doctorInProgress.set(false);
                }
            });
        } catch (RuntimeException schedulingFailure) {
            doctorInProgress.set(false);
            throw schedulingFailure;
        }
    }

    private void renderReport(CommandSender sender, HealthReport report) {
        for (HealthReport.Entry entry : report.entries()) {
            sendCheckLine(sender, entry);
        }
        if (report.hasFailure()) {
            feedback.send(sender, SharedMessageKey.ADMIN_DOCTOR_FAILURE);
        }
        long ok = healthCount(report, HealthStatus.OK);
        long warn = healthCount(report, HealthStatus.WARN);
        long failed = healthCount(report, HealthStatus.FAIL);
        String result = failed > 0 ? "FAILED" : warn > 0 ? "WARN" : "SUCCESS";
        summary(sender, MessageLine.of(DoctorMessageKey.SUMMARY, "ok", ok, "warn", warn, "failed", failed));
        result(sender, result + " command=doctor ok=" + ok + " warn=" + warn + " failed=" + failed);
    }

    private static long healthCount(HealthReport report, HealthStatus status) {
        return report.entries().stream()
                .filter(entry -> entry.result().status() == status)
                .count();
    }

    private void renderRepairs(CommandSender sender, List<RepairEntry> entries) {
        for (RepairEntry entry : entries) {
            SharedMessageKey key =
                    switch (entry.result().status()) {
                        case REPAIRED -> SharedMessageKey.ADMIN_CHECK_REPAIRED;
                        case UNCHANGED -> SharedMessageKey.ADMIN_CHECK_UNCHANGED;
                        case FAILED -> SharedMessageKey.ADMIN_CHECK_FAIL;
                    };
            checkLine(
                    sender, key, checkName(sender, entry.name()), entry.result().lines());
        }
        long repaired = repairCount(entries, RepairStatus.REPAIRED);
        long unchanged = repairCount(entries, RepairStatus.UNCHANGED);
        long failed = repairCount(entries, RepairStatus.FAILED);
        summary(
                sender,
                MessageLine.of(
                        DoctorMessageKey.REPAIR_SUMMARY,
                        "repaired",
                        repaired,
                        "unchanged",
                        unchanged,
                        "failed",
                        failed));
        String result = failed > 0 ? "FAILED" : "SUCCESS";
        result(
                sender,
                result + " command=doctor.repair repaired=" + repaired + " unchanged=" + unchanged + " failed="
                        + failed);
    }

    private static long repairCount(List<RepairEntry> entries, RepairStatus status) {
        return entries.stream()
                .filter(entry -> entry.result().status() == status)
                .count();
    }

    private void sendCheckLine(CommandSender sender, HealthReport.Entry entry) {
        SharedMessageKey key =
                switch (entry.result().status()) {
                    case OK -> SharedMessageKey.ADMIN_CHECK_OK;
                    case WARN -> SharedMessageKey.ADMIN_CHECK_WARN;
                    case FAIL -> SharedMessageKey.ADMIN_CHECK_FAIL;
                };
        checkLine(sender, key, checkName(sender, entry.name()), entry.result().lines());
    }

    private String checkName(CommandSender sender, String name) {
        return messages.fragment(CommandFeedback.refOf(sender), () -> CHECK_NAMES + name, Map.of());
    }

    private void checkLine(CommandSender sender, SharedMessageKey key, String name, List<MessageLine> lines) {
        PlayerRef viewer = CommandFeedback.refOf(sender);
        String message = lines.stream()
                .map(line -> messages.resolve(viewer, line.key(), line.args()))
                .collect(Collectors.joining("; "));
        feedback.send(sender, key, Map.of("name", name, "message", TrustedMarkup.of(message)));
    }

    private void summary(CommandSender sender, MessageLine line) {
        String text = messages.fragment(CommandFeedback.refOf(sender), line.key(), line.args());
        feedback.send(sender, SharedMessageKey.ADMIN_LINE, Map.of("line", text));
    }

    private void result(CommandSender sender, String summary) {
        if (sender instanceof ConsoleCommandSender) {
            feedback.send(sender, SharedMessageKey.ADMIN_RESULT, Map.of("line", resultLine(summary)));
        }
    }

    private static String resultLine(String summary) {
        return "Result: " + summary;
    }

    private int runHelp(CommandContext<CommandSourceStack> ctx) {
        CommandSender sender = Sender.audience(ctx.getSource());
        feedback.send(sender, SharedMessageKey.ADMIN_HELP_HEADER);
        feedback.send(sender, SharedMessageKey.ADMIN_HELP_STATUS);
        feedback.send(sender, SharedMessageKey.ADMIN_HELP_DOCTOR);
        feedback.send(sender, SharedMessageKey.ADMIN_HELP_HELP);
        feedback.send(sender, SharedMessageKey.ADMIN_HELP_GUI);
        feedback.send(sender, SharedMessageKey.ADMIN_HELP_RELOAD);
        feedback.send(sender, SharedMessageKey.ADMIN_HELP_IMPORT, Map.of("args", IMPORT_ARGUMENTS));
        feedback.send(sender, SharedMessageKey.ADMIN_HELP_PERMISSIONS);
        feedback.send(sender, SharedMessageKey.ADMIN_HELP_PLACEHOLDERS);
        return Command.SINGLE_SUCCESS;
    }

    private int runReloadAll(CommandContext<CommandSourceStack> ctx) {
        return runReload(Sender.audience(ctx.getSource()), null);
    }

    private int runReloadOne(CommandContext<CommandSourceStack> ctx) {
        CommandSender sender = Sender.audience(ctx.getSource());
        String requested = ctx.getArgument("module", String.class);
        FeatureModule module = resolve(requested);
        if (module == null) {
            feedback.send(sender, SharedMessageKey.ADMIN_RELOAD_UNKNOWN, Map.of("module", requested));
            return 0;
        }
        return runReload(sender, module.id());
    }

    private int runReload(CommandSender sender, @Nullable ModuleId only) {
        if (closed.get()) {
            feedback.send(sender, SharedMessageKey.ADMIN_CLOSED);
            return 0;
        }
        if (!reloadInProgress.compareAndSet(false, true)) {
            feedback.send(sender, SharedMessageKey.ADMIN_RELOAD_BUSY);
            return 0;
        }
        feedback.send(sender, SharedMessageKey.ADMIN_RELOAD_HEADER);
        feedback.send(sender, SharedMessageKey.ADMIN_RELOAD_STARTED);
        long startedNanos = System.nanoTime();
        Map<ModuleId, Boolean> enabledBefore = enabledStates();
        try {
            scheduler.async(() -> {
                if (closed.get()) {
                    reloadInProgress.set(false);
                    return;
                }
                ReloadReport report = withRestartBoundCoverage(
                        withStructuralChanges(ReloadReport.run(reloadTasks, only), enabledBefore, only), only);
                long elapsedMillis = (System.nanoTime() - startedNanos) / 1_000_000L;
                try {
                    scheduler.onGlobal(() -> {
                        try {
                            if (!closed.get()) {
                                renderReload(sender, report, elapsedMillis);
                            }
                        } finally {
                            reloadInProgress.set(false);
                        }
                    });
                } catch (RuntimeException schedulingFailure) {
                    reloadInProgress.set(false);
                    throw schedulingFailure;
                }
            });
        } catch (RuntimeException schedulingFailure) {
            reloadInProgress.set(false);
            throw schedulingFailure;
        }
        return Command.SINGLE_SUCCESS;
    }

    private Map<ModuleId, Boolean> enabledStates() {
        Map<ModuleId, Boolean> states = new LinkedHashMap<>();
        for (FeatureModule module : registry.all()) {
            states.put(module.id(), module.enabled(config));
        }
        return Map.copyOf(states);
    }

    private ReloadReport withStructuralChanges(
            ReloadReport report, Map<ModuleId, Boolean> enabledBefore, @Nullable ModuleId only) {
        List<ReloadReport.Entry> entries = new ArrayList<>(report.entries());
        for (FeatureModule module : registry.all()) {
            if (only != null && !only.equals(module.id())) {
                continue;
            }
            Boolean before = enabledBefore.get(module.id());
            boolean after = module.enabled(config);
            if (before != null && before.booleanValue() != after) {
                entries.add(new ReloadReport.Entry(
                        module.id().value(), ReloadResult.restartRequired(ReloadMessageKey.CHANGED)));
            }
        }
        return new ReloadReport(entries);
    }

    private ReloadReport withRestartBoundCoverage(ReloadReport report, @Nullable ModuleId only) {
        if (only != null) {
            return report;
        }
        long waiting = registry.all().stream()
                .filter(module -> module.enabled(config))
                .filter(module -> reloadTasks.stream()
                        .noneMatch(task -> task.module()
                                .filter(id -> id.equals(module.id()))
                                .isPresent()))
                .count();
        if (waiting == 0) {
            return report;
        }
        List<ReloadReport.Entry> entries = new ArrayList<>(report.entries());
        entries.add(new ReloadReport.Entry(
                "modules", ReloadResult.restartRequired(ReloadMessageKey.WAITING, "count", waiting)));
        return new ReloadReport(entries);
    }

    private void renderReload(CommandSender sender, ReloadReport report, long elapsedMillis) {
        for (ReloadReport.Entry entry : report.entries()) {
            SharedMessageKey key =
                    switch (entry.result().status()) {
                        case APPLIED -> SharedMessageKey.ADMIN_CHECK_OK;
                        case RESTART_REQUIRED -> SharedMessageKey.ADMIN_CHECK_RESTART;
                        case FAILED -> SharedMessageKey.ADMIN_CHECK_FAIL;
                    };
            MessageKey part = ReloadMessageKey.part(entry.name()).orElse(null);
            String name =
                    part == null ? entry.name() : messages.fragment(CommandFeedback.refOf(sender), part, Map.of());
            checkLine(sender, key, name, List.of(entry.result().line()));
        }
        if (report.hasFailure()) {
            feedback.send(sender, SharedMessageKey.ADMIN_RELOAD_FAILURE);
        }
        long applied = count(report, ReloadStatus.APPLIED);
        long restart = count(report, ReloadStatus.RESTART_REQUIRED);
        long failed = count(report, ReloadStatus.FAILED);
        feedback.send(
                sender,
                SharedMessageKey.ADMIN_RELOAD_SUMMARY,
                Map.of(
                        "applied", String.valueOf(applied),
                        "restart", String.valueOf(restart),
                        "failed", String.valueOf(failed),
                        "ms", String.valueOf(elapsedMillis)));
        String result = failed > 0 ? "FAILED" : restart > 0 ? "RESTART_REQUIRED" : "SUCCESS";
        result(
                sender,
                result + " command=reload applied=" + applied + " restart=" + restart + " failed=" + failed
                        + " elapsedMs=" + elapsedMillis);
    }

    private static long count(ReloadReport report, ReloadStatus status) {
        return report.entries().stream()
                .filter(entry -> entry.result().status() == status)
                .count();
    }

    private void sendModuleLine(CommandSender sender, FeatureModule module) {
        SharedMessageKey key =
                module.enabled(config) ? SharedMessageKey.ADMIN_STATUS_ON : SharedMessageKey.ADMIN_STATUS_OFF;
        feedback.send(sender, key, Map.of("module", module.id().value()));
    }

    private @Nullable FeatureModule resolve(String requested) {
        try {
            return registry.byId(ModuleId.of(requested)).orElse(null);
        } catch (IllegalArgumentException invalidId) {
            return null;
        }
    }

    @Override
    public void close() {
        closed.set(true);
    }

    private record RepairEntry(String name, RepairResult result) {}
}
