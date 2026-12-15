package com.uxplima.uxmessentials.discord;

import java.time.Duration;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.LongSupplier;

import org.bukkit.plugin.RegisteredServiceProvider;
import org.bukkit.plugin.java.JavaPlugin;

import com.uxplima.uxmessentials.api.audit.AuditFeed;
import com.uxplima.uxmlib.scheduler.PaperScheduler;
import com.uxplima.uxmlib.scheduler.Scheduler;
import org.jspecify.annotations.Nullable;
import org.spongepowered.configurate.ConfigurateException;

public final class UxmEssentialsDiscord extends JavaPlugin {

    private static final String HOST = "uxmEssentials";

    private final DiscordGateway gateway;
    private final AtomicReference<NotificationForwarder> forwarder = new AtomicReference<>();
    private final AtomicReference<AuditNoticeSubscriber> subscriber = new AtomicReference<>();

    public UxmEssentialsDiscord() {
        this(new JdaDiscordGateway());
    }

    UxmEssentialsDiscord(DiscordGateway gateway) {
        this.gateway = Objects.requireNonNull(gateway, "gateway");
    }

    @Override
    public void onEnable() {
        DiscordConfig config = loadConfig();
        if (config == null || !config.shouldConnect()) {
            getLogger().info("discord bridge dormant. No token configured (edit config/discord.conf)");
            return;
        }
        Scheduler scheduler = new PaperScheduler(this);
        var unused = scheduler.async(() -> connect(config, scheduler));
    }

    @Override
    public void onDisable() {
        AuditNoticeSubscriber open = subscriber.getAndSet(null);
        if (open != null) {
            open.stop();
        }
        forwarder.set(null);
        gateway.shutdown();
    }

    private @Nullable DiscordConfig loadConfig() {
        try {
            return DiscordConfigLoader.load(getDataFolder().toPath());
        } catch (ConfigurateException | DiscordConfigLoader.UncheckedExtractException failure) {
            getLogger().warning("discord bridge disabled, could not load config: " + failure.getMessage());
            return null;
        }
    }

    private void connect(DiscordConfig config, Scheduler scheduler) {
        NotificationForwarder live;
        try {
            gateway.connect(config.token());
            live = new NotificationForwarder(gateway, config);
            forwarder.set(live);
        } catch (DiscordConnectException failure) {
            getLogger().warning("discord bridge self-disabled. Connection failed: " + failure.getMessage());
            return;
        }
        if (isEnabled()) {
            var unused = scheduler.global(() -> subscribe(config, live));
        }
    }

    private void subscribe(DiscordConfig config, NotificationForwarder live) {
        if (forwarder.get() != live) {
            return;
        }
        if (!getServer().getPluginManager().isPluginEnabled(HOST)) {
            getLogger()
                    .warning("discord bridge connected but uxmEssentials is not enabled on this server: nothing "
                            + "will be forwarded");
            return;
        }
        startSubscription(config, live);
        getLogger()
                .info("discord bridge connected; mirroring " + config.channels().size() + " channel(s)");
    }

    private void startSubscription(DiscordConfig config, NotificationForwarder live) {
        NotificationSource source = lookupSource();
        if (source == null) {
            getLogger()
                    .warning("discord bridge connected but uxmEssentials publishes no audit feed, nothing will be "
                            + "forwarded (update uxmEssentials to the same version as this bridge)");
            return;
        }
        AuditNoticeSubscriber active = new AuditNoticeSubscriber(source, live, rateLimiter(config));
        active.start();
        subscriber.set(active);
    }

    private @Nullable NotificationSource lookupSource() {
        RegisteredServiceProvider<AuditFeed> rsp =
                getServer().getServicesManager().getRegistration(AuditFeed.class);
        return rsp != null ? new HostAuditSource(rsp.getProvider()) : null;
    }

    private static NotificationRateLimiter rateLimiter(DiscordConfig config) {
        LongSupplier clock = System::currentTimeMillis;
        return new NotificationRateLimiter(config.maxPerMinute(), Duration.ofMinutes(1), clock);
    }

    @Nullable NotificationForwarder forwarder() {
        return forwarder.get();
    }

    @Nullable AuditNoticeSubscriber subscriber() {
        return subscriber.get();
    }
}
