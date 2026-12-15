package com.uxplima.uxmessentials.skin.adapter.outbound;

import java.util.Objects;

import org.bukkit.Server;
import org.bukkit.entity.Player;

import com.destroystokyo.paper.profile.PlayerProfile;
import com.destroystokyo.paper.profile.ProfileProperty;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.SkinTexture;
import com.uxplima.uxmessentials.skin.application.port.LoginProfile;
import com.uxplima.uxmessentials.skin.application.port.SkinView;
import com.uxplima.uxmessentials.skin.domain.SkinModel;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class PaperSkinView implements SkinView {

    public static final String TEXTURES = "textures";

    private final Server server;
    private final Scheduler scheduler;

    public PaperSkinView(Server server, Scheduler scheduler) {
        this.server = Objects.requireNonNull(server, "server");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
    }

    @Override
    public void apply(PlayerRef who, SkinTexture texture, SkinModel model) {
        Objects.requireNonNull(who, "who");
        Objects.requireNonNull(texture, "texture");
        Objects.requireNonNull(model, "model");
        scheduler.onEntity(who, () -> {
            Player player = server.getPlayer(who.uuid());
            if (player == null) {
                return;
            }
            PlayerProfile profile = player.getPlayerProfile();
            dress(profile, texture);
            player.setPlayerProfile(profile);
        });
    }

    public static LoginProfile of(PlayerProfile profile) {
        Objects.requireNonNull(profile, "profile");
        return texture -> dress(profile, texture);
    }

    private static void dress(PlayerProfile profile, SkinTexture texture) {
        profile.removeProperty(TEXTURES);
        profile.setProperty(new ProfileProperty(TEXTURES, texture.value(), texture.signature()));
    }
}
