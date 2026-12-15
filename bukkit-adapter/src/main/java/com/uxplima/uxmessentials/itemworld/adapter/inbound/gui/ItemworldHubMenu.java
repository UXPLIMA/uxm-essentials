package com.uxplima.uxmessentials.itemworld.adapter.inbound.gui;

import java.nio.file.Path;
import java.time.Instant;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

import org.bukkit.World;
import org.bukkit.entity.Player;

import com.uxplima.uxmessentials.itemworld.adapter.ItemworldServices;
import com.uxplima.uxmessentials.itemworld.adapter.inbound.command.Workstation;
import com.uxplima.uxmessentials.itemworld.adapter.outbound.BukkitEntityPurger;
import com.uxplima.uxmessentials.itemworld.adapter.outbound.BukkitWeatherApplier;
import com.uxplima.uxmessentials.itemworld.application.PurgePolicy;
import com.uxplima.uxmessentials.itemworld.domain.ItemworldMessageKey;
import com.uxplima.uxmessentials.itemworld.domain.PurgeSelection;
import com.uxplima.uxmessentials.itemworld.domain.TimeSpec;
import com.uxplima.uxmessentials.itemworld.domain.WeatherSpec;
import com.uxplima.uxmessentials.itemworld.domain.event.EntitiesPurged;
import com.uxplima.uxmessentials.shared.adapter.inbound.gui.MenuText;
import com.uxplima.uxmessentials.shared.adapter.outbound.BukkitRefs;
import com.uxplima.uxmessentials.shared.adapter.outbound.EngineLog;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.application.port.Messages;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.WorldRef;
import com.uxplima.uxmessentials.shared.domain.message.MessageKey;
import com.uxplima.uxmlib.menu.Menus;
import com.uxplima.uxmlib.menu.binding.MenuBindings;
import com.uxplima.uxmlib.menu.runtime.MenuActionContext;
import com.uxplima.uxmlib.menu.runtime.MenuContext;
import com.uxplima.uxmlib.menu.spec.MenuSpecs;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class ItemworldHubMenu {

    public static final String SPEC_ID = "itemworld-hub";

    private static final String SPEC_RESOURCE = "modules/itemworld/gui/itemworld-hub.conf";

    private static final String DROPS_TYPE = "item";
    private static final int BUTCHER_RADIUS = 64;

    private final Menus menus;
    private final Messages messages;
    private final Scheduler scheduler;
    private final ItemworldServices services;
    private final PurgePolicy purgePolicy;

    public ItemworldHubMenu(
            Menus menus, Messages messages, Scheduler scheduler, ItemworldServices services, PurgePolicy purgePolicy) {
        this.menus = Objects.requireNonNull(menus, "menus");
        this.messages = Objects.requireNonNull(messages, "messages");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.services = Objects.requireNonNull(services, "services");
        this.purgePolicy = Objects.requireNonNull(purgePolicy, "purgePolicy");
    }

    public void register(MenuBindings bindings, Path dataFolder, Logger log) {
        Objects.requireNonNull(bindings, "bindings");
        Objects.requireNonNull(dataFolder, "dataFolder");
        Objects.requireNonNull(log, "log");
        for (Workstation station : Workstation.values()) {
            MenuText.markup(bindings, "iw_station_" + station.literal(), ctx -> stationLabel(ctx, station));
            bindings.action("itemworld:open-" + station.literal(), ctx -> openStation(ctx, station));
        }
        bindings.action("itemworld:time-day", ctx -> setTime(ctx, TimeSpec.day()));
        bindings.action("itemworld:time-night", ctx -> setTime(ctx, TimeSpec.night()));
        bindings.action("itemworld:weather-clear", ctx -> setWeather(ctx, WeatherSpec.of(WeatherSpec.Kind.CLEAR)));
        bindings.action("itemworld:weather-rain", ctx -> setWeather(ctx, WeatherSpec.of(WeatherSpec.Kind.RAIN)));
        bindings.action("itemworld:clear-drops", ctx -> sweep(ctx, purgePolicy.killAll(DROPS_TYPE)));
        bindings.action("itemworld:clear-mobs", ctx -> sweep(ctx, purgePolicy.butcher(BUTCHER_RADIUS)));
        menus.registerSpec(SPEC_ID, MenuSpecs.loadOrBundled(SPEC_RESOURCE, dataFolder, 3, EngineLog.of(log)));
    }

    public void open(Player viewer) {
        Objects.requireNonNull(viewer, "viewer");
        menus.open(viewer, SPEC_ID, null);
    }

    private String stationLabel(MenuContext ctx, Workstation station) {
        return messages.resolve(BukkitRefs.toRef(ctx.viewer()), station.labelKey(), Map.of());
    }

    private void openStation(MenuActionContext ctx, Workstation station) {
        if (station.open(ctx.player())) {
            reply(
                    BukkitRefs.toRef(ctx.viewer()),
                    ItemworldMessageKey.WORKSTATION_OPENED,
                    Map.of("station", messages.resolve(BukkitRefs.toRef(ctx.viewer()), station.nameKey(), Map.of())));
        }
    }

    private void setTime(MenuActionContext ctx, TimeSpec spec) {
        PlayerRef viewer = BukkitRefs.toRef(ctx.viewer());
        World world = ctx.player().getWorld();
        scheduler.onGlobal(() -> {
            long resolved = spec.mode() == TimeSpec.Mode.SET ? spec.ticks() : world.getTime() + spec.ticks();
            world.setTime(resolved);
            reply(
                    viewer,
                    ItemworldMessageKey.TIME_SET,
                    Map.of("world", world.getName(), "ticks", String.valueOf(world.getTime())));
        });
    }

    private void setWeather(MenuActionContext ctx, WeatherSpec spec) {
        PlayerRef viewer = BukkitRefs.toRef(ctx.viewer());
        World world = ctx.player().getWorld();
        scheduler.onGlobal(() -> {
            BukkitWeatherApplier.apply(world, spec);
            reply(
                    viewer,
                    ItemworldMessageKey.WEATHER_SET,
                    Map.of(
                            "world",
                            world.getName(),
                            "weather",
                            spec.kind().name().toLowerCase(Locale.ROOT)));
        });
    }

    private void sweep(MenuActionContext ctx, PurgeSelection selection) {
        Player player = ctx.player();
        PlayerRef actor = BukkitRefs.toRef(ctx.viewer());
        WorldRef world = BukkitRefs.toRef(player.getWorld());
        if (selection.scope() == PurgeSelection.Scope.RADIUS) {
            scheduler.onEntity(
                    actor, () -> finish(actor, world, selection, BukkitEntityPurger.purge(player, selection)));
        } else {
            BukkitEntityPurger.purgeWorld(
                    scheduler, player, selection, removed -> finish(actor, world, selection, removed));
        }
    }

    private void finish(PlayerRef actor, WorldRef world, PurgeSelection selection, int removed) {
        MessageKey key = selection.category() == PurgeSelection.Category.MONSTERS
                ? ItemworldMessageKey.BUTCHER_DONE
                : ItemworldMessageKey.KILLALL_DONE;
        reply(
                actor,
                key,
                Map.of(
                        "count", String.valueOf(removed),
                        "type", selection.typeId().orElse("all"),
                        "radius", String.valueOf(selection.radius())));
        if (selection.category() == PurgeSelection.Category.MONSTERS) {
            services.audit().butchered(actor, selection, removed);
        } else {
            services.audit().killedAll(actor, selection, removed);
        }
        services.kernel().events().publish(new EntitiesPurged(actor, selection, world, removed, Instant.now()));
    }

    private void reply(PlayerRef viewer, MessageKey key, Map<String, String> placeholders) {
        services.kernel()
                .messageSink()
                .deliver(viewer, services.kernel().messages().resolve(viewer, key, placeholders));
    }
}
