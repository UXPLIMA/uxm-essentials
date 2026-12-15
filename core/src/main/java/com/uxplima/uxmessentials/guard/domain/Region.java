package com.uxplima.uxmessentials.guard.domain;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import java.util.UUID;

import com.uxplima.uxmessentials.shared.domain.ServerScope;
import org.jspecify.annotations.Nullable;

public record Region(
        RegionKey key,
        ServerScope scope,
        Shape shape,
        int priority,
        @Nullable RegionId parent,
        @Nullable String family,
        @Nullable String template,
        Set<String> tags,
        boolean locked,
        List<Rule> rules,
        Behaviours behaviours,
        Map<UUID, RoleName> roles,
        @Nullable String importBatch) {

    public Region {
        Objects.requireNonNull(key, "key");
        Objects.requireNonNull(scope, "scope");
        Objects.requireNonNull(shape, "shape");
        Objects.requireNonNull(behaviours, "behaviours");
        tags = Set.copyOf(new TreeSet<>(Objects.requireNonNull(tags, "tags")));
        rules = List.copyOf(Objects.requireNonNull(rules, "rules"));
        roles = Map.copyOf(Objects.requireNonNull(roles, "roles"));
        if (key.id().equals(parent)) {
            throw new IllegalArgumentException("a region cannot be its own parent");
        }
    }

    public static Region create(RegionKey key, ServerScope scope, Shape shape) {
        return new Region(
                key, scope, shape, 0, null, null, null, Set.of(), false, List.of(), Behaviours.empty(), Map.of(), null);
    }

    public RegionId id() {
        return key.id();
    }

    public String world() {
        return key.world();
    }

    public Optional<RoleName> roleOf(UUID player) {
        return Optional.ofNullable(roles.get(player));
    }

    public Region withShape(Shape newShape) {
        return new Region(
                key,
                scope,
                newShape,
                priority,
                parent,
                family,
                template,
                tags,
                locked,
                rules,
                behaviours,
                roles,
                importBatch);
    }

    public Region withScope(ServerScope newScope) {
        return new Region(
                key,
                newScope,
                shape,
                priority,
                parent,
                family,
                template,
                tags,
                locked,
                rules,
                behaviours,
                roles,
                importBatch);
    }

    public Region withPriority(int newPriority) {
        return new Region(
                key,
                scope,
                shape,
                newPriority,
                parent,
                family,
                template,
                tags,
                locked,
                rules,
                behaviours,
                roles,
                importBatch);
    }

    public Region withParent(@Nullable RegionId newParent) {
        return new Region(
                key,
                scope,
                shape,
                priority,
                newParent,
                family,
                template,
                tags,
                locked,
                rules,
                behaviours,
                roles,
                importBatch);
    }

    public Region withFamily(@Nullable String newFamily) {
        return new Region(
                key,
                scope,
                shape,
                priority,
                parent,
                newFamily,
                template,
                tags,
                locked,
                rules,
                behaviours,
                roles,
                importBatch);
    }

    public Region withTemplate(@Nullable String newTemplate) {
        return new Region(
                key,
                scope,
                shape,
                priority,
                parent,
                family,
                newTemplate,
                tags,
                locked,
                rules,
                behaviours,
                roles,
                importBatch);
    }

    public Region withTags(Set<String> newTags) {
        return new Region(
                key,
                scope,
                shape,
                priority,
                parent,
                family,
                template,
                newTags,
                locked,
                rules,
                behaviours,
                roles,
                importBatch);
    }

    public Region withLocked(boolean newLocked) {
        return new Region(
                key,
                scope,
                shape,
                priority,
                parent,
                family,
                template,
                tags,
                newLocked,
                rules,
                behaviours,
                roles,
                importBatch);
    }

    public Region withBehaviours(Behaviours newBehaviours) {
        return new Region(
                key,
                scope,
                shape,
                priority,
                parent,
                family,
                template,
                tags,
                locked,
                rules,
                newBehaviours,
                roles,
                importBatch);
    }

    public Region withRoles(Map<UUID, RoleName> newRoles) {
        return new Region(
                key,
                scope,
                shape,
                priority,
                parent,
                family,
                template,
                tags,
                locked,
                rules,
                behaviours,
                newRoles,
                importBatch);
    }

    public Region withImportBatch(@Nullable String batch) {
        return new Region(
                key, scope, shape, priority, parent, family, template, tags, locked, rules, behaviours, roles, batch);
    }

    public Region withRule(Rule rule) {
        List<Rule> next = new ArrayList<>(rules.size() + 1);
        for (Rule existing : rules) {
            if (!existing.sameSlot(rule)) {
                next.add(existing);
            }
        }
        next.add(rule);
        return withRules(next);
    }

    public Region withoutRule(ActionId action, Target target) {
        return withRules(rules.stream()
                .filter(r -> !(r.action().equals(action) && r.target().equals(target)))
                .toList());
    }

    public Region withRules(List<Rule> newRules) {
        return new Region(
                key,
                scope,
                shape,
                priority,
                parent,
                family,
                template,
                tags,
                locked,
                newRules,
                behaviours,
                roles,
                importBatch);
    }

    public Region withRole(UUID player, @Nullable RoleName role) {
        Map<UUID, RoleName> next = new java.util.HashMap<>(roles);
        if (role == null) {
            next.remove(player);
        } else {
            next.put(player, role);
        }
        return withRoles(next);
    }
}
