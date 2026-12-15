package com.uxplima.uxmessentials.guard.adapter.inbound.listener;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;

import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;
import org.bukkit.plugin.Plugin;

import com.uxplima.uxmessentials.guard.adapter.GuardRuntime;
import com.uxplima.uxmessentials.guard.domain.ActionId;
import com.uxplima.uxmessentials.guard.domain.ActionTree;
import com.uxplima.uxmessentials.guard.domain.engine.GuardSnapshot;
import com.uxplima.uxmessentials.guard.domain.engine.WorldIndex;

public final class ListenerRegistry {

    public record Family(
            String name, List<String> roots, boolean guardsBorders, Function<GuardRuntime, Listener> factory) {

        public Family {
            roots = List.copyOf(roots);
        }

        boolean needed(GuardSnapshot snapshot) {
            ActionTree tree = snapshot.tree();
            for (WorldIndex index : snapshot.worlds().values()) {
                if (index.locked() || (guardsBorders && index.anyRule())) {
                    return true;
                }
            }
            for (String root : roots) {
                for (int action : tree.subtree(ActionId.of(root))) {
                    if (snapshot.anyWorldSets(action)) {
                        return true;
                    }
                }
            }
            return false;
        }
    }

    public static final List<Family> FAMILIES = List.of(
            new Family(
                    "block",
                    List.of(
                            "break",
                            "place",
                            "item.use",
                            "hanging.place",
                            "vehicle.place",
                            "use.sign",
                            "interact.animal"),
                    false,
                    BlockListener::new),
            new Family("interact", List.of("use", "interact", "trample", "break"), false, InteractListener::new),
            new Family(
                    "damage",
                    List.of("damage", "hanging.break", "vehicle.destroy", "item.use.potion"),
                    false,
                    DamageListener::new),
            new Family("item", List.of("item"), false, ItemListener::new),
            new Family(
                    "nature",
                    List.of("world", "trample", "place", "break", "item.use.bone-meal"),
                    true,
                    NatureListener::new),
            new Family("explosion", List.of("world.explosion", "break"), true, ExplosionListener::new),
            new Family("hopper", List.of("world.hopper"), true, HopperListener::new));

    private final Plugin plugin;
    private final GuardRuntime guard;
    private final Map<String, Listener> registered = new java.util.LinkedHashMap<>();
    private volatile List<String> active = List.of();
    private volatile boolean closed;

    public ListenerRegistry(Plugin plugin, GuardRuntime guard) {
        this.plugin = Objects.requireNonNull(plugin, "plugin");
        this.guard = Objects.requireNonNull(guard, "guard");
    }

    public void sync(GuardSnapshot snapshot) {
        if (closed) {
            return;
        }
        for (Family family : FAMILIES) {
            boolean needed = family.needed(snapshot);
            Listener current = registered.get(family.name());
            if (needed && current == null) {
                Listener listener = family.factory.apply(guard);
                plugin.getServer().getPluginManager().registerEvents(listener, plugin);
                registered.put(family.name(), listener);
            } else if (!needed && current != null) {
                HandlerList.unregisterAll(current);
                registered.remove(family.name());
            }
        }
        active = List.copyOf(registered.keySet());
    }

    public List<String> active() {
        return active;
    }

    public void close() {
        registered.values().forEach(HandlerList::unregisterAll);
        registered.clear();
        active = List.of();
        closed = true;
    }
}
