package com.uxplima.uxmessentials.npc.application.port;

import java.util.Optional;
import java.util.concurrent.CompletableFuture;

import com.uxplima.uxmessentials.npc.domain.NpcSkin;

public interface SkinService {

    CompletableFuture<Optional<NpcSkin>> fetchByName(String username);

    CompletableFuture<Optional<NpcSkin>> fetchFromUrl(String imageUrl);
}
