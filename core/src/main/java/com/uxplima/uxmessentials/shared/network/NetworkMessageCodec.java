package com.uxplima.uxmessentials.shared.network;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

import com.uxplima.uxmessentials.shared.application.message.TrustedMarkup;
import com.uxplima.uxmessentials.shared.domain.PresenceTraits;

public final class NetworkMessageCodec {

    public static final byte VERSION = 1;

    static final int TRAITS_BYTES = Integer.BYTES + 1;

    static final int MAX_SNAPSHOT_PLAYERS = 100_000;

    static final int MAX_SNAPSHOT_PARTS = 10_000;

    private NetworkMessageCodec() {}

    public static byte[] encode(NetworkMessage message) {
        Objects.requireNonNull(message, "message");
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (DataOutputStream out = new DataOutputStream(bytes)) {
            out.writeByte(VERSION);
            out.writeByte(message.type().wireTag());
            writeBody(out, message);
        } catch (IOException impossible) {
            throw new UncheckedIOException("encoding a network message to a byte array failed", impossible);
        }
        return bytes.toByteArray();
    }

    public static NetworkMessage decode(byte[] frame) {
        Objects.requireNonNull(frame, "frame");
        if (frame.length == 0) {
            throw new IllegalArgumentException("cannot decode an empty network frame");
        }
        try (DataInputStream in = new DataInputStream(new ByteArrayInputStream(frame))) {
            byte version = in.readByte();
            if (version != VERSION) {
                throw new IllegalArgumentException("unsupported network frame version: " + version);
            }
            NetworkMessage.MessageType type = NetworkMessage.MessageType.fromWireTag(in.readByte());
            return readBody(in, type);
        } catch (IOException truncated) {
            throw new IllegalArgumentException("network frame was truncated or malformed", truncated);
        }
    }

    public static String readOrigin(byte[] frame) {
        Objects.requireNonNull(frame, "frame");
        try (DataInputStream in = new DataInputStream(new ByteArrayInputStream(frame))) {
            byte version = in.readByte();
            if (version != VERSION) {
                throw new IllegalArgumentException("unsupported network frame version: " + version);
            }
            in.readByte();
            return in.readUTF();
        } catch (IOException truncated) {
            throw new IllegalArgumentException("network frame header was truncated or malformed", truncated);
        }
    }

    public static boolean isServerPing(byte[] frame) {
        Objects.requireNonNull(frame, "frame");
        return frame.length >= 2 && frame[0] == VERSION && frame[1] == NetworkMessage.MessageType.SERVER_PING.wireTag();
    }

    public static boolean isType(byte[] frame, NetworkMessage.MessageType type) {
        Objects.requireNonNull(frame, "frame");
        Objects.requireNonNull(type, "type");
        return frame.length >= 2 && frame[0] == VERSION && frame[1] == type.wireTag();
    }

