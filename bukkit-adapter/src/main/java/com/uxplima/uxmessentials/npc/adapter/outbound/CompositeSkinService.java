package com.uxplima.uxmessentials.npc.adapter.outbound;

import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;

import com.uxplima.uxmessentials.npc.application.port.SkinService;
import com.uxplima.uxmessentials.npc.domain.NpcSkin;
import com.uxplima.uxmessentials.shared.adapter.outbound.skin.MineSkinService;
import com.uxplima.uxmessentials.shared.application.port.SkinTextures;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class CompositeSkinService implements SkinService {

    private final SkinTextures byName;
    private final MineSkinService fromUrl;

    public CompositeSkinService(SkinTextures byName, MineSkinService fromUrl) {
        this.byName = Objects.requireNonNull(byName, "byName");
        this.fromUrl = Objects.requireNonNull(fromUrl, "fromUrl");
    }

    @Override
    public CompletableFuture<Optional<NpcSkin>> fetchByName(String username) {
        return byName.byName(Objects.requireNonNull(username, "username"))
                .thenApply(texture -> texture.map(found -> new NpcSkin(found.value(), found.signature())));
    }

    @Override
    public CompletableFuture<Optional<NpcSkin>> fetchFromUrl(String imageUrl) {
        return fromUrl.fetchFromUrl(Objects.requireNonNull(imageUrl, "imageUrl"))
                .thenApply(generated -> generated.map(skin ->
                        new NpcSkin(skin.texture().value(), skin.texture().signature(), skin.slim())));
    }
}
