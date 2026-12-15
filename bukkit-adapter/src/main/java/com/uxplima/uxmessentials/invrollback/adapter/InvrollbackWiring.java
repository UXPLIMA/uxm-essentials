package com.uxplima.uxmessentials.invrollback.adapter;

import java.nio.file.Path;
import java.time.Clock;
import java.util.List;
import java.util.Objects;

import org.bukkit.event.Listener;

import com.uxplima.uxmessentials.invrollback.adapter.inbound.command.InvrestoreCommand;
import com.uxplima.uxmessentials.invrollback.adapter.inbound.gui.SnapshotExporter;
import com.uxplima.uxmessentials.invrollback.adapter.inbound.gui.SnapshotListView;
import com.uxplima.uxmessentials.invrollback.adapter.inbound.gui.SnapshotPreviewView;
import com.uxplima.uxmessentials.invrollback.adapter.inbound.gui.SnapshotPreviewWindow;
import com.uxplima.uxmessentials.invrollback.adapter.inbound.gui.SnapshotRestorer;
import com.uxplima.uxmessentials.invrollback.adapter.inbound.gui.SnapshotTeleporter;
import com.uxplima.uxmessentials.invrollback.adapter.inbound.listener.KeptRestoreListener;
import com.uxplima.uxmessentials.invrollback.adapter.inbound.listener.SnapshotCaptureListener;
import com.uxplima.uxmessentials.invrollback.adapter.outbound.ListenerInvrollbackPlaceholders;
import com.uxplima.uxmessentials.invrollback.adapter.outbound.SnapshotPruneSweep;
import com.uxplima.uxmessentials.invrollback.application.CaptureSnapshot;
import com.uxplima.uxmessentials.invrollback.application.InvrollbackConfig;
import com.uxplima.uxmessentials.invrollback.application.PruneSnapshots;
import com.uxplima.uxmessentials.invrollback.application.RestoreSnapshot;
import com.uxplima.uxmessentials.invrollback.application.port.SnapshotRepository;
import com.uxplima.uxmessentials.persistence.invrollback.SnapshotRepositories;
import com.uxplima.uxmessentials.persistence.runtime.Persistence;
import com.uxplima.uxmessentials.shared.adapter.inbound.command.CommandRegistration;
import com.uxplima.uxmessentials.shared.adapter.inbound.gui.GuiText;
import com.uxplima.uxmessentials.shared.adapter.outbound.bus.Bus;
import com.uxplima.uxmessentials.shared.adapter.outbound.bus.RestoreSync;
import com.uxplima.uxmessentials.shared.adapter.outbound.papi.InvrollbackPlaceholders;
import com.uxplima.uxmessentials.shared.application.module.KernelPorts;
import com.uxplima.uxmessentials.shared.application.module.ModuleContext;
import com.uxplima.uxmlib.menu.Menus;
import com.uxplima.uxmlib.menu.binding.MenuBindings;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class InvrollbackWiring {

    private InvrollbackWiring() {}

    public static Wired wire(
            ModuleContext ctx,
            Persistence persistence,
            Bus bus,
            Menus menus,
            MenuBindings menuBindings,
            Path dataFolder) {
        Objects.requireNonNull(ctx, "ctx");
        Objects.requireNonNull(persistence, "persistence");
        Objects.requireNonNull(bus, "bus");
        Objects.requireNonNull(menus, "menus");
        Objects.requireNonNull(menuBindings, "menuBindings");
        Objects.requireNonNull(dataFolder, "dataFolder");
        InvrollbackConfig config = InvrollbackConfig.from(ctx.config());
        KernelPorts kernel = ctx.kernel();
        Clock clock = Clock.systemUTC();

        SnapshotRepository repository = SnapshotRepositories.jooq(persistence);
        CaptureSnapshot capture = new CaptureSnapshot(repository, config.maxPerPlayer());

        SnapshotCaptureListener captureListener = new SnapshotCaptureListener(
                capture,
                kernel.scheduler(),
                clock,
                config.captureOnDeath(),
                config.captureOnLogout(),
                config.includeEnderchest());

        RestoreSnapshot restore = new RestoreSnapshot(
                repository,
                capture,
                RestoreSync.pendingRestores(
                        SnapshotRepositories.pendingRestores(persistence), bus.publisher(), kernel.log()));
        SnapshotRestorer restorer = new SnapshotRestorer(
                restore, kernel.scheduler(), kernel.messages(), kernel.messageSink(), clock, kernel.events());
        bus.registry().register(RestoreSync.listener(restorer::applyKept, kernel.playerLookup()));
        SnapshotTeleporter teleporter =
                new SnapshotTeleporter(kernel.scheduler(), kernel.messages(), kernel.messageSink(), kernel.log());
        SnapshotExporter exporter = new SnapshotExporter(kernel.scheduler(), kernel.messages(), kernel.messageSink());
        SnapshotPreviewView preview = new SnapshotPreviewView(
                kernel.messages(),
                kernel.scheduler(),
                clock,
                new SnapshotPreviewWindow(menus, dataFolder, kernel.log()),
                restorer,
                teleporter,
                exporter);
        preview.register(menuBindings);
        SnapshotListView listView = new SnapshotListView(
                menus,
                new GuiText(kernel.messages()),
                kernel.scheduler(),
                kernel.messages(),
                kernel.messageSink(),
                repository,
                preview,
                clock);
        InvrestoreCommand command = new InvrestoreCommand(
                listView,
                exporter,
                teleporter,
                repository,
                kernel.playerLookup(),
                kernel.scheduler(),
                kernel.messages(),
                kernel.messageSink());

        PruneSnapshots prune = new PruneSnapshots(repository, config.retentionPolicy());
        boolean retentionOn = config.maxPerPlayer() > 0 || config.maxAgeDays() > 0;
        SnapshotPruneSweep sweep = new SnapshotPruneSweep(prune, kernel.scheduler(), clock, retentionOn);
        AutoCloseable sweepHandle = sweep.start();

        return new Wired(
                List.of(captureListener, new KeptRestoreListener(restorer)),
                List.of(command),
                repository,
                restorer,
                listView,
                () -> close(sweepHandle, kernel),
                new ListenerInvrollbackPlaceholders(captureListener));
    }

    private static void close(AutoCloseable sweepHandle, KernelPorts kernel) {
        try {
            sweepHandle.close();
        } catch (Exception closing) {
            kernel.log().error("failed to cancel the invrollback retention sweep", closing);
        }
    }

    public record Wired(
            List<Listener> listeners,
            List<CommandRegistration> commands,
            SnapshotRepository repository,
            SnapshotRestorer restorer,
            SnapshotListView listView,
            Runnable stop,
            InvrollbackPlaceholders placeholders) {
        public Wired {
            listeners = List.copyOf(listeners);
            commands = List.copyOf(commands);
            Objects.requireNonNull(repository, "repository");
            Objects.requireNonNull(restorer, "restorer");
            Objects.requireNonNull(listView, "listView");
            Objects.requireNonNull(stop, "stop");
            Objects.requireNonNull(placeholders, "placeholders");
        }
    }
}
