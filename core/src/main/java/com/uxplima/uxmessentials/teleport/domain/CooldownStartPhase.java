package com.uxplima.uxmessentials.teleport.domain;

public enum CooldownStartPhase {
    REQUEST,

    ACCEPT,

    TELEPORT;

    public boolean burnsOn(RequestState.Phase phase) {
        return switch (this) {
            case REQUEST ->
                phase == RequestState.Phase.PENDING
                        || phase == RequestState.Phase.ACCEPTED
                        || phase == RequestState.Phase.COMPLETED;
            case ACCEPT -> phase == RequestState.Phase.ACCEPTED || phase == RequestState.Phase.COMPLETED;
            case TELEPORT -> phase == RequestState.Phase.COMPLETED;
        };
    }

    public boolean addsCooldownToWarmup() {
        return this == TELEPORT;
    }
}
