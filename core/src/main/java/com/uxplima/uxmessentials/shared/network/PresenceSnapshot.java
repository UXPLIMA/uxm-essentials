package com.uxplima.uxmessentials.shared.network;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

import com.uxplima.uxmessentials.shared.domain.PresenceTraits;

public record PresenceSnapshot(
        String originServer,
        long session,
        long sequence,
        boolean replyRequested,
        int part,
        int parts,
        List<Member> players)
        implements NetworkMessage {

    public static final int PART_BYTES = 30_000;

    private static final int FIXED_BYTES = 1 + 1 + Long.BYTES + Long.BYTES + 1 + Integer.BYTES * 3;

    private static final int MEMBER_BYTES = Long.BYTES * 2 + NetworkMessageCodec.TRAITS_BYTES;

    public PresenceSnapshot {
        Objects.requireNonNull(originServer, "originServer");
        players = List.copyOf(Objects.requireNonNull(players, "players"));
        if (parts < 1 || part < 0 || part >= parts) {
            throw new IllegalArgumentException("part " + part + " of " + parts + " is not a roster part");
        }
    }

    public static List<PresenceSnapshot> split(
            String originServer,
            long session,
            long sequence,
            boolean replyRequested,
            List<Member> players,
            int maxBytes) {
        Objects.requireNonNull(originServer, "originServer");
        Objects.requireNonNull(players, "players");
        int header = FIXED_BYTES + NetworkMessageCodec.utfBytes(originServer);
        List<List<Member>> chunks = new ArrayList<>();
        List<Member> chunk = new ArrayList<>();
        int size = header;
        for (Member member : players) {
            int cost = MEMBER_BYTES + NetworkMessageCodec.utfBytes(member.name());
            if (!chunk.isEmpty() && size + cost > maxBytes) {
                chunks.add(chunk);
                chunk = new ArrayList<>();
                size = header;
            }
            chunk.add(member);
            size += cost;
        }
        chunks.add(chunk);
        List<PresenceSnapshot> parts = new ArrayList<>(chunks.size());
        for (int i = 0; i < chunks.size(); i++) {
            parts.add(new PresenceSnapshot(
                    originServer, session, sequence, replyRequested, i, chunks.size(), chunks.get(i)));
        }
        return List.copyOf(parts);
    }

    @Override
    public MessageType type() {
        return MessageType.PRESENCE_SNAPSHOT;
    }

    public record Member(UUID player, String name, PresenceTraits traits) {

        public Member {
            Objects.requireNonNull(player, "player");
            Objects.requireNonNull(name, "name");
            Objects.requireNonNull(traits, "traits");
        }
    }
}
