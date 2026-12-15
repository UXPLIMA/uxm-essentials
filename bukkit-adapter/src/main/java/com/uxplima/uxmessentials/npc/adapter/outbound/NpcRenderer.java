package com.uxplima.uxmessentials.npc.adapter.outbound;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Player;

import com.uxplima.uxmessentials.npc.application.port.NpcView;
import com.uxplima.uxmessentials.npc.domain.Npc;
import com.uxplima.uxmessentials.npc.domain.NpcName;
import com.uxplima.uxmessentials.shared.adapter.outbound.BukkitRefs;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.domain.Position;
import com.uxplima.uxmlib.packet.npc.NpcPackets;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
public final class NpcRenderer implements NpcView {

    private static final double EYE_HEIGHT = 1.62;
    private static final int MAX_TEAM_NAME = 16;

    private final NpcPackets packets;
    private final NpcViewSpawner spawner;
    private final Scheduler scheduler;
    private final double renderRange;
    private final double lookRange;
    private final Map<String, RenderedNpc> live = new ConcurrentHashMap<>();
    private final Map<UUID, Set<String>> shownTo = new ConcurrentHashMap<>();
    private final Map<Integer, String> nameByEntityId = new ConcurrentHashMap<>();

    private final Map<UUID, Map<Integer, Integer>> lastLook = new ConcurrentHashMap<>();

    public NpcRenderer(
            NpcPackets packets, NpcViewSpawner spawner, Scheduler scheduler, double renderRange, double lookRange) {
        this.packets = Objects.requireNonNull(packets, "packets");
        this.spawner = Objects.requireNonNull(spawner, "spawner");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.renderRange = renderRange;
        this.lookRange = lookRange;
    }

    @Override
    public void render(Npc npc) {
        Objects.requireNonNull(npc, "npc");
        RenderedNpc rendered = track(npc);
        scheduler.onGlobal(() -> {
            for (Player viewer : Bukkit.getOnlinePlayers()) {
                forceRenderForViewer(viewer, rendered);
            }
        });
    }

    @Override
    public void despawn(NpcName name) {
        Objects.requireNonNull(name, "name");
        RenderedNpc removed = live.remove(name.value());
        if (removed == null) {
            return;
        }
        nameByEntityId.remove(removed.entityId());
        spawner.forget(name.value());
        scheduler.onGlobal(() -> {
            for (Player viewer : Bukkit.getOnlinePlayers()) {
                removeFromViewer(viewer, removed);
            }
        });
    }

    public void showAllTo(Player viewer) {
        Objects.requireNonNull(viewer, "viewer");
        shownTo.computeIfAbsent(viewer.getUniqueId(), id -> ConcurrentHashMap.newKeySet());
        for (RenderedNpc rendered : live.values()) {
            reconcileViewer(viewer, rendered);
        }
    }

    public void forget(Player viewer) {
        Objects.requireNonNull(viewer, "viewer");
        shownTo.remove(viewer.getUniqueId());
        lastLook.remove(viewer.getUniqueId());
    }

    public void refresh() {
        for (Player viewer : Bukkit.getOnlinePlayers()) {
            for (RenderedNpc rendered : live.values()) {
                reconcileViewer(viewer, rendered);
            }
        }
    }

    public void despawnAll() {
        for (Player viewer : Bukkit.getOnlinePlayers()) {
            for (RenderedNpc rendered : live.values()) {
                removeFromViewer(viewer, rendered);
            }
        }
        live.clear();
        shownTo.clear();
        lastLook.clear();
        nameByEntityId.clear();
        spawner.forgetAll();
    }

    public @Nullable String npcNameAt(int entityId) {
        return nameByEntityId.get(entityId);
    }

    public java.util.Set<String> npcNames() {
        return java.util.Set.copyOf(live.keySet());
    }

    public void lookTick() {
        List<RenderedNpc> looking = new ArrayList<>();
        for (RenderedNpc rendered : live.values()) {
            if (rendered.npc().lookAtPlayer()) {
                looking.add(rendered);
            }
        }
        if (looking.isEmpty()) {
            return;
        }
        for (Player viewer : Bukkit.getOnlinePlayers()) {
            scheduler.onEntity(BukkitRefs.toRef(viewer), () -> {
                for (RenderedNpc rendered : looking) {
                    aimAtViewer(viewer, rendered);
                }
            });
        }
    }

    private static int angleStep(float degrees) {
        return (int) Math.floor(degrees * 256.0F / 360.0F) & 0xFF;
    }

    private void forgetLook(UUID viewer, int entityId) {
        Map<Integer, Integer> looks = lastLook.get(viewer);
        if (looks != null) {
            looks.remove(entityId);
        }
    }

