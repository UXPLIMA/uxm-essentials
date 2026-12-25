package com.uxplima.uxmessentials.velocity;

import java.nio.file.Path;
import java.util.Objects;
import java.util.UUID;

import com.google.inject.Inject;
import com.uxplima.uxmessentials.shared.network.BusChannel;
import com.uxplima.uxmessentials.shared.network.BusSecret;
import com.uxplima.uxmessentials.shared.network.FrameSeal;
import com.uxplima.uxmessentials.shared.network.NetworkMessage;
import com.uxplima.uxmessentials.shared.network.NetworkMessageCodec;
import com.uxplima.uxmessentials.velocity.commandcontrol.CommandControlConfigLoader;
import com.uxplima.uxmessentials.velocity.commandcontrol.ProxyCatalog;
import com.uxplima.uxmessentials.velocity.commandcontrol.ProxyCommandControl;
import com.velocitypowered.api.event.Subscribe;
import com.velocitypowered.api.event.connection.PluginMessageEvent;
import com.velocitypowered.api.event.proxy.ProxyInitializeEvent;
import com.velocitypowered.api.plugin.Dependency;
import com.velocitypowered.api.plugin.Plugin;
import com.velocitypowered.api.plugin.annotation.DataDirectory;
import com.velocitypowered.api.proxy.ProxyServer;
import com.velocitypowered.api.proxy.ServerConnection;
import com.velocitypowered.api.proxy.messages.MinecraftChannelIdentifier;
import org.bstats.velocity.Metrics;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.spongepowered.configurate.ConfigurateException;

@Plugin(
        id = "uxmessentials-velocity",
        name = "uxmEssentials Velocity",
        version = BuildConstants.VERSION,
        description = "Cross-server bus broker and proxy command-control for uxmEssentials.",
        authors = {"UXPLIMA"},
        dependencies = {@Dependency(id = "luckperms", optional = true), @Dependency(id = "geyser", optional = true)})
@NullMarked
public final class UxmEssentialsVelocity {

    private static final int METRICS_ID = 36279;

    private final ProxyServer proxy;
    private final Logger logger;
    private final Path dataDirectory;
    private final Metrics.Factory metrics;
    private final ProxyFreezes freezes = new ProxyFreezes(System::currentTimeMillis);
    private final BusBroker broker;
    private final MinecraftChannelIdentifier channel;
    private volatile @Nullable ProxyBedrockForms bedrockForms;

    @Inject
    public UxmEssentialsVelocity(
            ProxyServer proxy, Logger logger, @DataDirectory Path dataDirectory, Metrics.Factory metrics) {
        this.proxy = Objects.requireNonNull(proxy, "proxy");
        this.logger = Objects.requireNonNull(logger, "logger");
        this.dataDirectory = Objects.requireNonNull(dataDirectory, "dataDirectory");
        this.metrics = Objects.requireNonNull(metrics, "metrics");
        this.broker = new BusBroker(proxy::getAllServers, freezes, logger);
        this.channel = MinecraftChannelIdentifier.create(BusChannel.NAMESPACE, BusChannel.NAME);
    }

    @Subscribe
    public void onProxyInitialize(ProxyInitializeEvent event) {
        proxy.getChannelRegistrar().register(channel);
        logger.info("uxmEssentials bus broker ready on channel {}", channel.getId());
        proxy.getEventManager()
                .register(
                        this,
                        new FrozenServerSwitch(
                                freezes, proxy::getServer, ProxyCatalog.load(dataDirectory, logger::warn)));
        ProxyCommandControl.enable(this, proxy, logger, dataDirectory);
        announceConnections();
        metrics.make(this, METRICS_ID);
    }

    private void announceConnections() {
        BusSecret secret;
        try {
            secret = BusSecret.of(CommandControlConfigLoader.load(dataDirectory)
                    .node("bus", "secret")
                    .getString(""));
        } catch (ConfigurateException | RuntimeException unreadable) {
            logger.warn(
                    "could not read bus.secret from config.conf; switches are not announced: {}",
                    unreadable.getMessage());
            return;
        }
        if (!secret.usable()) {
            logger.info("bus.secret in config.conf is not set (or too weak), so backends are not told about server"
                    + " switches and a switch asks for the second factor again");
            return;
        }
        FrameSeal seal = new FrameSeal(secret, System::currentTimeMillis);
        proxy.getEventManager().register(this, new ProxyConnections(seal, channel, UUID::randomUUID));
        speakForGeyser(seal);
    }

    private void speakForGeyser(FrameSeal seal) {
        if (!proxy.getPluginManager().isLoaded("geyser")) {
            return;
        }
        ProxyBedrockForms forms = new ProxyBedrockForms(
                seal, new GeyserOnProxy(), ProxyBedrockListener.connections(proxy, channel), UUID::randomUUID, logger);
        proxy.getEventManager().register(this, new ProxyBedrockListener(forms));
        bedrockForms = forms;
        logger.info("Geyser found: backends without Floodgate or Geyser get Bedrock forms through this proxy");
    }

    @Subscribe
    public void onPluginMessage(PluginMessageEvent event) {
        if (!channel.getId().equals(event.getIdentifier().getId())) {
            return;
        }
        ProxyBedrockForms forms = bedrockForms;
        if (forms != null
                && NetworkMessageCodec.isType(event.getData(), NetworkMessage.MessageType.BEDROCK_FORM_REQUEST)
                && event.getSource() instanceof ServerConnection backend) {
            event.setResult(PluginMessageEvent.ForwardResult.handled());
            forms.request(
                    backend.getPlayer().getUniqueId(), backend.getServerInfo().getName(), event.getData());
            return;
        }
        broker.relay(event);
    }
}
