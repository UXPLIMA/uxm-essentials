package com.uxplima.uxmessentials.holograms.application.port;

import java.util.Optional;

import com.uxplima.uxmessentials.shared.domain.Position;

public interface LinkedNpcLocator {

    Optional<Position> locate(String npcName);

    boolean shownHere(String npcName);
}