    static int utfBytes(String text) {
        int bytes = 2;
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c >= 0x0001 && c <= 0x007F) {
                bytes += 1;
            } else if (c <= 0x07FF) {
                bytes += 2;
            } else {
                bytes += 3;
            }
        }
        return bytes;
    }

    private static void writeText(DataOutputStream out, String text) throws IOException {
        out.writeUTF(TrustedMarkup.strip(text));
    }

    private static void writeBody(DataOutputStream out, NetworkMessage message) throws IOException {
        writeText(out, message.originServer());
        switch (message) {
            case BalanceChanged balance -> {
                writeUuid(out, balance.owner());
                writeText(out, balance.currencyId());
            }
            case HomeChanged home -> writeUuid(out, home.owner());
            case WarpChanged warp -> writeText(out, warp.warp());
            case VaultChanged vault -> {
                writeUuid(out, vault.owner());
                out.writeInt(vault.vaultIndex());
            }
            case BanChanged ban -> writeUuid(out, ban.target());
            case MuteChanged mute -> writeUuid(out, mute.target());
            case PlayerWarpChanged playerWarp -> writeUuid(out, playerWarp.owner());
            case HologramChanged hologram -> writeText(out, hologram.name());
            case NpcChanged npc -> writeText(out, npc.name());
            case IgnoreChanged ignore -> writeUuid(out, ignore.owner());
            case PlayerSettingsChanged settings -> writeUuid(out, settings.player());
            case ServerPing ping -> {
                out.writeLong(ping.epochMillis());
                out.writeLong(ping.bootNonce());
            }
            case VotePartyFired party -> writeParty(out, party);
            case VoteCounterChanged counter -> {}
            case TradeSignalFrame trade -> {
                writeUuid(out, trade.tradeId());
                writeText(out, trade.signal());
                writeUuid(out, trade.fromUuid());
                writeText(out, trade.fromName());
                writeUuid(out, trade.toUuid());
                writeText(out, trade.toName());
            }
            case VanishStateChanged vanish -> {
                writeUuid(out, vanish.player());
                writeText(out, vanish.playerName());
                out.writeBoolean(vanish.vanished());
                out.writeInt(vanish.level());
                out.writeBoolean(vanish.departed());
                out.writeLong(vanish.run());
                out.writeLong(vanish.sequence());
            }
            case GuardChanged guard -> {
                writeText(out, guard.scope());
                writeText(out, guard.world());
                writeText(out, guard.region());
            }
            case IpBanChanged ipBan -> writeText(out, ipBan.ip());
            case RankChanged rank -> writeUuid(out, rank.player());
            case PresenceChanged presence -> {
                out.writeLong(presence.session());
                out.writeLong(presence.sequence());
                writeUuid(out, presence.player());
                writeText(out, presence.playerName());
                out.writeBoolean(presence.online());
                writeTraits(out, presence.traits());
            }
            case PresenceSnapshot snapshot -> {
                out.writeLong(snapshot.session());
                out.writeLong(snapshot.sequence());
                out.writeBoolean(snapshot.replyRequested());
                out.writeInt(snapshot.part());
                out.writeInt(snapshot.parts());
                out.writeInt(snapshot.players().size());
                for (PresenceSnapshot.Member member : snapshot.players()) {
                    writeUuid(out, member.player());
                    writeText(out, member.name());
                }
                for (PresenceSnapshot.Member member : snapshot.players()) {
                    writeTraits(out, member.traits());
                }
            }
            case PrivateMessageFrame privateMessage -> {
                writeUuid(out, privateMessage.messageId());
                writeText(out, privateMessage.targetServer());
                writeUuid(out, privateMessage.senderUuid());
                writeText(out, privateMessage.senderName());
                out.writeInt(privateMessage.senderSeeLevel());
                writeUuid(out, privateMessage.targetUuid());
                writeText(out, privateMessage.targetName());
                writeText(out, privateMessage.body());
                out.writeBoolean(privateMessage.reply());
            }
            case PrivateMessageAnswerFrame answer -> {
                writeUuid(out, answer.messageId());
                writeText(out, answer.outcome());
                writeUuid(out, answer.senderUuid());
                writeText(out, answer.senderName());
                writeUuid(out, answer.targetUuid());
                writeText(out, answer.targetName());
                writeText(out, answer.body());
                out.writeBoolean(answer.afk());
                writeText(out, answer.afkReason());
            }
            case HelpOpFrame helpOp -> {
                writeUuid(out, helpOp.requestId());
                writeUuid(out, helpOp.requesterUuid());
                writeText(out, helpOp.requesterName());
                writeText(out, helpOp.body());
            }
            case StaffChatFrame staffChat -> {
                writeUuid(out, staffChat.messageId());
                writeUuid(out, staffChat.senderUuid());
                writeText(out, staffChat.senderName());
                writeText(out, staffChat.message());
            }
            case JailChanged jail -> {
                writeUuid(out, jail.frameId());
                writeUuid(out, jail.target());
                out.writeBoolean(jail.jailed());
            }
            case JailHopFailed failed -> {
                writeUuid(out, failed.frameId());
                writeUuid(out, failed.target());
                writeText(out, failed.targetName());
                writeText(out, failed.jail());
            }
            case TeleportRequestFrame request -> {
                writeUuid(out, request.requestId());
                writeUuid(out, request.requesterUuid());
                writeText(out, request.requesterName());
                writeUuid(out, request.targetUuid());
                writeText(out, request.targetName());
                writeText(out, request.targetServer());
                writeText(out, request.direction());
                out.writeInt(request.seeLevel());
                out.writeLong(request.ttlMillis());
            }
            case TeleportAnswerFrame answer -> {
                writeUuid(out, answer.requestId());
                writeText(out, answer.answer());
                writeText(out, answer.toServer());
                writeUuid(out, answer.aboutUuid());
                writeText(out, answer.aboutName());
                writeText(out, answer.detail());
            }
            case StaffTeleportFrame staff -> {
                writeUuid(out, staff.requestId());
                writeUuid(out, staff.actorUuid());
                writeText(out, staff.actorName());
                writeUuid(out, staff.subjectUuid());
                writeText(out, staff.subjectName());
                writeUuid(out, staff.destinationUuid());
                writeText(out, staff.destinationName());
                writeText(out, staff.subjectServer());
                out.writeInt(staff.seeLevel());
            }
            case WorldChanged world -> {
                writeUuid(out, world.changeId());
                writeText(out, world.server());
                writeText(out, world.world());
            }
            case FreezeChanged freeze -> {
                writeUuid(out, freeze.frameId());
                writeUuid(out, freeze.target());
                writeText(out, freeze.targetName());
                out.writeBoolean(freeze.frozen());
                out.writeLong(freeze.changedAtMillis());
                writeText(out, freeze.heldOn());
            }
            case FreezeReset reset -> out.writeLong(reset.clearedAtMillis());
            case AllBalancesChanged swept -> writeText(out, swept.currencyId());
            case PermissionQueryFrame query -> {
                writeUuid(out, query.queryId());
                writeText(out, query.toServer());
                writeUuid(out, query.player());
                writeText(out, query.node());
                writeText(out, query.step());
            }
            case MailArrivedFrame mail -> {
                writeUuid(out, mail.noticeId());
                writeUuid(out, mail.recipientUuid());
                writeText(out, mail.recipientName());
                writeText(out, mail.senderName());
            }
            case ProxyConnectionFrame connected -> {
                writeUuid(out, connected.frameId());
                writeUuid(out, connected.player());
                writeUuid(out, connected.connection());
                writeText(out, connected.server());
                out.writeBoolean(connected.switched());
            }
            case PlayerSkinChanged skin -> writeUuid(out, skin.player());
            case RankActionsKept kept -> writeUuid(out, kept.player());
            case InventoryRestoreKept kept -> writeUuid(out, kept.player());
            case BroadcastFrame broadcast -> {
                writeUuid(out, broadcast.broadcastId());
                writeText(out, broadcast.body());
            }
            case VoteRewardsQueued queued -> {
                writeUuid(out, queued.voteId());
                writeUuid(out, queued.player());
                writeText(out, queued.service());
                out.writeLong(queued.sentAt().toEpochMilli());
                out.writeBoolean(queued.bothCarriers());
            }
            case StaffActionFrame action -> {
                writeUuid(out, action.frameId());
                writeText(out, action.action());
                writeText(out, action.toServer());
                writeUuid(out, action.target());
                writeText(out, action.targetName());
                writeText(out, action.actorName());
                writeText(out, action.key());
                out.writeInt(action.values().size());
                for (Map.Entry<String, String> value : action.values().entrySet()) {
                    writeText(out, value.getKey());
                    writeText(out, value.getValue());
                }
            }
            case PlayerNoticesKept kept -> writeUuid(out, kept.recipient());
            case BedrockPresenceFrame bedrock -> {
                writeUuid(out, bedrock.frameId());
                writeUuid(out, bedrock.player());
                writeText(out, bedrock.server());
                writeText(out, bedrock.xuid());
                writeText(out, bedrock.platform());
                writeText(out, bedrock.inputMode());
                writeText(out, bedrock.uiProfile());
                writeText(out, bedrock.version());
                writeText(out, bedrock.language());
            }
            case BedrockFormRequestFrame request -> {
                writeUuid(out, request.player());
                out.writeLong(request.requestId());
                writeText(out, request.form());
            }
            case BedrockFormAnswerFrame answer -> {
                writeUuid(out, answer.frameId());
                writeText(out, answer.toServer());
                writeUuid(out, answer.player());
                out.writeLong(answer.requestId());
                writeText(out, answer.answer());
            }
        }
    }

    private static NetworkMessage readBody(DataInputStream in, NetworkMessage.MessageType type) throws IOException {
        String origin = in.readUTF();
        return switch (type) {
            case BALANCE_CHANGED -> new BalanceChanged(origin, readUuid(in), in.readUTF());
            case HOME_CHANGED -> new HomeChanged(origin, readUuid(in));
            case WARP_CHANGED -> new WarpChanged(origin, in.readUTF());
            case VAULT_CHANGED -> new VaultChanged(origin, readUuid(in), in.readInt());
            case BAN_CHANGED -> new BanChanged(origin, readUuid(in));
            case MUTE_CHANGED -> new MuteChanged(origin, readUuid(in));
            case PLAYER_WARP_CHANGED -> new PlayerWarpChanged(origin, readUuid(in));
            case HOLOGRAM_CHANGED -> new HologramChanged(origin, in.readUTF());
            case NPC_CHANGED -> new NpcChanged(origin, in.readUTF());
            case IGNORE_CHANGED -> new IgnoreChanged(origin, readUuid(in));
            case PLAYER_SETTINGS_CHANGED -> new PlayerSettingsChanged(origin, readUuid(in));
            case SERVER_PING -> new ServerPing(origin, in.readLong(), readOptionalLong(in, ServerPing.NO_NONCE));
            case VOTE_PARTY_FIRED -> readParty(in, origin);
            case VOTE_COUNTER_CHANGED -> new VoteCounterChanged(origin);
            case TRADE_SIGNAL ->
                new TradeSignalFrame(
                        origin, readUuid(in), in.readUTF(), readUuid(in), in.readUTF(), readUuid(in), in.readUTF());
            case VANISH_STATE_CHANGED ->
                new VanishStateChanged(
                        origin,
                        readUuid(in),
                        in.readUTF(),
                        in.readBoolean(),
                        in.readInt(),
                        readOptionalBoolean(in),
                        readOptionalLong(in, ServerPing.NO_NONCE),
                        readOptionalLong(in, VanishStateChanged.NO_SEQUENCE));
            case GUARD_CHANGED -> new GuardChanged(origin, in.readUTF(), in.readUTF(), in.readUTF());
            case IP_BAN_CHANGED -> new IpBanChanged(origin, in.readUTF());
            case RANK_CHANGED -> new RankChanged(origin, readUuid(in));
            case PRESENCE_CHANGED ->
                new PresenceChanged(
                        origin,
                        in.readLong(),
                        in.readLong(),
                        readUuid(in),
                        in.readUTF(),
                        in.readBoolean(),
                        in.available() >= TRAITS_BYTES ? readTraits(in) : PresenceTraits.UNKNOWN);
            case PRESENCE_SNAPSHOT -> readSnapshot(in, origin);
            case PRIVATE_MESSAGE ->
                new PrivateMessageFrame(
                        origin,
                        readUuid(in),
                        in.readUTF(),
                        readUuid(in),
                        in.readUTF(),
                        in.readInt(),
                        readUuid(in),
                        in.readUTF(),
                        in.readUTF(),
                        in.readBoolean());
            case PRIVATE_MESSAGE_ANSWER ->
                new PrivateMessageAnswerFrame(
                        origin,
                        readUuid(in),
                        in.readUTF(),
                        readUuid(in),
                        in.readUTF(),
                        readUuid(in),
                        in.readUTF(),
                        in.readUTF(),
                        in.readBoolean(),
                        in.readUTF());
            case HELP_OP -> new HelpOpFrame(origin, readUuid(in), readUuid(in), in.readUTF(), in.readUTF());
            case STAFF_CHAT -> new StaffChatFrame(origin, readUuid(in), readUuid(in), in.readUTF(), in.readUTF());
            case JAIL_CHANGED -> new JailChanged(origin, readUuid(in), readUuid(in), in.readBoolean());
            case JAIL_HOP_FAILED -> new JailHopFailed(origin, readUuid(in), readUuid(in), in.readUTF(), in.readUTF());
            case TELEPORT_REQUEST ->
                new TeleportRequestFrame(
                        origin,
                        readUuid(in),
                        readUuid(in),
                        in.readUTF(),
                        readUuid(in),
                        in.readUTF(),
                        in.readUTF(),
                        in.readUTF(),
                        in.readInt(),
                        in.readLong());
            case TELEPORT_ANSWER ->
                new TeleportAnswerFrame(
                        origin, readUuid(in), in.readUTF(), in.readUTF(), readUuid(in), in.readUTF(), in.readUTF());
            case STAFF_TELEPORT ->
                new StaffTeleportFrame(
                        origin,
                        readUuid(in),
                        readUuid(in),
                        in.readUTF(),
                        readUuid(in),
                        in.readUTF(),
                        readUuid(in),
                        in.readUTF(),
                        in.readUTF(),
                        in.readInt());
            case WORLD_CHANGED -> new WorldChanged(origin, readUuid(in), in.readUTF(), in.readUTF());
            case FREEZE_CHANGED -> readFreeze(in, origin);
            case FREEZE_RESET -> new FreezeReset(origin, in.readLong());
            case ALL_BALANCES_CHANGED -> new AllBalancesChanged(origin, in.readUTF());
            case PERMISSION_QUERY ->
                new PermissionQueryFrame(origin, readUuid(in), in.readUTF(), readUuid(in), in.readUTF(), in.readUTF());
            case MAIL_ARRIVED -> new MailArrivedFrame(origin, readUuid(in), readUuid(in), in.readUTF(), in.readUTF());
            case PROXY_CONNECTION ->
                new ProxyConnectionFrame(
                        origin, readUuid(in), readUuid(in), readUuid(in), in.readUTF(), in.readBoolean());
            case PLAYER_SKIN_CHANGED -> new PlayerSkinChanged(origin, readUuid(in));
            case RANK_ACTIONS_KEPT -> new RankActionsKept(origin, readUuid(in));
            case INVENTORY_RESTORE_KEPT -> new InventoryRestoreKept(origin, readUuid(in));
            case BROADCAST -> new BroadcastFrame(origin, readUuid(in), in.readUTF());
            case VOTE_REWARDS_QUEUED -> readQueuedVote(in, origin);
            case STAFF_ACTION -> readStaffAction(in, origin);
            case PLAYER_NOTICES_KEPT -> new PlayerNoticesKept(origin, readUuid(in));
            case BEDROCK_PRESENCE ->
                new BedrockPresenceFrame(
                        origin,
                        readUuid(in),
                        readUuid(in),
                        in.readUTF(),
                        in.readUTF(),
                        in.readUTF(),
                        in.readUTF(),
                        in.readUTF(),
                        in.readUTF(),
                        in.readUTF());
            case BEDROCK_FORM_REQUEST -> new BedrockFormRequestFrame(origin, readUuid(in), in.readLong(), in.readUTF());
            case BEDROCK_FORM_ANSWER ->
                new BedrockFormAnswerFrame(
                        origin, readUuid(in), in.readUTF(), readUuid(in), in.readLong(), in.readUTF());
        };
    }

    private static FreezeChanged readFreeze(DataInputStream in, String origin) throws IOException {
        UUID frameId = readUuid(in);
        UUID target = readUuid(in);
        String targetName = in.readUTF();
        boolean frozen = in.readBoolean();
        long changedAt = in.readLong();
        String heldOn = in.available() >= 2 ? in.readUTF() : origin;
        return new FreezeChanged(origin, frameId, target, targetName, frozen, changedAt, heldOn);
    }

    private static StaffActionFrame readStaffAction(DataInputStream in, String origin) throws IOException {
        UUID frameId = readUuid(in);
        String action = in.readUTF();
        String toServer = in.readUTF();
        UUID target = readUuid(in);
        String targetName = in.readUTF();
        String actorName = in.readUTF();
        String key = in.readUTF();
        int count = in.readInt();
        if (count < 0 || count > StaffActionFrame.MAX_VALUES) {
            throw new IllegalArgumentException("staff action names an impossible value count: " + count);
        }
        Map<String, String> values = new LinkedHashMap<>();
        for (int i = 0; i < count; i++) {
            values.put(in.readUTF(), in.readUTF());
        }
        return new StaffActionFrame(origin, frameId, action, toServer, target, targetName, actorName, key, values);
    }

    private static long readOptionalLong(DataInputStream in, long absent) throws IOException {
        return in.available() >= Long.BYTES ? in.readLong() : absent;
    }

    private static boolean readOptionalBoolean(DataInputStream in) throws IOException {
        return in.available() >= 1 && in.readBoolean();
    }

    private static void writeParty(DataOutputStream out, VotePartyFired party) throws IOException {
        out.writeInt(party.threshold());
        out.writeByte(party.reach().wireTag());
        if (party.reach() == VotePartyFired.Reach.VOTERS) {
            out.writeInt(party.voters().size());
            for (UUID voter : party.voters()) {
                writeUuid(out, voter);
            }
        }
        writeUuid(out, party.partyId());
        out.writeLong(party.firedAt().toEpochMilli());
        out.writeBoolean(party.bothCarriers());
    }

    private static VotePartyFired readParty(DataInputStream in, String origin) throws IOException {
        int threshold = in.readInt();
        if (in.available() == 0) {
            return new VotePartyFired(origin, VotePartyFired.NO_ID, threshold, VotePartyFired.Reach.NONE, Set.of());
        }
        VotePartyFired.Reach reach = VotePartyFired.Reach.fromWireTag(in.readByte());
        Set<UUID> voters = reach == VotePartyFired.Reach.VOTERS ? readVoters(in) : Set.of();
        UUID partyId = readOptionalUuid(in);
        if (in.available() < Long.BYTES + 1) {
            return new VotePartyFired(origin, partyId, threshold, reach, voters);
        }
        Instant firedAt = Instant.ofEpochMilli(in.readLong());
        return new VotePartyFired(origin, partyId, threshold, reach, voters, firedAt, in.readBoolean());
    }

    private static VoteRewardsQueued readQueuedVote(DataInputStream in, String origin) throws IOException {
        UUID voteId = readUuid(in);
        UUID player = readUuid(in);
        String service = in.readUTF();
        if (in.available() < Long.BYTES + 1) {
            return new VoteRewardsQueued(origin, voteId, player, service);
        }
        Instant sentAt = Instant.ofEpochMilli(in.readLong());
        return new VoteRewardsQueued(origin, voteId, player, service, sentAt, in.readBoolean());
    }

    private static Set<UUID> readVoters(DataInputStream in) throws IOException {
        int count = in.readInt();
        if (count < 0) {
            throw new IOException("negative voter count: " + count);
        }
        Set<UUID> voters = new HashSet<>();
        for (int i = 0; i < count; i++) {
            voters.add(readUuid(in));
        }
        return voters;
    }

    private static UUID readOptionalUuid(DataInputStream in) throws IOException {
        return in.available() >= 2 * Long.BYTES ? readUuid(in) : VotePartyFired.NO_ID;
    }

    private static PresenceSnapshot readSnapshot(DataInputStream in, String origin) throws IOException {
        long session = in.readLong();
        long sequence = in.readLong();
        boolean replyRequested = in.readBoolean();
        int part = in.readInt();
        int parts = in.readInt();
        if (parts < 1 || parts > MAX_SNAPSHOT_PARTS || part < 0 || part >= parts) {
            throw new IllegalArgumentException("presence snapshot names an impossible part: " + part + "/" + parts);
        }
        int count = in.readInt();
        if (count < 0 || count > MAX_SNAPSHOT_PLAYERS) {
            throw new IllegalArgumentException("presence snapshot names an impossible player count: " + count);
        }
        List<UUID> ids = new ArrayList<>(count);
        List<String> names = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            ids.add(readUuid(in));
            names.add(in.readUTF());
        }
        boolean traited = in.available() >= (long) TRAITS_BYTES * count;
        List<PresenceSnapshot.Member> players = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            PresenceTraits traits = traited ? readTraits(in) : PresenceTraits.UNKNOWN;
            players.add(new PresenceSnapshot.Member(ids.get(i), names.get(i), traits));
        }
        return new PresenceSnapshot(origin, session, sequence, replyRequested, part, parts, players);
    }

    private static void writeTraits(DataOutputStream out, PresenceTraits traits) throws IOException {
        out.writeInt(traits.hiddenLevel());
        out.writeBoolean(traits.staff());
    }

    private static PresenceTraits readTraits(DataInputStream in) throws IOException {
        return new PresenceTraits(in.readInt(), in.readBoolean());
    }

    private static void writeUuid(DataOutputStream out, UUID uuid) throws IOException {
        out.writeLong(uuid.getMostSignificantBits());
        out.writeLong(uuid.getLeastSignificantBits());
    }

    private static UUID readUuid(DataInputStream in) throws IOException {
        long high = in.readLong();
        long low = in.readLong();
        return new UUID(high, low);
    }
}
