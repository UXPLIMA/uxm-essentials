package com.uxplima.uxmessentials.shared.adapter.outbound.hooks;

import java.util.Objects;
import java.util.UUID;

import org.jspecify.annotations.NullMarked;

@NullMarked
public interface PermissionQuery {

    boolean available();

    boolean inGroup(UUID player, String group);

    boolean has(UUID player, String node);

    boolean add(UUID player, String node);

    boolean remove(UUID player, String node);

    String primaryGroup(UUID player);

    PermissionQuery ABSENT = new PermissionQuery() {
        @Override
        public boolean available() {
            return false;
        }

        @Override
        public boolean inGroup(UUID player, String group) {
            Objects.requireNonNull(player, "player");
            Objects.requireNonNull(group, "group");
            return false;
        }

        @Override
        public boolean has(UUID player, String node) {
            Objects.requireNonNull(player, "player");
            Objects.requireNonNull(node, "node");
            return false;
        }

        @Override
        public boolean add(UUID player, String node) {
            Objects.requireNonNull(player, "player");
            Objects.requireNonNull(node, "node");
            return false;
        }

        @Override
        public boolean remove(UUID player, String node) {
            Objects.requireNonNull(player, "player");
            Objects.requireNonNull(node, "node");
            return false;
        }

        @Override
        public String primaryGroup(UUID player) {
            Objects.requireNonNull(player, "player");
            return "";
        }
    };
}
