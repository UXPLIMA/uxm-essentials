package com.uxplima.uxmessentials.bootstrap.di;

import java.util.List;
import java.util.Optional;

import com.uxplima.uxmessentials.bossbar.application.BossBarModule;
import com.uxplima.uxmessentials.commandcontrol.application.CommandControlModule;
import com.uxplima.uxmessentials.communication.application.CommunicationModule;
import com.uxplima.uxmessentials.customcommands.application.CustomCommandsModule;
import com.uxplima.uxmessentials.custommenus.application.CustomMenusModule;
import com.uxplima.uxmessentials.economy.application.EconomyModule;
import com.uxplima.uxmessentials.guard.application.GuardModule;
import com.uxplima.uxmessentials.holograms.application.HologramsModule;
import com.uxplima.uxmessentials.homes.application.HomesModule;
import com.uxplima.uxmessentials.invrollback.application.InvrollbackModule;
import com.uxplima.uxmessentials.itemworld.application.ItemworldModule;
import com.uxplima.uxmessentials.kits.application.KitsModule;
import com.uxplima.uxmessentials.messaging.application.MessagingModule;
import com.uxplima.uxmessentials.moderation.application.ModerationModule;
import com.uxplima.uxmessentials.nametags.application.NametagsModule;
import com.uxplima.uxmessentials.npc.application.NpcModule;
import com.uxplima.uxmessentials.playerstate.application.PlayerstateModule;
import com.uxplima.uxmessentials.playerwarps.application.PlayerwarpsModule;
import com.uxplima.uxmessentials.poses.application.PoseModule;
import com.uxplima.uxmessentials.presence.application.PresenceModule;
import com.uxplima.uxmessentials.ranks.application.RanksModule;
import com.uxplima.uxmessentials.scoreboard.application.ScoreboardModule;
import com.uxplima.uxmessentials.security.application.SecurityModule;
import com.uxplima.uxmessentials.servertweaks.application.ServerTweaksModule;
import com.uxplima.uxmessentials.shared.application.module.FeatureModule;
import com.uxplima.uxmessentials.shared.application.module.ListModuleRegistry;
import com.uxplima.uxmessentials.shared.application.module.ModuleId;
import com.uxplima.uxmessentials.shared.application.module.ModuleRegistry;
import com.uxplima.uxmessentials.skin.application.SkinModule;
import com.uxplima.uxmessentials.staff.application.StaffModule;
import com.uxplima.uxmessentials.survival.application.SurvivalModule;
import com.uxplima.uxmessentials.tablist.application.TablistModule;
import com.uxplima.uxmessentials.teleport.application.TeleportModule;
import com.uxplima.uxmessentials.trade.application.TradeModule;
import com.uxplima.uxmessentials.vanish.application.VanishModule;
import com.uxplima.uxmessentials.vaults.application.VaultsModule;
import com.uxplima.uxmessentials.villagers.application.VillagersModule;
import com.uxplima.uxmessentials.vote.application.VoteModule;
import com.uxplima.uxmessentials.warps.application.WarpsModule;
import com.uxplima.uxmessentials.worlds.application.WorldsModule;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class DefaultModuleRegistry implements ModuleRegistry {

    private final ModuleRegistry delegate;

    public DefaultModuleRegistry() {
        this.delegate = new ListModuleRegistry();
        delegate.register(new TeleportModule());
        delegate.register(new WorldsModule());
        delegate.register(new HomesModule());
        delegate.register(new EconomyModule());
        delegate.register(new WarpsModule());
        delegate.register(new KitsModule());
        delegate.register(new PlayerstateModule());
        delegate.register(new VanishModule());
        delegate.register(new MessagingModule());
        delegate.register(new PresenceModule());
        delegate.register(new ModerationModule());
        delegate.register(new ItemworldModule());
        delegate.register(new VaultsModule());
        delegate.register(new CommunicationModule());
        delegate.register(new HologramsModule());
        delegate.register(new PlayerwarpsModule());
        delegate.register(new ScoreboardModule());
        delegate.register(new TablistModule());
        delegate.register(new VoteModule());
        delegate.register(new NametagsModule());
        delegate.register(new StaffModule());
        delegate.register(new NpcModule());
        delegate.register(new CustomMenusModule());
        delegate.register(new CustomCommandsModule());
        delegate.register(new PoseModule());
        delegate.register(new SurvivalModule());
        delegate.register(new RanksModule());
        delegate.register(new SecurityModule());
        delegate.register(new CommandControlModule());
        delegate.register(new TradeModule());
        delegate.register(new VillagersModule());
        delegate.register(new InvrollbackModule());
        delegate.register(new GuardModule());
        delegate.register(new ServerTweaksModule());
        delegate.register(new BossBarModule());
        delegate.register(new SkinModule());
    }

    @Override
    public ModuleRegistry register(FeatureModule module) {
        return delegate.register(module);
    }

    @Override
    public List<FeatureModule> all() {
        return delegate.all();
    }

    @Override
    public Optional<FeatureModule> byId(ModuleId id) {
        return delegate.byId(id);
    }

    @Override
    public List<FeatureModule> enabledModules(com.uxplima.uxmessentials.shared.application.port.ConfigStore config) {
        return delegate.enabledModules(config);
    }
}
