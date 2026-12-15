package com.uxplima.uxmessentials.commandcontrol.adapter;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import org.bukkit.Server;
import org.bukkit.entity.Player;
import org.bukkit.event.Listener;

import com.uxplima.uxmessentials.commandcontrol.adapter.inbound.listener.ChannelHideConnectionListener;
import com.uxplima.uxmessentials.commandcontrol.adapter.inbound.listener.ChannelHideListener;
import com.uxplima.uxmessentials.commandcontrol.adapter.inbound.listener.CommandGateListener;
import com.uxplima.uxmessentials.commandcontrol.adapter.inbound.listener.CommandNormalizationListener;
import com.uxplima.uxmessentials.commandcontrol.adapter.inbound.listener.CommandSpamListener;
import com.uxplima.uxmessentials.commandcontrol.adapter.inbound.listener.CommandVisibilityListener;
import com.uxplima.uxmessentials.commandcontrol.adapter.inbound.listener.PluginCommandsListener;
import com.uxplima.uxmessentials.commandcontrol.adapter.outbound.CommandPermissionView;
import com.uxplima.uxmessentials.commandcontrol.adapter.outbound.PlayerGroupSource;
import com.uxplima.uxmessentials.commandcontrol.adapter.outbound.PlayerGroupSources;
import com.uxplima.uxmessentials.commandcontrol.adapter.outbound.PluginCommandIndex;
import com.uxplima.uxmessentials.commandcontrol.adapter.outbound.ReflectiveChannelRegistrationRewriter;
import com.uxplima.uxmessentials.commandcontrol.application.CommandControlConfig;
import com.uxplima.uxmessentials.commandcontrol.domain.ChannelHidePolicy;
import com.uxplima.uxmessentials.shared.adapter.outbound.BukkitRefs;
import com.uxplima.uxmessentials.shared.adapter.outbound.hud.HudText;
import com.uxplima.uxmessentials.shared.application.module.KernelPorts;
import com.uxplima.uxmessentials.shared.application.module.ModuleContext;
import com.uxplima.uxmessentials.shared.application.permission.EnforcementPermissions;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmlib.pipeline.ChannelResolver;
import com.uxplima.uxmlib.pipeline.PacketListenerRegistry;
import com.uxplima.uxmlib.pipeline.PacketPipeline;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class CommandControlWiring {

    public static final String BYPASS_PERMISSION = EnforcementPermissions.COMMANDCONTROL_BYPASS;

    public static final String VIEW_PERMISSION = EnforcementPermissions.COMMANDCONTROL_VIEWPLUGINS;

    public static final String SPAM_BYPASS_PERMISSION = EnforcementPermissions.COMMANDCONTROL_SPAM_BYPASS;

    public static final String CHANNELHIDE_BYPASS_PERMISSION = EnforcementPermissions.COMMANDCONTROL_CHANNELHIDE_BYPASS;

    private CommandControlWiring() {}

    public static Wired wire(Server server, ModuleContext ctx) {
        Objects.requireNonNull(server, "server");
        Objects.requireNonNull(ctx, "ctx");
        KernelPorts kernel = ctx.kernel();
        CommandControlConfig config = CommandControlConfig.from(ctx.config());
        PluginCommandIndex pluginCommands = new PluginCommandIndex(server.getCommandMap());
        CommandControlState state = CommandControlState.of(config, pluginCommands::commandsOf);
        PlayerGroupSource groups = PlayerGroupSources.create(server);
        CommandPermissionView permissions = CommandPermissionView.backedBy(server.getCommandMap());

        List<Listener> listeners = new ArrayList<>();
        listeners.add(new PluginCommandsListener(state));
        listeners.add(new CommandNormalizationListener(state));
        listeners.add(new CommandSpamListener(
                () -> state.current().rateLimiter(), SPAM_BYPASS_PERMISSION, kernel.messages(), kernel.messageSink()));
        listeners.add(new CommandGateListener(state, groups, kernel.messages(), kernel.messageSink()));
        listeners.add(new CommandVisibilityListener(
                state,
                groups,
                permissions,
                BYPASS_PERMISSION,
                kernel.messages(),
                kernel.messageSink(),
                HudText::languageOf));
        ChannelHidePolicy channelHide = config.toChannelHidePolicy();
        if (channelHide.isEnabled()) {
            listeners.add(channelHideConnection(channelHide, kernel));
        }
        Runnable reload = () -> {
            CommandControlConfig reread = CommandControlConfig.from(ctx.config());
            kernel.scheduler().onGlobal(() -> {
                state.replace(reread);
                resendCommandLists(server, kernel.scheduler());
            });
        };
        return new Wired(List.copyOf(listeners), state, groups, reload);
    }

    private static void resendCommandLists(Server server, Scheduler scheduler) {
        for (Player player : server.getOnlinePlayers()) {
            scheduler.onEntity(BukkitRefs.toRef(player), player::updateCommands);
        }
    }

    public record Wired(
            List<Listener> listeners, CommandControlState state, PlayerGroupSource groups, Runnable reload) {

        public Wired {
            listeners = List.copyOf(listeners);
            Objects.requireNonNull(state, "state");
            Objects.requireNonNull(groups, "groups");
            Objects.requireNonNull(reload, "reload");
        }
    }

    private static Listener channelHideConnection(ChannelHidePolicy policy, KernelPorts kernel) {
        PacketListenerRegistry registry = new PacketListenerRegistry();
        PacketPipeline pipeline = new PacketPipeline(
                new ChannelResolver(),
                registry,
                "uxmessentials:commandcontrol-channelhide",
                fault -> kernel.log().error("commandcontrol channel-hide listener fault", fault));
        registry.register(
                new ChannelHideListener(new ReflectiveChannelRegistrationRewriter(kernel.log()), policy, kernel.log()));
        return new ChannelHideConnectionListener(pipeline, CHANNELHIDE_BYPASS_PERMISSION);
    }
}
