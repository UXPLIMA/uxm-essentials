package com.uxplima.uxmessentials.servertweaks.domain;

import java.util.Objects;
import java.util.Optional;

public sealed interface SignedChatDirective
        permits SignedChatDirective.Allow, SignedChatDirective.Cancel, SignedChatDirective.Modify {

    static SignedChatDirective allow() {
        return Allow.INSTANCE;
    }

    static SignedChatDirective cancel() {
        return Cancel.INSTANCE;
    }

    static SignedChatDirective modify(String message) {
        return new Modify(message);
    }

    default boolean cancelled() {
        return this instanceof Cancel;
    }

    default Optional<String> modifiedMessage() {
        return this instanceof Modify modify ? Optional.of(modify.message()) : Optional.empty();
    }

    record Allow() implements SignedChatDirective {
        private static final Allow INSTANCE = new Allow();
    }

    record Cancel() implements SignedChatDirective {
        private static final Cancel INSTANCE = new Cancel();
    }

    record Modify(String message) implements SignedChatDirective {
        public Modify {
            Objects.requireNonNull(message, "message");
        }
    }
}
