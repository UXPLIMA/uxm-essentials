package com.uxplima.uxmessentials.commandcontrol.domain;

import com.uxplima.uxmessentials.shared.domain.message.MessageKey;

public enum CommandControlMessageKey implements MessageKey {
    COMMANDCONTROL_UNKNOWN_COMMAND("commandcontrol.unknown-command"),
    COMMANDCONTROL_NO_PERMISSION("commandcontrol.no-permission"),

    COMMANDCONTROL_PLUGIN_HIDDEN("commandcontrol.plugin-hidden"),

    COMMANDCONTROL_SPAM_KICK("commandcontrol.spam-kick"),
    COMMANDCONTROL_SPAM_BLOCKED("commandcontrol.spam-blocked"),
    COMMANDCONTROL_SPAM_WARN("commandcontrol.spam-warn");

    private final String key;

    CommandControlMessageKey(String key) {
        this.key = key;
    }

    @Override
    public String key() {
        return key;
    }
}
