package com.uxplima.uxmessentials.moderation.application.port;

import java.util.List;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;

@FunctionalInterface
public interface NameHolders {

    NameHolders NONE = name -> List.of();

    List<PlayerRef> underName(String name);
}
