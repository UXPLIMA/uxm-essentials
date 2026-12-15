package com.uxplima.uxmessentials.shared.application.permission;

import java.util.Objects;
import java.util.Optional;

import com.uxplima.uxmessentials.shared.application.module.ModuleId;
import org.jspecify.annotations.Nullable;

public record PermissionSpec(
        String node, String description, PermissionDefault fallback, PermissionShape shape, Optional<ModuleId> owner) {

    public PermissionSpec {
        Objects.requireNonNull(node, "node");
        Objects.requireNonNull(description, "description");
        Objects.requireNonNull(fallback, "fallback");
        Objects.requireNonNull(shape, "shape");
        Objects.requireNonNull(owner, "owner");
        if (!node.startsWith(SharedPermissions.NAMESPACE)) {
            throw new IllegalArgumentException("every node belongs to the uxmessentials space: " + node);
        }
        if (description.isBlank()) {
            throw new IllegalArgumentException("node " + node + " needs a description an operator can act on");
        }
        if (shape == PermissionShape.FIXED && node.contains("<")) {
            throw new IllegalArgumentException("node " + node + " is written as a family but declared FIXED");
        }
        if (shape != PermissionShape.FIXED && !node.contains("<")) {
            throw new IllegalArgumentException("family " + node + " must show its placeholder, as in .<n> or .<name>");
        }
    }

    public static PermissionSpec of(String node, String description, PermissionDefault fallback, ModuleId owner) {
        return new PermissionSpec(node, description, fallback, PermissionShape.FIXED, Optional.of(owner));
    }

    public static PermissionSpec family(
            String node, String description, PermissionDefault fallback, PermissionShape shape, ModuleId owner) {
        return new PermissionSpec(node, description, fallback, shape, Optional.of(owner));
    }

    public static PermissionSpec shared(String node, String description, PermissionDefault fallback) {
        return new PermissionSpec(node, description, fallback, PermissionShape.FIXED, Optional.empty());
    }

    public static PermissionSpec sharedFamily(
            String node, String description, PermissionDefault fallback, PermissionShape shape) {
        return new PermissionSpec(node, description, fallback, shape, Optional.empty());
    }

    public boolean registrable() {
        return shape == PermissionShape.FIXED;
    }

    public String prefix() {
        int placeholder = node.indexOf('<');
        return placeholder < 0 ? node : node.substring(0, placeholder);
    }

    public String area() {
        return owner.map(ModuleId::value).orElse("shared");
    }

    public boolean covers(@Nullable String candidate) {
        if (candidate == null) {
            return false;
        }
        if (shape == PermissionShape.FIXED) {
            return node.equals(candidate);
        }
        String prefix = prefix();
        return candidate.startsWith(prefix) || (candidate + ".").equals(prefix);
    }
}
