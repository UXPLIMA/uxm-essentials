package com.uxplima.uxmessentials.poses.adapter;

import java.time.Clock;
import java.util.List;
import java.util.Objects;

import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.event.Listener;
import org.bukkit.plugin.Plugin;

import com.uxplima.uxmessentials.poses.adapter.inbound.command.CrawlCommand;
import com.uxplima.uxmessentials.poses.adapter.inbound.command.PoseCommand;
import com.uxplima.uxmessentials.poses.adapter.inbound.command.PoseCooldownNotice;
import com.uxplima.uxmessentials.poses.adapter.inbound.command.PosesCommand;
import com.uxplima.uxmessentials.poses.adapter.inbound.command.SitCommand;
import com.uxplima.uxmessentials.poses.adapter.inbound.gui.PosesSettingsView;
import com.uxplima.uxmessentials.poses.adapter.inbound.listener.CrawlMoveListener;
import com.uxplima.uxmessentials.poses.adapter.inbound.listener.PlayerSitInteractListener;
import com.uxplima.uxmessentials.poses.adapter.inbound.listener.PoseCancelListener;
import com.uxplima.uxmessentials.poses.adapter.inbound.listener.PoseCleanupListener;
import com.uxplima.uxmessentials.poses.adapter.inbound.listener.SeatInteractListener;
import com.uxplima.uxmessentials.poses.adapter.outbound.BukkitCrawlView;
import com.uxplima.uxmessentials.poses.adapter.outbound.BukkitPacketPosePort;
import com.uxplima.uxmessentials.poses.adapter.outbound.BukkitPoseReturn;
import com.uxplima.uxmessentials.poses.adapter.outbound.BukkitSeatPort;
import com.uxplima.uxmessentials.poses.adapter.outbound.BukkitSnores;
import com.uxplima.uxmessentials.poses.adapter.outbound.PdcPlayerSitPreferences;
import com.uxplima.uxmessentials.poses.adapter.outbound.WorldGuardPoseFlags;
import com.uxplima.uxmessentials.poses.application.ClaimAwareRegionGate;
import com.uxplima.uxmessentials.poses.application.PoseCooldown;
import com.uxplima.uxmessentials.poses.application.PoseSessions;
import com.uxplima.uxmessentials.poses.application.PosesConfig;
import com.uxplima.uxmessentials.poses.application.RevealPoser;
import com.uxplima.uxmessentials.poses.application.StartCrawl;
import com.uxplima.uxmessentials.poses.application.StartPlayerSit;
import com.uxplima.uxmessentials.poses.application.StartPose;
import com.uxplima.uxmessentials.poses.application.StartSit;
import com.uxplima.uxmessentials.poses.application.StopPose;
import com.uxplima.uxmessentials.poses.application.TogglePlayerSit;
import com.uxplima.uxmessentials.poses.application.port.PlayerSitPreferences;
import com.uxplima.uxmessentials.poses.application.port.PoseRegionFlags;
import com.uxplima.uxmessentials.poses.application.port.PoseRegionGate;
import com.uxplima.uxmessentials.poses.domain.PoseType;
import com.uxplima.uxmessentials.poses.domain.PosesMessageKey;
import com.uxplima.uxmessentials.poses.domain.SittableBlocks;
import com.uxplima.uxmessentials.shared.adapter.inbound.command.CommandRegistration;
import com.uxplima.uxmessentials.shared.adapter.inbound.gui.GuiLayouts;
import com.uxplima.uxmessentials.shared.adapter.inbound.gui.GuiText;
import com.uxplima.uxmessentials.shared.adapter.inbound.gui.ManagementGuiEntry;
import com.uxplima.uxmessentials.shared.adapter.inbound.gui.ManagementGuiRegistry;
import com.uxplima.uxmessentials.shared.adapter.outbound.claim.ClaimServiceImpl;
import com.uxplima.uxmessentials.shared.adapter.outbound.claim.LibraryClaims;
import com.uxplima.uxmessentials.shared.application.claim.AlwaysAllowClaimService;
import com.uxplima.uxmessentials.shared.application.claim.ClaimPolicySettings;
import com.uxplima.uxmessentials.shared.application.module.KernelPorts;
import com.uxplima.uxmessentials.shared.application.module.ModuleContext;
import com.uxplima.uxmessentials.shared.application.permission.SocialPermissions;
import com.uxplima.uxmessentials.shared.application.port.ClaimService;
import com.uxplima.uxmlib.claim.ClaimProvidersConfig;
import com.uxplima.uxmlib.menu.Menus;
import com.uxplima.uxmlib.packet.npc.NpcPackets;
import com.uxplima.uxmlib.packet.npc.internal.NmsNpcPackets;
import com.uxplima.uxmlib.pipeline.ChannelResolver;
import com.uxplima.uxmlib.pipeline.PacketSender;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class PosesWiring {

    private static final int POSE_REFRESH_INTERVAL_TICKS = 10;

    private static final String SNORE_SOUND = "minecraft:entity.fox.sleep";

    private static final float SNORE_VOLUME = 0.6f;

    private static final float SNORE_PITCH = 1.0f;

    private static final int SNORE_INTERVAL_TICKS = 60;

    private PosesWiring() {}

    public static Wired wire(
            Plugin plugin,
            ModuleContext ctx,
            GuiLayouts guiLayouts,
            ManagementGuiRegistry guiRegistry,
            Menus menus,
            ClaimProvidersConfig claimProviders) {
        Objects.requireNonNull(plugin, "plugin");
        Objects.requireNonNull(ctx, "ctx");
        Objects.requireNonNull(guiLayouts, "guiLayouts");
        Objects.requireNonNull(guiRegistry, "guiRegistry");
        Objects.requireNonNull(menus, "menus");
        Objects.requireNonNull(claimProviders, "claimProviders");
        KernelPorts kernel = ctx.kernel();
        PosesConfig config = PosesConfig.from(ctx.config());
        PoseSessions sessions = new PoseSessions();
        SittableBlocks sittableBlocks = new SittableBlocks(config.sittableMaterials());
        PoseCooldown poseCooldown = PoseCooldown.backedBy(kernel.cooldowns());
        PoseCooldownNotice cooldownNotice = new PoseCooldownNotice(poseCooldown, kernel.messages());
        BukkitSeatPort seats = new BukkitSeatPort(plugin, kernel.scheduler(), kernel.log());
        ClaimService claims = buildClaimService(plugin, kernel, config.respectClaims(), claimProviders);
        PoseRegionFlags regionFlags = new WorldGuardPoseFlags(plugin.getServer(), kernel.log());
        PoseRegionGate regionGate =
                new ClaimAwareRegionGate(claims, regionFlags, config.respectClaims(), config.respectWorldguard());
        BukkitPoseReturn poseReturn = new BukkitPoseReturn(plugin, kernel.scheduler());
        PlayerSitPreferences playerSitPreferences = new PdcPlayerSitPreferences();
        NpcPackets packets = new NmsNpcPackets(new PacketSender(new ChannelResolver()));
        BukkitCrawlView crawlView = new BukkitCrawlView(plugin.getServer(), packets);
        BukkitPacketPosePort posePort = new BukkitPacketPosePort(
                plugin.getServer(),
                kernel.scheduler(),
                packets,
                kernel.log(),
                POSE_REFRESH_INTERVAL_TICKS,
                new NamespacedKey(plugin, "pose_invisible"));
        BukkitSnores snores = new BukkitSnores(
                plugin.getServer(),
                kernel.scheduler(),
                kernel.log(),
                SNORE_SOUND,
                SNORE_VOLUME,
                SNORE_PITCH,
                SNORE_INTERVAL_TICKS);

        StartSit startSit = new StartSit(
                sessions,
                seats,
                regionGate,
                kernel.playerLocator(),
                kernel.events(),
                Clock.systemUTC(),
                config.features().sit(),
                config.returnToStart(),
                poseCooldown);
        StartPlayerSit startPlayerSit = new StartPlayerSit(
                sessions,
                seats,
                playerSitPreferences,
                regionGate,
                kernel.playerLocator(),
                kernel.events(),
                Clock.systemUTC(),
                config.features().playerSit(),
                poseCooldown);
        StartPose startPose = new StartPose(
                sessions,
                seats,
                regionGate,
                posePort,
                snores,
                kernel.events(),
                Clock.systemUTC(),
                config.features().lay(),
                config.features().bellyflop(),
                config.features().spin(),
                config.snore(),
                poseCooldown);
        StartCrawl startCrawl = new StartCrawl(
                sessions,
                crawlView,
                regionGate,
                kernel.events(),
                Clock.systemUTC(),
                config.features().crawl(),
                poseCooldown);
        TogglePlayerSit togglePlayerSit = new TogglePlayerSit(playerSitPreferences);
        StopPose stopPose = new StopPose(
                sessions, seats, posePort, snores, crawlView, poseReturn, kernel.events(), config.returnToStart());

        GuiText guiText = new GuiText(kernel.messages());
        PosesSettingsView settingsView = new PosesSettingsView(
                guiText,
                kernel.scheduler(),
                guiLayouts,
                kernel.messages(),
                menus,
                sessions,
                playerSitPreferences,
                togglePlayerSit,
                guiRegistry.trail());
        guiRegistry.register(new ManagementGuiEntry(
                "poses",
                PosesMessageKey.POSES_GUI_TITLE,
                Material.ARMOR_STAND,
                SocialPermissions.POSES_GUI,
                settingsView::open));

        List<CommandRegistration> commands = List.of(
                new SitCommand(
                        startSit,
                        stopPose,
                        sessions,
                        sittableBlocks,
                        kernel.messages(),
                        cooldownNotice,
                        config.sitOnBlocks(),
                        config.maxDistance()),
                new PoseCommand(
                        "lay",
                        SocialPermissions.LAY_USE,
                        PoseType.LAY,
                        PosesMessageKey.POSES_NOW_LAYING,
                        "Lie down where you stand; run again to stand up.",
                        startPose,
                        stopPose,
                        sessions,
                        kernel.messages(),
                        cooldownNotice),
                new PoseCommand(
                        "bellyflop",
                        SocialPermissions.BELLYFLOP_USE,
                        PoseType.BELLYFLOP,
                        PosesMessageKey.POSES_NOW_BELLYFLOPPING,
                        "Flop onto your front; run again to stand up.",
                        startPose,
                        stopPose,
                        sessions,
                        kernel.messages(),
                        cooldownNotice),
                new PoseCommand(
                        "spin",
                        SocialPermissions.SPIN_USE,
                        PoseType.SPIN,
                        PosesMessageKey.POSES_NOW_SPINNING,
                        "Spin in place; run again to stop.",
                        startPose,
                        stopPose,
                        sessions,
                        kernel.messages(),
                        cooldownNotice),
                new CrawlCommand(startCrawl, stopPose, sessions, kernel.messages(), cooldownNotice),
                new PosesCommand(
                        togglePlayerSit,
                        settingsView,
                        new RevealPoser(sessions, stopPose, posePort),
                        kernel.scheduler(),
                        kernel.messages()));
        List<Listener> listeners = List.of(
                new SeatInteractListener(
                        startSit,
                        seats,
                        sittableBlocks,
                        kernel.messages(),
                        cooldownNotice,
                        config.sitOnBlocks(),
                        config.maxDistance()),
                new PlayerSitInteractListener(startPlayerSit, kernel.messages(), cooldownNotice),
                new PoseCancelListener(stopPose, sessions),
                new CrawlMoveListener(sessions, crawlView, stopPose),
                new PoseCleanupListener(seats, posePort));
        return new Wired(commands, listeners, seats, posePort, snores, sessions, playerSitPreferences);
    }

    private static ClaimService buildClaimService(
            Plugin plugin, KernelPorts kernel, boolean respectClaims, ClaimProvidersConfig claimProviders) {
        if (!respectClaims) {
            return new AlwaysAllowClaimService();
        }
        ClaimPolicySettings settings = new ClaimPolicySettings(false, true, 0, true);
        return new ClaimServiceImpl(
                LibraryClaims.detectAll(claimProviders, plugin, plugin.getServer(), kernel.log()), settings);
    }

    public record Wired(
            List<CommandRegistration> commands,
            List<Listener> listeners,
            BukkitSeatPort seats,
            BukkitPacketPosePort posePort,
            BukkitSnores snores,
            PoseSessions sessions,
            PlayerSitPreferences playerSitPreferences) {

        public Wired {
            commands = List.copyOf(commands);
            listeners = List.copyOf(listeners);
            Objects.requireNonNull(seats, "seats");
            Objects.requireNonNull(posePort, "posePort");
            Objects.requireNonNull(snores, "snores");
            Objects.requireNonNull(sessions, "sessions");
            Objects.requireNonNull(playerSitPreferences, "playerSitPreferences");
        }

        public void stop() {
            seats.removeAll();
            posePort.shutdown();
            snores.shutdown();
            sessions.clear();
        }
    }
}
