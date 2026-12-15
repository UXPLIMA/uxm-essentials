package com.uxplima.uxmessentials.shared.adapter.outbound.bus;

import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Consumer;

import com.uxplima.uxmessentials.moderation.application.port.FreezeSync;
import com.uxplima.uxmessentials.moderation.application.port.JailSync;
import com.uxplima.uxmessentials.moderation.application.port.SanctionSync;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.network.BanChanged;
import com.uxplima.uxmessentials.shared.network.FreezeChanged;
import com.uxplima.uxmessentials.shared.network.FreezeReset;
import com.uxplima.uxmessentials.shared.network.IpBanChanged;
import com.uxplima.uxmessentials.shared.network.JailChanged;
import com.uxplima.uxmessentials.shared.network.JailHopFailed;
import com.uxplima.uxmessentials.shared.network.MuteChanged;
import com.uxplima.uxmessentials.shared.network.StaffActionFrame;
import com.uxplima.uxmessentials.shared.network.StaffActionFrame.Action;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class ModerationSync {

    static final String KICK_REASON = "reason";

    private ModerationSync() {}

    @FunctionalInterface
    public interface KickFrames {

        void kick(PlayerRef target, Optional<String> reason);
    }

    public static RemoteSyncListener kickListener(String server, KickFrames frames) {
        Objects.requireNonNull(frames, "frames");
        return StaffActions.listener(
                server,
                Action.KICK,
                (StaffActionFrame frame) -> frames.kick(
                        new PlayerRef(frame.target(), frame.targetName()),
                        Optional.ofNullable(frame.values().get(KICK_REASON)).filter(reason -> !reason.isBlank())));
    }

    public static SanctionSync publisher(BusPublisher bus) {
        Objects.requireNonNull(bus, "bus");
        return new Publishing(bus);
    }

    public static RemoteSyncListener listener(
            Consumer<UUID> onRemoteBan, Consumer<String> onRemoteIpBan, Consumer<UUID> onRemoteMute) {
        Objects.requireNonNull(onRemoteBan, "onRemoteBan");
        Objects.requireNonNull(onRemoteIpBan, "onRemoteIpBan");
        Objects.requireNonNull(onRemoteMute, "onRemoteMute");
        return message -> {
            if (message instanceof BanChanged changed) {
                onRemoteBan.accept(changed.target());
            } else if (message instanceof IpBanChanged ipBan) {
                onRemoteIpBan.accept(ipBan.ip());
            } else if (message instanceof MuteChanged mute) {
                onRemoteMute.accept(mute.target());
            }
        };
    }

    public static JailSync jailPublisher(BusPublisher bus) {
        Objects.requireNonNull(bus, "bus");
        return new JailPublishing(bus);
    }

    public interface JailFrames {

        void jailChanged(UUID frameId, UUID target, boolean jailed);

        void hopFailed(UUID frameId, UUID target, String targetName, String jail);
    }

    public static RemoteSyncListener jailListener(JailFrames frames) {
        Objects.requireNonNull(frames, "frames");
        return message -> {
            if (message instanceof JailChanged changed) {
                frames.jailChanged(changed.frameId(), changed.target(), changed.jailed());
            } else if (message instanceof JailHopFailed failed) {
                frames.hopFailed(failed.frameId(), failed.target(), failed.targetName(), failed.jail());
            }
        };
    }

    public static FreezeSync freezePublisher(BusPublisher bus) {
        Objects.requireNonNull(bus, "bus");
        return new FreezeSync() {
            @Override
            public void freezeChanged(PlayerRef target, boolean frozen, java.time.Instant at, String heldOn) {
                bus.publish(new FreezeChanged(
                        bus.serverId(),
                        UUID.randomUUID(),
                        target.uuid(),
                        target.name(),
                        frozen,
                        at.toEpochMilli(),
                        heldOn));
            }

            @Override
            public void cleared(java.time.Instant at) {
                bus.publish(new FreezeReset(bus.serverId(), at.toEpochMilli()));
            }
        };
    }

    @FunctionalInterface
    public interface FreezeFrames {

        void freezeChanged(UUID frameId, PlayerRef target, boolean frozen, java.time.Instant at);
    }

    public static RemoteSyncListener freezeListener(FreezeFrames frames) {
        Objects.requireNonNull(frames, "frames");
        return message -> {
            if (message instanceof FreezeChanged changed) {
                frames.freezeChanged(
                        changed.frameId(),
                        new PlayerRef(changed.target(), changed.targetName()),
                        changed.frozen(),
                        java.time.Instant.ofEpochMilli(changed.changedAtMillis()));
            }
        };
    }

    private record JailPublishing(BusPublisher bus) implements JailSync {

        @Override
        public void jailChanged(PlayerRef target, boolean jailed) {
            bus.publish(new JailChanged(bus.serverId(), UUID.randomUUID(), target.uuid(), jailed));
        }

        @Override
        public void hopFailed(PlayerRef target, String jail) {
            bus.publish(new JailHopFailed(bus.serverId(), UUID.randomUUID(), target.uuid(), target.name(), jail));
        }
    }

    private record Publishing(BusPublisher bus) implements SanctionSync {

        @Override
        public void banChanged(PlayerRef target) {
            bus.publish(new BanChanged(bus.serverId(), target.uuid()));
        }

        @Override
        public void muteChanged(PlayerRef target) {
            bus.publish(new MuteChanged(bus.serverId(), target.uuid()));
        }

        @Override
        public void ipBanChanged(String ip) {
            bus.publish(new IpBanChanged(bus.serverId(), ip));
        }

        @Override
        public void kickElsewhere(PlayerRef target, String server, Optional<String> reason) {
            new StaffActions(bus).send(Action.KICK, server, target, "", Map.of(KICK_REASON, reason.orElse("")));
        }
    }
}
