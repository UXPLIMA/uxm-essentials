package com.uxplima.uxmessentials.guard.domain;

import java.util.UUID;

import org.jspecify.annotations.Nullable;

public interface GuardSubject {

    @Nullable UUID id();

    boolean has(String node);

    boolean meets(String expression);

    GuardSubject WORLD = new GuardSubject() {
        @Override
        public @Nullable UUID id() {
            return null;
        }

        @Override
        public boolean has(String node) {
            return false;
        }

        @Override
        public boolean meets(String expression) {
            return false;
        }

        @Override
        public String toString() {
            return "world";
        }
    };
}
