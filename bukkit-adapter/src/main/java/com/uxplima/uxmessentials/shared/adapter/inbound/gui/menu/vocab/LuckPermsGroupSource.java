package com.uxplima.uxmessentials.shared.adapter.inbound.gui.menu.vocab;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.OptionalInt;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Function;

import org.bukkit.Server;

import com.uxplima.uxmessentials.shared.adapter.inbound.gui.MenuText;
import com.uxplima.uxmessentials.shared.adapter.outbound.permission.LuckPermsAccess;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmlib.menu.binding.MenuBindings;
import com.uxplima.uxmlib.menu.runtime.MenuContext;
import org.jspecify.annotations.Nullable;

public final class LuckPermsGroupSource {

    private static final String LUCKPERMS = "net.luckperms.api.LuckPerms";
    private static final String GROUP_MANAGER = "net.luckperms.api.model.group.GroupManager";
    private static final String GROUP = "net.luckperms.api.model.group.Group";
    private static final String CACHED_DATA_MANAGER = "net.luckperms.api.cacheddata.CachedDataManager";
    private static final String CACHED_META_DATA = "net.luckperms.api.cacheddata.CachedMetaData";

    private static final Comparator<GroupEntry> RANK_ORDER =
            Comparator.comparingInt(GroupEntry::weight).reversed().thenComparing(GroupEntry::name);

    private LuckPermsGroupSource() {}

    public static void register(MenuBindings bindings, Server server, Logger log) {
        Objects.requireNonNull(bindings, "bindings");
        Objects.requireNonNull(server, "server");
        Objects.requireNonNull(log, "log");
        LuckPermsGroups groups = new LuckPermsGroups(server, log);
        bindings.list("luckperms-groups", ctx -> groups.groups());
        registerPlaceholders(bindings);
    }

    private static void registerPlaceholders(MenuBindings bindings) {
        MenuText.text(bindings, "lp_group_name", ctx -> field(ctx, GroupEntry::name));
        MenuText.markup(bindings, "lp_group_display", ctx -> field(ctx, GroupEntry::displayName));
        MenuText.text(bindings, "lp_group_weight", ctx -> field(ctx, entry -> String.valueOf(entry.weight())));
        MenuText.markup(bindings, "lp_group_prefix", ctx -> field(ctx, GroupEntry::prefix));
        MenuText.markup(bindings, "lp_group_suffix", ctx -> field(ctx, GroupEntry::suffix));
    }

    private static String field(MenuContext ctx, Function<GroupEntry, String> field) {
        return ctx.entry()
                .filter(GroupEntry.class::isInstance)
                .map(GroupEntry.class::cast)
                .map(field)
                .orElse("");
    }

    static List<GroupEntry> sortByRank(List<GroupEntry> groups) {
        List<GroupEntry> sorted = new ArrayList<>(groups);
        sorted.sort(RANK_ORDER);
        return sorted;
    }

    private static final class LuckPermsGroups {

        private final Server server;
        private final Logger log;
        private final AtomicBoolean warned = new AtomicBoolean();

        LuckPermsGroups(Server server, Logger log) {
            this.server = server;
            this.log = log;
        }

        List<GroupEntry> groups() {
            if (!LuckPermsAccess.isPresent(server)) {
                return List.of();
            }
            try {
                return lookup();
            } catch (ReflectiveOperationException | RuntimeException failure) {
                degrade(failure);
                return List.of();
            }
        }

        private List<GroupEntry> lookup() throws ReflectiveOperationException {
            Object api = server.getServicesManager().load(Class.forName(LUCKPERMS));
            if (api == null) {
                return List.of();
            }
            Object manager = read(LUCKPERMS, "getGroupManager", api);
            Object loaded = manager == null ? null : read(GROUP_MANAGER, "getLoadedGroups", manager);
            if (!(loaded instanceof Collection<?> groups)) {
                return List.of();
            }
            List<GroupEntry> entries = new ArrayList<>();
            for (Object group : groups) {
                entries.add(toEntry(group));
            }
            return sortByRank(entries);
        }

        private void degrade(Exception failure) {
            if (warned.compareAndSet(false, true)) {
                log.warn(
                        "event=menu_integration_reflection_failed integration={} reason={}",
                        "LuckPerms",
                        failure.toString());
            }
        }
    }

    private static GroupEntry toEntry(Object group) throws ReflectiveOperationException {
        String name = String.valueOf(read(GROUP, "getName", group));
        return new GroupEntry(
                name, displayName(group, name), weight(group), meta(group, "getPrefix"), meta(group, "getSuffix"));
    }

    private static String displayName(Object group, String fallback) throws ReflectiveOperationException {
        Object display = read(GROUP, "getDisplayName", group);
        return display instanceof String name && !name.isBlank() ? name : fallback;
    }

    private static int weight(Object group) throws ReflectiveOperationException {
        Object value = read(GROUP, "getWeight", group);
        return value instanceof OptionalInt present ? present.orElse(0) : 0;
    }

    private static String meta(Object group, String affix) {
        try {
            Object cachedData = read(GROUP, "getCachedData", group);
            Object metaData = cachedData == null ? null : read(CACHED_DATA_MANAGER, "getMetaData", cachedData);
            Object value = metaData == null ? null : read(CACHED_META_DATA, affix, metaData);
            return value instanceof String text ? text : "";
        } catch (ReflectiveOperationException | RuntimeException hiccup) {
            return "";
        }
    }

    private static @Nullable Object read(String type, String method, Object target)
            throws ReflectiveOperationException {
        return Class.forName(type).getMethod(method).invoke(target);
    }

    public record GroupEntry(String name, String displayName, int weight, String prefix, String suffix) {

        public GroupEntry {
            Objects.requireNonNull(name, "name");
            Objects.requireNonNull(displayName, "displayName");
            Objects.requireNonNull(prefix, "prefix");
            Objects.requireNonNull(suffix, "suffix");
        }
    }
}
