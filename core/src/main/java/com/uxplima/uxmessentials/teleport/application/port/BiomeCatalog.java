package com.uxplima.uxmessentials.teleport.application.port;

import java.util.List;
import java.util.Optional;

import com.uxplima.uxmessentials.teleport.domain.BiomeName;

public interface BiomeCatalog {

    Optional<BiomeName> resolve(String rawKey);

    List<String> keys();
}
