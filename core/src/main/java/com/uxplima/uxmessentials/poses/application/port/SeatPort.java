package com.uxplima.uxmessentials.poses.application.port;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.Position;

public interface SeatPort {

    SeatHandle spawnSeat(Position seat, float yaw);

    void mount(PlayerRef rider, SeatHandle seat);

    void mountOnPlayer(PlayerRef rider, PlayerRef target);

    void removeSeat(SeatHandle seat);

    void dismount(PlayerRef rider);

    boolean isOccupied(Position seat);

    int sweepOrphans();
}
