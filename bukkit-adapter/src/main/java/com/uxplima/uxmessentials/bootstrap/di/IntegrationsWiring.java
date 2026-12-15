package com.uxplima.uxmessentials.bootstrap.di;

import java.time.Duration;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

import org.bukkit.plugin.java.JavaPlugin;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;

import com.uxplima.uxmessentials.persistence.runtime.Persistence;
import com.uxplima.uxmessentials.shared.adapter.outbound.event.InProcessDomainEventPublisher;
import com.uxplima.uxmessentials.shared.adapter.outbound.hud.HudText;
import com.uxplima.uxmessentials.shared.adapter.outbound.mapmarker.MapMarkersWiring;
import com.uxplima.uxmessentials.shared.adapter.outbound.serverlinks.ServerLinksApplier;
import com.uxplima.uxmessentials.shared.adapter.outbound.serverlinks.ServerLinksConfig;
import com.uxplima.uxmessentials.shared.adapter.outbound.style.StyledText;
import com.uxplima.uxmessentials.shared.adapter.outbound.update.UpdateCheckSettings;
import com.uxplima.uxmessentials.shared.application.module.KernelPorts;
import com.uxplima.uxmessentials.shared.application.permission.SharedPermissions;
import com.uxplima.uxmessentials.shared.application.port.ConfigStore;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.application.port.Messages;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.message.SharedMessageKey;
import com.uxplima.uxmlib.scheduler.PaperScheduler;
import com.uxplima.uxmlib.scheduler.Scheduler;
import com.uxplima.uxmlib.scheduler.TaskHandle;
import com.uxplima.uxmlib.update.JsonUrlReleaseProvider;
import com.uxplima.uxmlib.update.UpdateAnnouncement;
import com.uxplima.uxmlib.update.UpdateChecker;
import com.uxplima.uxmlib.update.UpdateNotifier;
import com.uxplima.uxmlib.update.UpdateOutcome;
import org.jspecify.annotations.NullMarked;

@NullMarked
final class IntegrationsWiring {

    private IntegrationsWiring() {}

    private static final String UPDATE_NOTIFY_PERMISSION = SharedPermissions.UPDATE_NOTIFY;

    private static UpdateAnnouncement updateAnnouncement(Messages messages) {
        PlayerRef server = PlayerRef.system("update");
        return (pluginName, currentVersion, release) -> StyledText.render(messages.resolve(
                        server,
                        SharedMessageKey.ADMIN_UPDATE_AVAILABLE,
                        Map.of(
                                "name", pluginName,
                                "current", currentVersion,
                                "latest", release.version())))
                .appendSpace()
                .append(StyledText.render(messages.resolve(server, SharedMessageKey.ADMIN_UPDATE_OPEN, Map.of()))
                        .clickEvent(ClickEvent.openUrl(release.url())));
    }

    static Wired wire(
            JavaPlugin plugin, ConfigStore config, KernelPorts kernel, Persistence persistence, WorldPhase worlds) {
        Objects.requireNonNull(plugin, "plugin");
        Objects.requireNonNull(config, "config");
        Objects.requireNonNull(kernel, "kernel");
        Objects.requireNonNull(persistence, "persistence");
        Objects.requireNonNull(worlds, "worlds");

        MapMarkersWiring.Markers markers = wireMapMarkers(plugin, config, kernel, persistence, worlds);
        return wireUpdateChecker(plugin, config, kernel).withMapMarkers(markers);
    }

    private static MapMarkersWiring.Markers wireMapMarkers(
            JavaPlugin plugin, ConfigStore config, KernelPorts kernel, Persistence persistence, WorldPhase worlds) {
        InProcessDomainEventPublisher events = (InProcessDomainEventPublisher) kernel.events();
        return MapMarkersWiring.wire(
                plugin.getServer(),
                config,
                persistence,
                kernel.scheduler(),
                events,
                draw -> worlds.run("map markers", draw),
                kernel.log());
    }