    private void aimAtViewer(Player viewer, RenderedNpc rendered) {
        if (!isShown(viewer, rendered)) {
            return;
        }
        if (!inLookRange(viewer, rendered.npc())) {
            turnBack(viewer, rendered);
            return;
        }
        Location eye = viewer.getEyeLocation();
        Position at = rendered.npc().location();
        LookAngles look =
                LookAngles.facing(at.x(), at.y() + EYE_HEIGHT, at.z(), eye.getX(), eye.getY(), eye.getZ(), at.yaw());
        int packed = (angleStep(look.yaw()) << 8) | angleStep(look.pitch());
        Integer previous = lastLook.computeIfAbsent(viewer.getUniqueId(), id -> new ConcurrentHashMap<>())
                .put(rendered.entityId(), packed);
        if (previous != null && previous == packed) {
            return;
        }
        packets.send(viewer, packets.headLook(rendered.entityId(), look.yaw()));
        packets.send(viewer, packets.bodyLook(rendered.entityId(), look.yaw(), look.pitch()));
    }

    private void turnBack(Player viewer, RenderedNpc rendered) {
        Map<Integer, Integer> looks = lastLook.get(viewer.getUniqueId());
        if (looks == null || looks.remove(rendered.entityId()) == null) {
            return;
        }
        Position at = rendered.npc().location();
        packets.send(viewer, packets.headLook(rendered.entityId(), at.yaw()));
        packets.send(viewer, packets.bodyLook(rendered.entityId(), at.yaw(), at.pitch()));
    }

    private boolean isShown(Player viewer, RenderedNpc rendered) {
        Set<String> shown = shownTo.get(viewer.getUniqueId());
        return shown != null && shown.contains(rendered.npc().name().value());
    }

    private boolean inLookRange(Player viewer, Npc npc) {
        Position viewerAt = BukkitRefs.toPosition(Objects.requireNonNull(viewer.getLocation(), "viewer location"));
        Double override = npc.turnDistance();
        double range = override != null ? override : lookRange;
        return viewerAt.distanceTo(npc.location()) <= range;
    }

    private RenderedNpc track(Npc npc) {
        RenderedNpc rendered = live.compute(
                npc.name().value(),
                (name, existing) ->
                        existing == null ? new RenderedNpc(npc, packets.allocateEntityId()) : existing.withNpc(npc));
        nameByEntityId.put(rendered.entityId(), npc.name().value());
        return rendered;
    }

    private void reconcileViewer(Player viewer, RenderedNpc rendered) {
        scheduler.onEntity(BukkitRefs.toRef(viewer), () -> {
            if (inRange(viewer, rendered.npc())) {
                if (!isShown(viewer, rendered)) {
                    spawnForViewer(viewer, rendered);
                }
            } else {
                removeFromViewer(viewer, rendered);
            }
        });
    }

    private void forceRenderForViewer(Player viewer, RenderedNpc rendered) {
        scheduler.onEntity(BukkitRefs.toRef(viewer), () -> {
            if (inRange(viewer, rendered.npc())) {
                if (isShown(viewer, rendered)) {
                    removeFromViewer(viewer, rendered);
                }
                spawnForViewer(viewer, rendered);
            } else {
                removeFromViewer(viewer, rendered);
            }
        });
    }

    private void spawnForViewer(Player viewer, RenderedNpc rendered) {
        if (spawner.spawn(viewer, rendered)) {
            shownTo.computeIfAbsent(viewer.getUniqueId(), id -> ConcurrentHashMap.newKeySet())
                    .add(rendered.npc().name().value());
        }
    }

    private void removeFromViewer(Player viewer, RenderedNpc rendered) {
        Set<String> shown = shownTo.get(viewer.getUniqueId());
        if (shown == null || !shown.remove(rendered.npc().name().value())) {
            return;
        }
        forgetLook(viewer.getUniqueId(), rendered.entityId());
        packets.send(viewer, packets.remove(rendered.entityId()));
        packets.send(viewer, packets.tabRemove(rendered.profileId()));
        packets.send(viewer, packets.glowColorRemove(glowTeam(rendered.npc())));
    }

    private boolean inRange(Player viewer, Npc npc) {
        Position viewerAt = BukkitRefs.toPosition(Objects.requireNonNull(viewer.getLocation(), "viewer location"));
        Double override = npc.viewDistance();
        double range = override != null ? override : renderRange;
        return viewerAt.distanceTo(npc.location()) <= range;
    }

    private static String glowTeam(Npc npc) {
        String name = npc.name().value();
        return name.length() <= MAX_TEAM_NAME ? name : name.substring(0, MAX_TEAM_NAME);
    }
}
