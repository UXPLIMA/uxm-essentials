package com.uxplima.uxmessentials.holograms.adapter.inbound.listener;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;
import java.util.function.LongSupplier;

import org.bukkit.entity.Player;

import com.uxplima.uxmessentials.holograms.adapter.outbound.HologramPageCycler;
import com.uxplima.uxmessentials.holograms.adapter.outbound.PacketHologramView;
import com.uxplima.uxmessentials.holograms.domain.Hologram;
import com.uxplima.uxmessentials.holograms.domain.HologramName;
import com.uxplima.uxmessentials.shared.adapter.outbound.action.ClickActionRunner;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
public final class HologramClickHandler implements PacketHologramView.ClickHandler {

    private static final long COOLDOWN_MS = 250L;
    private static final int SWEEP_ABOVE = 64;

    private final Function<HologramName, Optional<Hologram>> holograms;
    private final HologramPageCycler pageCycler;
    private final ClickActionRunner actionRunner;
    private final LongSupplier clock;
    private final ConcurrentHashMap<UUID, Long> lastClick = new ConcurrentHashMap<>();

    public HologramClickHandler(
            Function<HologramName, Optional<Hologram>> holograms,
            HologramPageCycler pageCycler,
            ClickActionRunner actionRunner,
            LongSupplier clock) {
        this.holograms = Objects.requireNonNull(holograms, "holograms");
        this.pageCycler = Objects.requireNonNull(pageCycler, "pageCycler");
        this.actionRunner = Objects.requireNonNull(actionRunner, "actionRunner");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    @Override
    public void clicked(Player player, HologramName name, boolean attack) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(name, "name");
        if (onCooldown(player.getUniqueId())) {
            return;
        }
        Optional<Hologram> found = holograms.apply(name);
        if (found.isEmpty()) {
            return;
        }
        Hologram hologram = found.get();
        switch (primaryBehaviour(hologram.clickCommand(), hologram.isMultiPage(), attack)) {
            case RUN_COMMAND -> player.performCommand(Objects.requireNonNull(hologram.clickCommand(), "clickCommand"));
            case CYCLE_PAGE -> pageCycler.cyclePage(player, hologram.name());
            case NONE -> {}
        }
        if (hologram.hasActions()) {
            actionRunner.run(player, hologram.actions(), attack);
        }
    }

    enum Primary {
        RUN_COMMAND,
        CYCLE_PAGE,
        NONE
    }

    static Primary primaryBehaviour(@Nullable String clickCommand, boolean multiPage, boolean attack) {
        boolean hasCommand = clickCommand != null && !clickCommand.isBlank();
        if (hasCommand && !attack) {
            return Primary.RUN_COMMAND;
        }
        if (multiPage) {
            return Primary.CYCLE_PAGE;
        }
        return Primary.NONE;
    }

    int remembered() {
        return lastClick.size();
    }

    private boolean onCooldown(UUID player) {
        long now = clock.getAsLong();
        Long previous = lastClick.put(player, now);
        if (lastClick.size() > SWEEP_ABOVE) {
            lastClick.values().removeIf(at -> now - at >= COOLDOWN_MS);
        }
        return previous != null && now - previous < COOLDOWN_MS;
    }
}