    static PauseLinks serverLinks(JavaPlugin plugin, KernelPorts kernel) {
        Objects.requireNonNull(plugin, "plugin");
        Objects.requireNonNull(kernel, "kernel");
        ServerLinksConfig config = new ServerLinksConfig(plugin.getDataFolder().toPath(), kernel.log());
        ServerLinksApplier applier = new ServerLinksApplier(
                plugin.getServer(), kernel.scheduler(), kernel.log(), IntegrationsWiring::label, HudText::languageOf);
        applier.apply(config.read());
        AutoCloseable languageWatch =
                kernel.scheduler().repeatGlobal(applier::resendWhereTheLanguageChanged, LANGUAGE_WATCH, LANGUAGE_WATCH);
        Runnable stop = () -> {
            try {
                languageWatch.close();
            } catch (Exception failure) {
                kernel.log().error("could not stop the pause-menu language watch", failure);
            }
        };
        return new PauseLinks(applier, () -> applier.reload(config.read()), stop);
    }

    private static Component label(UUID reader, String source) {
        return PlayerRef.SYSTEM_UUID.equals(reader)
                ? HudText.parse(HudText.lineForEverybody(source))
                : HudText.render(reader, source);
    }

    record PauseLinks(ServerLinksApplier applier, Runnable reload, Runnable stop) {
        PauseLinks {
            Objects.requireNonNull(applier, "applier");
            Objects.requireNonNull(reload, "reload");
            Objects.requireNonNull(stop, "stop");
        }
    }

    private static Wired wireUpdateChecker(JavaPlugin plugin, ConfigStore config, KernelPorts kernel) {
        UpdateCheckSettings settings = UpdateCheckSettings.from(config);
        if (!settings.enabled()) {
            return Wired.inert();
        }
        Scheduler scheduler = new PaperScheduler(plugin);
        UpdateChecker checker = new UpdateChecker(
                scheduler,
                new JsonUrlReleaseProvider(settings.sourceUrl()),
                plugin.getPluginMeta().getVersion());
        Runnable stop = settings.notifyOpsOnJoin()
                ? startWithJoinNotice(plugin, scheduler, checker, settings, kernel.messages())
                : startConsoleOnly(scheduler, checker, kernel.log(), settings);
        return new Wired(stop, () -> {});
    }

    private static Runnable startWithJoinNotice(
            JavaPlugin plugin,
            Scheduler scheduler,
            UpdateChecker checker,
            UpdateCheckSettings settings,
            Messages messages) {
        UpdateNotifier notifier =
                new UpdateNotifier(plugin, scheduler, checker, UPDATE_NOTIFY_PERMISSION, updateAnnouncement(messages));
        notifier.start(Duration.ZERO, settings.repeats() ? settings.interval() : DEFAULT_POLL_PERIOD);
        return notifier::stop;
    }

    private static Runnable startConsoleOnly(
            Scheduler scheduler, UpdateChecker checker, Logger log, UpdateCheckSettings settings) {
        if (!settings.repeats()) {
            poll(checker, log);
            return () -> {};
        }
        TaskHandle poll = scheduler.asyncTimer(Duration.ZERO, settings.interval(), handle -> poll(checker, log));
        return poll::cancel;
    }

    private static void poll(UpdateChecker checker, Logger log) {
        var ignored = checker.checkAndAnnounce(outcome -> announce(log, checker, outcome));
    }

    private static void announce(Logger log, UpdateChecker checker, UpdateOutcome outcome) {
        outcome.release()
                .ifPresent(release -> log.info(
                        "uxmEssentials update available: {} -> {}",
                        checker.currentVersion().toString(),
                        release.version()));
    }

    private static final Duration DEFAULT_POLL_PERIOD = Duration.ofHours(12);

    private static final Duration LANGUAGE_WATCH = Duration.ofSeconds(2);

    record Wired(Runnable stop, Runnable redrawMarkers) {
        Wired {
            Objects.requireNonNull(stop, "stop");
            Objects.requireNonNull(redrawMarkers, "redrawMarkers");
        }

        static Wired inert() {
            return new Wired(() -> {}, () -> {});
        }

        Wired withMapMarkers(MapMarkersWiring.Markers markers) {
            Objects.requireNonNull(markers, "markers");
            Runnable both = () -> {
                stop.run();
                markers.stop().run();
            };
            return new Wired(both, markers.redraw());
        }
    }
}
