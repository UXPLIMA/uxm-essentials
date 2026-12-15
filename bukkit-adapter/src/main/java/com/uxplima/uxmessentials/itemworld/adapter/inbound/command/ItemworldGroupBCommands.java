package com.uxplima.uxmessentials.itemworld.adapter.inbound.command;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import com.uxplima.uxmessentials.itemworld.adapter.ItemworldServices;
import com.uxplima.uxmessentials.itemworld.adapter.inbound.gui.EntityCountMenu;
import com.uxplima.uxmessentials.itemworld.adapter.outbound.PdcPowertoolStore;
import com.uxplima.uxmessentials.itemworld.adapter.outbound.PowertoolToggleStore;
import com.uxplima.uxmessentials.itemworld.adapter.outbound.UnlimitedPlacementStore;
import com.uxplima.uxmessentials.itemworld.application.PowertoolPolicy;
import com.uxplima.uxmessentials.itemworld.application.PurgePolicy;
import com.uxplima.uxmessentials.shared.adapter.inbound.command.CommandRegistration;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
public final class ItemworldGroupBCommands {

    private ItemworldGroupBCommands() {}

    public static List<CommandRegistration> all(
            ItemworldServices services,
            PowertoolPolicy powertoolPolicy,
            PurgePolicy purgePolicy,
            PdcPowertoolStore powertoolStore,
            PowertoolToggleStore powertoolToggles,
            UnlimitedPlacementStore unlimited,
            @Nullable EntityCountMenu entityCountView) {
        Objects.requireNonNull(services, "services");
        Objects.requireNonNull(powertoolPolicy, "powertoolPolicy");
        Objects.requireNonNull(purgePolicy, "purgePolicy");
        Objects.requireNonNull(powertoolStore, "powertoolStore");
        Objects.requireNonNull(powertoolToggles, "powertoolToggles");
        Objects.requireNonNull(unlimited, "unlimited");

        List<CommandRegistration> commands = new ArrayList<>();
        addPowertool(commands, services, powertoolPolicy, powertoolStore, powertoolToggles);
        addMobEntity(commands, services, purgePolicy, unlimited, entityCountView);
        addTimeWeather(commands, services);
        addAdminFun(commands, services);
        return List.copyOf(commands);
    }

    private static void addPowertool(
            List<CommandRegistration> commands,
            ItemworldServices services,
            PowertoolPolicy policy,
            PdcPowertoolStore store,
            PowertoolToggleStore toggles) {
        commands.add(new PowertoolCommand(services, policy, store));
        commands.add(new PowertoolToggleCommand(services, toggles));
        commands.add(new PowertoolListCommand(services, store));
    }

    private static void addMobEntity(
            List<CommandRegistration> commands,
            ItemworldServices services,
            PurgePolicy purgePolicy,
            UnlimitedPlacementStore unlimited,
            @Nullable EntityCountMenu entityCountView) {
        commands.add(new SpawnMobCommand(services));
        commands.add(new SpawnerCommand(services));
        commands.add(new KillCommand(services));
        commands.add(new ButcherCommand(services, purgePolicy));
        commands.add(new KillAllCommand(services, purgePolicy));
        commands.add(new RemoveCommand(services, purgePolicy));
        commands.add(new EntityCountCommand(services, entityCountView));
        commands.add(new UnlimitedCommand(services, unlimited));
    }

    private static void addTimeWeather(List<CommandRegistration> commands, ItemworldServices services) {
        commands.add(new TimeCommand(services));
        commands.add(new WeatherCommand(services));
        commands.add(TimeAliasCommand.day(services));
        commands.add(TimeAliasCommand.night(services));
        commands.add(WeatherAliasCommand.sun(services));
        commands.add(WeatherAliasCommand.rain(services));
        commands.add(WeatherAliasCommand.thunder(services));
    }

    private static void addAdminFun(List<CommandRegistration> commands, ItemworldServices services) {
        commands.add(new LightningCommand(services));
        commands.add(new FireballCommand(services));
        commands.add(new KittycannonCommand(services));
        commands.add(new AntiochCommand(services));
        commands.add(new BeezookaCommand(services));
        commands.add(new BreakCommand(services));
        commands.add(new TreeCommand(services));
        commands.add(new BigTreeCommand(services));
        commands.add(new NukeCommand(services));
    }
}
