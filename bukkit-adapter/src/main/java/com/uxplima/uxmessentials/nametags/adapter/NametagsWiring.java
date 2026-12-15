package com.uxplima.uxmessentials.nametags.adapter;

import java.nio.file.Path;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicBoolean;

import org.bukkit.event.Listener;
import org.bukkit.plugin.Plugin;

import com.uxplima.uxmessentials.communication.adapter.outbound.ChatMetaSources;
import com.uxplima.uxmessentials.nametags.adapter.inbound.listener.NametagLifecycleListener;
import com.uxplima.uxmessentials.nametags.adapter.outbound.NametagRenderTask;
import com.uxplima.uxmessentials.nametags.adapter.outbound.PacketNametagPresenter;
import com.uxplima.uxmessentials.nametags.application.port.NametagVanish;
import com.uxplima.uxmessentials.shared.adapter.inbound.command.CommandRegistration;
import com.uxplima.uxmessentials.shared.adapter.outbound.hud.AnimationRegistry;
import com.uxplima.uxmessentials.shared.adapter.outbound.hud.ReaderText;
import com.uxplima.uxmessentials.shared.adapter.outbound.team.PlayerTeamCoordinator;
import com.uxplima.uxmessentials.shared.application.module.KernelPorts;
import com.uxplima.uxmessentials.shared.application.module.ModuleContext;
import com.uxplima.uxmlib.nametag.NametagPackets;
import com.uxplima.uxmlib.nametag.NametagRenderer;
import com.uxplima.uxmlib.nametag.internal.NmsNametagPackets;
import com.uxplima.uxmlib.pipeline.ChannelResolver;
import com.uxplima.uxmlib.pipeline.PacketSender;
import com.uxplima.uxmlib.scheduler.PaperScheduler;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class NametagsWiring {

    private static final String MODULE_DIR = "modules/nametags";

    private NametagsWiring() {}

    public static Wired wire(Plugin plugin, ModuleContext ctx, NametagVanish vanish, PlayerTeamCoordinator teams) {
        Objects.requireNonNull(plugin, "plugin");
        Objects.requireNonNull(ctx, "ctx");
        Objects.requireNonNull(vanish, "vanish");
        Objects.requireNonNull(teams, "teams");
        KernelPorts kernel = ctx.kernel();
        Path dir = plugin.getDataFolder().toPath().resolve(MODULE_DIR);
        NametagSettings settings = new NametagSettings(dir, kernel.log());
        AtomicBoolean running = new AtomicBoolean(true);

        AnimationRegistry animations = new AnimationRegistry(settings.animations());

        NametagPackets packets = new NmsNametagPackets(new PacketSender(new ChannelResolver()));
        NametagRenderer libRenderer = new NametagRenderer(packets, new PaperScheduler(plugin));

        PacketNametagPresenter presenter = new PacketNametagPresenter(
                settings::formats,
                libRenderer,
                animations,
                vanish,
                settings::refreshInterval,
                teams,
                settings::hideVanillaName,
                ReaderText.forServer(ChatMetaSources.affixes(plugin.getServer())));
        NametagRenderTask renderTask = new NametagRenderTask(
                kernel.scheduler(), presenter, animations, kernel.log(), settings::refreshInterval, running::get);
        Runnable reload = () -> {
            settings.reload();
            animations.replace(settings.animations());
            renderTask.refreshNow();
        };

        List<CommandRegistration> commands = List.of();
        List<Listener> listeners = List.of(new NametagLifecycleListener(presenter, kernel.scheduler()));
        return new Wired(commands, listeners, presenter, renderTask, running, reload);
    }

    public record Wired(
            List<CommandRegistration> commands,
            List<Listener> listeners,
            PacketNametagPresenter presenter,
            NametagRenderTask renderTask,
            AtomicBoolean running,
            Runnable reload) {

        public Wired {
            commands = List.copyOf(commands);
            listeners = List.copyOf(listeners);
            Objects.requireNonNull(presenter, "presenter");
            Objects.requireNonNull(renderTask, "renderTask");
            Objects.requireNonNull(running, "running");
            Objects.requireNonNull(reload, "reload");
        }

        public void startBackgroundWork() {
            renderTask.start();
        }

        public void stop() {
            running.set(false);
            presenter.removeAll();
        }
    }
}
