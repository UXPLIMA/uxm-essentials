package com.uxplima.uxmessentials.messaging.application;

import java.util.Objects;
import java.util.Set;

import com.uxplima.uxmessentials.messaging.application.port.MessageToggleStore;
import com.uxplima.uxmessentials.messaging.application.port.ReplyRoutingStore;
import com.uxplima.uxmessentials.shared.application.settings.PlayerSwitches;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public final class MessagingSwitches {

    public static final String MESSAGES = "messages";

    public static final String REPLIES = "replies";

    public static final String SOCIAL_SPY = "social-spy";

    public static final Set<String> NAMES = Set.of(MESSAGES, REPLIES, SOCIAL_SPY);

    private final PlayerSwitches switches;

    public MessagingSwitches(PlayerSwitches switches) {
        this.switches = Objects.requireNonNull(switches, "switches");
    }

    public MessageToggleStore messages() {
        return new MessageToggleStore() {
            @Override
            public boolean acceptsMessages(PlayerRef who) {
                return switches.isOn(who.uuid(), MESSAGES, true);
            }

            @Override
            public boolean toggle(PlayerRef who) {
                return switches.flip(who.uuid(), MESSAGES, true).orElseGet(() -> acceptsMessages(who));
            }

            @Override
            public boolean ready(PlayerRef who) {
                return switches.ready(who.uuid());
            }
        };
    }

    public ReplyRoutingStore replies() {
        return new ReplyRoutingStore() {
            @Override
            public boolean acceptsReplies(PlayerRef who) {
                return switches.isOn(who.uuid(), REPLIES, true);
            }

            @Override
            public boolean toggle(PlayerRef who) {
                return switches.flip(who.uuid(), REPLIES, true).orElseGet(() -> acceptsReplies(who));
            }

            @Override
            public boolean ready(PlayerRef who) {
                return switches.ready(who.uuid());
            }
        };
    }
}
