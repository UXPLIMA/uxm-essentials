package com.uxplima.uxmessentials.playerstate.domain;

import java.util.Objects;
import java.util.Optional;

public record PlayerStateSnapshot(
        boolean god, boolean fly, Optional<GameModeRef> gameMode, SpeedValue walkSpeed, SpeedValue flySpeed) {

    public PlayerStateSnapshot {
        Objects.requireNonNull(gameMode, "gameMode");
        Objects.requireNonNull(walkSpeed, "walkSpeed");
        Objects.requireNonNull(flySpeed, "flySpeed");
    }

    public static PlayerStateSnapshot initial() {
        return new PlayerStateSnapshot(false, false, Optional.empty(), SpeedValue.DEFAULT_WALK, SpeedValue.DEFAULT_FLY);
    }

    public PlayerStateSnapshot toggleGod() {
        return new PlayerStateSnapshot(!god, fly, gameMode, walkSpeed, flySpeed);
    }

    public PlayerStateSnapshot toggleFly() {
        return new PlayerStateSnapshot(god, !fly, gameMode, walkSpeed, flySpeed);
    }

    public PlayerStateSnapshot withGod(boolean value) {
        return new PlayerStateSnapshot(value, fly, gameMode, walkSpeed, flySpeed);
    }

    public PlayerStateSnapshot withFly(boolean value) {
        return new PlayerStateSnapshot(god, value, gameMode, walkSpeed, flySpeed);
    }

    public PlayerStateSnapshot withGameMode(GameModeRef mode) {
        return new PlayerStateSnapshot(
                god, fly, Optional.of(Objects.requireNonNull(mode, "mode")), walkSpeed, flySpeed);
    }

    public PlayerStateSnapshot withWalkSpeed(SpeedValue value) {
        return new PlayerStateSnapshot(god, fly, gameMode, Objects.requireNonNull(value, "value"), flySpeed);
    }

    public PlayerStateSnapshot withFlySpeed(SpeedValue value) {
        return new PlayerStateSnapshot(god, fly, gameMode, walkSpeed, Objects.requireNonNull(value, "value"));
    }
}
