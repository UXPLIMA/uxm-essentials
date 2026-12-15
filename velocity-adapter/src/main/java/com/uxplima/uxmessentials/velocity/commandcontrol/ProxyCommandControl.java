package com.uxplima.uxmessentials.velocity.commandcontrol;

import java.nio.file.Path;
import java.util.Objects;

import com.uxplima.uxmessentials.commandcontrol.application.CommandControlConfig;
import com.uxplima.uxmessentials.commandcontrol.domain.ChannelHidePolicy;
import com.uxplima.uxmessentials.commandcontrol.domain.CommandRateLimiter;
import com.uxplima.uxmessentials.commandcontrol.domain.HidePolicy;
import com.uxplima.uxmessentials.commandcontrol.domain.RuleSet;
import com.uxplima.uxmessentials.shared.application.permission.EnforcementPermissions;
import com.uxplima.uxmessentials.shared.application.port.ConfigStore;
import com.velocitypowered.api.proxy.ProxyServer;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.spongepowered.configurate.ConfigurationNode;

public final class ProxyCommandControl {

    public static final String BYPASS = EnforcementPermissions.COMMANDCONTROL_BYPASS;

    public static final String VIEW = EnforcementPermissions.COMMANDCONTROL_VIEWPROXYCOMMANDS;

    public static final String SPAM_BYPASS = EnforcementPermissions.COMMANDCONTROL_SPAM_BYPASS;

    private static final String CONFIG_ROOT = "command-control";

    private ProxyCommandControl() {}

    public static void enable(Object plugin, ProxyServer proxy, Logger logger, Path dataDirectory) {
        Objects.requireNonNull(plugin, "plugin");
        Objects.requireNonNull(proxy, "proxy");
        Objects.requireNonNull(logger, "logger");
        Objects.requireNonNull(dataDirectory, "dataDirectory");
        ConfigStore store = loadStore(logger, dataDirectory);
        if (store == null) {
            return;
        }
        CommandControlConfig config = CommandControlConfig.from(store);
        if (!config.enabled()) {
            return;
        }
        ProxyCatalog catalog = ProxyCatalog.load(dataDirectory, logger::warn);
        proxy.getEventManager().register(plugin, buildListener(config, store, catalog, proxy, logger));
        warnIfChannelHideConfigured(config, logger);
        logger.info(
                "uxmEssentials command-control active on the proxy (spam-guard {})",
                config.toRateLimiter().isEnabled() ? "on" : "off");
    }

    private static @Nullable ConfigStore loadStore(Logger logger, Path dataDirectory) {
        try {
            ConfigurationNode root = CommandControlConfigLoader.load(dataDirectory);
            return new NodeConfigStore(root).scoped(CONFIG_ROOT);
        } catch (RuntimeException | org.spongepowered.configurate.ConfigurateException failure) {
            logger.error("failed to load proxy command-control config; the feature stays off", failure);
            return null;
        }
    }

    private static CommandControlListener buildListener(
            CommandControlConfig config, ConfigStore store, ProxyCatalog catalog, ProxyServer proxy, Logger logger) {
        RuleSet rules = config.toRuleSet(BYPASS);
        HidePolicy hide = config.toHidePolicy(VIEW);
        CommandRateLimiter limiter = config.toRateLimiter();
        ProxyGroupSource groups = ProxyGroupSources.create(proxy, logger);
        ProxyCommandMessages messages = ProxyCommandMessages.from(store, catalog, logger::info);
        ProxyCommandTreeFilter filter =
                new ProxyCommandTreeFilter(rules, hide, config.tabCompletionEnabled(), config.blockNamespaceBypass());
        return new CommandControlListener(
                rules,
                hide,
                filter,
                limiter,
                groups,
                messages,
                config.blockNamespaceBypass(),
                config.denyListCommands(),
                config.useUnknownCommandMessage());
    }

    private static void warnIfChannelHideConfigured(CommandControlConfig config, Logger logger) {
        ChannelHidePolicy channelHide = config.toChannelHidePolicy();
        if (channelHide.isEnabled()) {
            logger.warn("command-control plugin-channel-hide is enabled but not enforced at the proxy: Velocity's API"
                    + " does not expose client-facing channel advertisements. Use the backend commandcontrol"
                    + " module's plugin-channel-hide to strip channels per backend.");
        }
    }
}
