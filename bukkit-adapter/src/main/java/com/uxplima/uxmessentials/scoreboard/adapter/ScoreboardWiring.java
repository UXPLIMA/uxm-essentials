package com.uxplima.uxmessentials.scoreboard.adapter;

import java.nio.file.Path;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicBoolean;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.Listener;
import org.bukkit.plugin.Plugin;

import com.uxplima.uxmessentials.scoreboard.adapter.inbound.command.ScoreboardCommand;
import com.uxplima.uxmessentials.scoreboard.adapter.inbound.gui.ScoreboardSettingsView;
import com.uxplima.uxmessentials.scoreboard.adapter.inbound.listener.ScoreboardConnectionListener;
import com.uxplima.uxmessentials.scoreboard.adapter.outbound.PdcScoreboardVisibilityStore;
import com.uxplima.uxmessentials.scoreboard.adapter.outbound.ScoreboardOwnership;
import com.uxplima.uxmessentials.scoreboard.adapter.outbound.ScoreboardRenderTask;
import com.uxplima.uxmessentials.scoreboard.adapter.outbound.ScoreboardRenderer;
import com.uxplima.uxmessentials.scoreboard.application.ToggleScoreboard;
import com.uxplima.uxmessentials.scoreboard.application.port.ScoreboardVisibilityStore;
import com.uxplima.uxmessentials.shared.adapter.inbound.command.CommandRegistration;
import com.uxplima.uxmessentials.shared.adapter.inbound.gui.GuiLayouts;
import com.uxplima.uxmessentials.shared.adapter.inbound.gui.GuiText;
import com.uxplima.uxmessentials.shared.adapter.inbound.gui.HubTrail;
import com.uxplima.uxmessentials.shared.adapter.outbound.BukkitRefs;
import com.uxplima.uxmessentials.shared.adapter.outbound.hud.AnimationRegistry;
import com.uxplima.uxmessentials.shared.application.message.Notifier;
import com.uxplima.uxmessentials.shared.application.module.KernelPorts;
import com.uxplima.uxmessentials.shared.application.module.ModuleContext;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmlib.menu.Menus;
import com.uxplima.uxmlib.packet.scoreboard.internal.NmsScoreboardPackets;
import com.uxplima.uxmlib.pipeline.ChannelResolver;
import com.uxplima.uxmlib.pipeline.PacketSender;
import com.uxplima.uxmlib.scheduler.PaperScheduler;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class ScoreboardWiring {

    private static final String MODULE_DIR = "modules/scoreboard";

    private ScoreboardWiring() {}

    public static Wired wire(Plugin plugin, ModuleContext ctx, GuiLayouts guiLayouts, Menus menus, HubTrail hubTrail) {
        Objects.requireNonNull(plugin, "plugin");
        Objects.requireNonNull(ctx, "ctx");
        Objects.requireNonNull(guiLayouts, "guiLayouts");
        Objects.requireNonNull(menus, "menus");
        KernelPorts kernel = ctx.kernel();
        Path dir = plugin.getDataFolder().toPath().resolve(MODULE_DIR);
        ScoreboardSettings settings = new ScoreboardSettings(dir, kernel.log());
        AtomicBoolean running = new AtomicBoolean(true);

        ScoreboardVisibilityStore visibility = new PdcScoreboardVisibilityStore(plugin);
        AnimationRegistry animations = new AnimationRegistry(settings.animations());
        ChannelResolver channels = new ChannelResolver();
        ScoreboardRenderer renderer = new ScoreboardRenderer(
                new NmsScoreboardPackets(new PacketSender(channels)), visibility, settings::boards, animations);
        ScoreboardOwnership ownership = new ScoreboardOwnership(renderer, kernel.scheduler(), kernel.log(), channels);
        Notifier notifier = new Notifier(kernel.messages(), kernel.messageSink());
        ToggleScoreboard toggle = new ToggleScoreboard(visibility, notifier, kernel.events());
        ScoreboardRenderTask renderTask = new ScoreboardRenderTask(
                kernel.scheduler(), renderer, animations, kernel.log(), settings::refreshInterval, running::get);

        GuiText guiText = new GuiText(kernel.messages());
        ScoreboardSettingsView settingsView = new ScoreboardSettingsView(
                guiText,
                new PaperScheduler(plugin),
                guiLayouts,
                kernel.messages(),
                visibility,
                toggle,
                menus,
                hubTrail);

        List<CommandRegistration> commands = List.of(new ScoreboardCommand(
                toggle, renderer, kernel.scheduler(), kernel.messages(), settingsView, visibility));
        List<Listener> listeners = List.of(new ScoreboardConnectionListener(renderer, kernel.scheduler(), ownership));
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
                visibility,
                toggle,
                settingsView,
                kernel.scheduler(),
                ownership,
                reload);
    }

    public record Wired(
            List<CommandRegistration> commands,
            List<Listener> listeners,
            ScoreboardRenderer renderer,
            ScoreboardRenderTask renderTask,
            AtomicBoolean running,
            ScoreboardVisibilityStore visibility,
            ToggleScoreboard toggle,
            ScoreboardSettingsView settingsView,
            Scheduler scheduler,
            ScoreboardOwnership ownership,
            Runnable reload) {

        public Wired {
            commands = List.copyOf(commands);
            listeners = List.copyOf(listeners);
            Objects.requireNonNull(renderer, "renderer");
            Objects.requireNonNull(renderTask, "renderTask");
            Objects.requireNonNull(running, "running");
            Objects.requireNonNull(visibility, "visibility");
            Objects.requireNonNull(toggle, "toggle");
            Objects.requireNonNull(settingsView, "settingsView");
            Objects.requireNonNull(scheduler, "scheduler");
            Objects.requireNonNull(ownership, "ownership");
            Objects.requireNonNull(reload, "reload");
        }

        public void startBackgroundWork() {
            scheduler.onGlobal(() -> {
                for (Player player : Bukkit.getOnlinePlayers()) {
                    ownership.inject(player);
                }
            });
            renderTask.start();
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
                            ownership.eject(live);
                        }
                    });
                }
            });
        }
    }
}
