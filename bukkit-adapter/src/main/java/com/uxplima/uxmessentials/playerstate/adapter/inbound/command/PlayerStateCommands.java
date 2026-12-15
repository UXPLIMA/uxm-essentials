package com.uxplima.uxmessentials.playerstate.adapter.inbound.command;

import java.util.List;

import com.uxplima.uxmessentials.playerstate.adapter.PlayerStateServices;
import com.uxplima.uxmessentials.playerstate.adapter.PlaytimeAdmin;
import com.uxplima.uxmessentials.playerstate.adapter.inbound.gui.PlaytimeView;
import com.uxplima.uxmessentials.playerstate.application.NoFlyWorldPolicy;
import com.uxplima.uxmessentials.playerstate.application.port.PlayerStateStore;
import com.uxplima.uxmessentials.playerstate.domain.GameModeRef;
import com.uxplima.uxmessentials.shared.adapter.inbound.command.CommandRegistration;
import com.uxplima.uxmessentials.shared.application.port.Messages;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
public final class PlayerStateCommands {

    private PlayerStateCommands() {}

    public static List<CommandRegistration> all(
            PlayerStateServices services,
            Messages messages,
            NoFlyWorldPolicy noFlyWorlds,
            @Nullable PlaytimeView playtimeView,
            PlaytimeAdmin playtimeAdmin,
            PlayerStateStore store,
            RegionBehaviourGate regions) {
        return List.of(
                new GodCommand(services, messages, store, regions),
                new FlyCommand(services, messages, noFlyWorlds, regions),
                new HealCommand(services, messages),
                new FeedCommand(services, messages),
                new FoodLevelCommand(services, messages),
                new HealthCommand(services, messages),
                new GamemodeCommand(services, messages),
                new GamemodeAliasCommand("gmc", GameModeRef.CREATIVE, services, messages),
                new GamemodeAliasCommand("gms", GameModeRef.SURVIVAL, services, messages),
                new GamemodeAliasCommand("gma", GameModeRef.ADVENTURE, services, messages),
                new GamemodeAliasCommand("gmsp", GameModeRef.SPECTATOR, services, messages),
                new SpeedCommand(SpeedCommand.Target.BOTH, services, messages),
                new SpeedCommand(SpeedCommand.Target.WALK, services, messages),
                new SpeedCommand(SpeedCommand.Target.FLY, services, messages),
                new ExtinguishCommand(services, messages),
                new ClearInventoryCommand(services, messages),
                new ClearInventoryConfirmToggleCommand(services, messages),
                new InvseeCommand(services, messages),
                new EnderseeCommand(services, messages),
                new SuicideCommand(services, messages),
                new NearCommand(services, messages),
                new NightVisionCommand(services, messages),
                new GlowCommand(services, messages),
                new PersonalTimeCommand(services, messages),
                new PersonalWeatherCommand(services, messages),
                new ExperienceCommand(services, messages),
                new AirCommand(services, messages),
                new BurnCommand(services, messages),
                new IceCommand(services, messages),
                new GetPosCommand(services, messages),
                new DepthCommand(services, messages),
                new BiomeCommand(services, messages),
                new SeedCommand(services, messages),
                new CompassCommand(services, messages),
                new WorldCommand(services, messages),
                new DimensionCommand(services, messages),
                new PingCommand(services, messages),
                new PlaytimeCommand(services, messages, playtimeView, playtimeAdmin),
                new RestCommand(services, messages));
    }
}
