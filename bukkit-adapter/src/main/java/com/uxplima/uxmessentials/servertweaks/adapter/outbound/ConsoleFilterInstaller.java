package com.uxplima.uxmessentials.servertweaks.adapter.outbound;

import java.util.Objects;

import com.uxplima.uxmessentials.shared.application.port.Logger;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.core.LoggerContext;
import org.apache.logging.log4j.core.config.Configuration;
import org.apache.logging.log4j.core.config.LoggerConfig;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class ConsoleFilterInstaller {

    private final ConsoleSpamFilter filter;
    private final Logger log;
    private boolean installed;

    public ConsoleFilterInstaller(ConsoleSpamFilter filter, Logger log) {
        this.filter = Objects.requireNonNull(filter, "filter");
        this.log = Objects.requireNonNull(log, "log");
    }

    public void install() {
        if (installed) {
            return;
        }
        LoggerContext context = (LoggerContext) LogManager.getContext(false);
        Configuration configuration = context.getConfiguration();
        LoggerConfig root = configuration.getRootLogger();
        filter.start();
        root.addFilter(filter);
        context.updateLoggers();
        installed = true;
        log.info("console-filter attached to the root logger");
    }

    public void uninstall() {
        if (!installed) {
            return;
        }
        LoggerContext context = (LoggerContext) LogManager.getContext(false);
        Configuration configuration = context.getConfiguration();
        LoggerConfig root = configuration.getRootLogger();
        root.removeFilter(filter);
        filter.stop();
        context.updateLoggers();
        installed = false;
        log.info("console-filter detached from the root logger");
    }
}
