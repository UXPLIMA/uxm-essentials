package com.uxplima.uxmessentials.bossbar.adapter;

import java.nio.file.Path;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Supplier;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.Listener;
import org.bukkit.plugin.Plugin;

import com.uxplima.uxmessentials.bossbar.adapter.inbound.command.BossBarCommand;
import com.uxplima.uxmessentials.bossbar.adapter.inbound.listener.BossBarConnectionListener;
import com.uxplima.uxmessentials.bossbar.adapter.outbound.BossBarAnnouncements;
import com.uxplima.uxmessentials.bossbar.adapter.outbound.BossBarRenderTask;
import com.uxplima.uxmessentials.bossbar.adapter.outbound.BossBarRenderer;
import com.uxplima.uxmessentials.bossbar.adapter.outbound.PdcBossBarVisibilityStore;
import com.uxplima.uxmessentials.bossbar.adapter.outbound.RemainingTime;
import com.uxplima.uxmessentials.bossbar.application.ToggleBossBars;
import com.uxplima.uxmessentials.bossbar.application.port.BossBarVisibilityStore;
import com.uxplima.uxmessentials.bossbar.domain.BossBarConfig;
import com.uxplima.uxmessentials.shared.adapter.inbound.command.CommandRegistration;
import com.uxplima.uxmessentials.shared.adapter.outbound.BukkitRefs;
import com.uxplima.uxmessentials.shared.adapter.outbound.hud.AnimationRegistry;
import com.uxplima.uxmessentials.shared.application.message.Notifier;
import com.uxplima.uxmessentials.shared.application.module.KernelPorts;
import com.uxplima.uxmessentials.shared.application.module.ModuleContext;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class BossBarWiring {

    private static final String MODULE_DIR = "modules/bossbar";

    private BossBarWiring() {}

    public static Wired wire(Plugin plugin, ModuleContext ctx) {
        Objects.requireNonNull(plugin, "plugin");
        Objects.requireNonNull(ctx, "ctx");
        KernelPorts kernel = ctx.kernel();
        Path dir = plugin.getDataFolder().toPath().resolve(MODULE_DIR);
        BossBarSettings settings = new BossBarSettings(dir, kernel.log());
        AtomicBoolean running = new AtomicBoolean(true);

        PdcBossBarVisibilityStore visibility = new PdcBossBarVisibilityStore(plugin, settings::hiddenByDefault);
        AnimationRegistry animations = new AnimationRegistry(settings.animations());
        BossBarAnnouncements announcements = new BossBarAnnouncements();
        RemainingTime remaining = new RemainingTime(kernel.messages());
        BossBarRenderer renderer =
                new BossBarRenderer(settings::bars, visibility, animations, announcements, remaining, Instant::now);
        BossBarRenderTask renderTask = new BossBarRenderTask(
                kernel.scheduler(), renderer, animations, kernel.log(), settings::refreshInterval, running::get);
        ToggleBossBars toggle =
                new ToggleBossBars(visibility, new Notifier(kernel.messages(), kernel.messageSink()), kernel.events());

        List<CommandRegistration> commands = List.of(new BossBarCommand(
                toggle,
                renderer,
                announcements,
                settings::bars,
                renderTask::refreshNow,
                remaining,
                Instant::now,
                kernel.scheduler(),
                kernel.messages()));
        List<Listener> listeners = List.of(new BossBarConnectionListener(renderer, announcements, kernel.scheduler()));
        Runnable reload = () -> {
            settings.reload();
            animations.replace(settings.animations());
            renderTask.refreshNow();
        };
        return new Wired(
                commands,
                listeners,
                renderer,
                renderTask,
                running,
                kernel.scheduler(),
                reload,
                visibility,
                toggle,
                announcements,
                settings::bars);
    }

    public record Wired(
            List<CommandRegistration> commands,
            List<Listener> listeners,
            BossBarRenderer renderer,
            BossBarRenderTask renderTask,
            AtomicBoolean running,
            Scheduler scheduler,
            Runnable reload,
            BossBarVisibilityStore visibility,
            ToggleBossBars toggle,
            BossBarAnnouncements announcements,
            Supplier<BossBarConfig> bars) {

        public Wired {
            commands = List.copyOf(commands);
            listeners = List.copyOf(listeners);
            Objects.requireNonNull(renderer, "renderer");
            Objects.requireNonNull(renderTask, "renderTask");
            Objects.requireNonNull(running, "running");
            Objects.requireNonNull(scheduler, "scheduler");
            Objects.requireNonNull(reload, "reload");
            Objects.requireNonNull(visibility, "visibility");
            Objects.requireNonNull(toggle, "toggle");
            Objects.requireNonNull(announcements, "announcements");
            Objects.requireNonNull(bars, "bars");
        }

        public void startBackgroundWork() {
            renderTask.start();
            renderTask.refreshNow();
        }

        public void stop() {
            running.set(false);
            scheduler.onGlobal(() -> {
                for (Player player : Bukkit.getOnlinePlayers()) {
                    PlayerRef ref = BukkitRefs.toRef(player);
                    scheduler.onEntity(ref, () -> {
                        Player live = Bukkit.getPlayer(ref.uuid());
                        if (live != null && live.isOnline()) {
                            renderer.clear(live);
                        }
                    });
                }
            });
        }
    }
}
