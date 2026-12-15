package com.uxplima.uxmessentials.persistence.ip;

import static com.uxplima.uxmessentials.persistence.jooq.tables.IpHistory.IP_HISTORY;
import static com.uxplima.uxmessentials.persistence.jooq.tables.ModerationIpHistory.MODERATION_IP_HISTORY;
import static com.uxplima.uxmessentials.persistence.jooq.tables.ModerationSeen.MODERATION_SEEN;

import java.util.Objects;

import com.uxplima.uxmessentials.persistence.runtime.Persistence;
import com.uxplima.uxmessentials.persistence.runtime.Transactions;
import com.uxplima.uxmessentials.shared.application.port.IpTokens;
import org.jooq.DSLContext;
import org.jooq.Record4;
import org.jooq.Result;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
public final class LegacyIpHistoryBackfill {

    private static final int BATCH = 500;

    private LegacyIpHistoryBackfill() {}

    public static int run(Persistence persistence, IpTokens tokens, boolean retainAddress) {
        Objects.requireNonNull(persistence, "persistence");
        Objects.requireNonNull(tokens, "tokens");
        DSLContext dsl = persistence.dsl();
        int moved = 0;
        int batched;
        do {
            batched = Transactions.inTransaction(dsl, tx -> moveBatch(tx, tokens, retainAddress));
            moved += batched;
        } while (batched > 0);
        return moved + Transactions.inTransaction(dsl, tx -> carryLastAddresses(tx, tokens, retainAddress));
    }

    private static int moveBatch(DSLContext dsl, IpTokens tokens, boolean retainAddress) {
        Result<Record4<String, String, Long, Long>> batch = fetch(dsl);
        for (Record4<String, String, Long, Long> row : batch) {
            String uuid = row.value1();
            String address = row.value2();
            upsert(dsl, uuid, tokens.tokenFor(address), retainAddress ? address : null, row.value3(), row.value4());
            dsl.deleteFrom(MODERATION_IP_HISTORY)
                    .where(MODERATION_IP_HISTORY.UUID.eq(uuid).and(MODERATION_IP_HISTORY.IP.eq(address)))
                    .execute();
        }
        return batch.size();
    }

    private static Result<Record4<String, String, Long, Long>> fetch(DSLContext dsl) {
        return dsl.select(
                        MODERATION_IP_HISTORY.UUID,
                        MODERATION_IP_HISTORY.IP,
                        MODERATION_IP_HISTORY.FIRST_SEEN,
                        MODERATION_IP_HISTORY.LAST_SEEN)
                .from(MODERATION_IP_HISTORY)
                .limit(BATCH)
                .fetch();
    }

    private static int carryLastAddresses(DSLContext dsl, IpTokens tokens, boolean retainAddress) {
        int moved = 0;
        Result<org.jooq.Record3<String, String, Long>> rows = dsl.select(
                        MODERATION_SEEN.UUID, MODERATION_SEEN.LAST_IP, MODERATION_SEEN.LAST_SEEN)
                .from(MODERATION_SEEN)
                .where(MODERATION_SEEN.LAST_IP.isNotNull())
                .fetch();
        for (org.jooq.Record3<String, String, Long> row : rows) {
            String address = row.value2();
            if (address == null) {
                continue;
            }
            String token = tokens.tokenFor(address);
            if (dsl.fetchExists(IP_HISTORY, IP_HISTORY.UUID.eq(row.value1()).and(IP_HISTORY.IP_TOKEN.eq(token)))) {
                continue;
            }
            long seen = row.value3();
            upsert(dsl, row.value1(), token, retainAddress ? address : null, seen, seen);
            moved++;
        }
        return moved;
    }

    private static void upsert(
            DSLContext dsl, String uuid, String token, @Nullable String address, long firstSeen, long lastSeen) {
        dsl.insertInto(IP_HISTORY)
                .set(IP_HISTORY.UUID, uuid)
                .set(IP_HISTORY.IP_TOKEN, token)
                .set(IP_HISTORY.IP, address)
                .set(IP_HISTORY.FIRST_SEEN, firstSeen)
                .set(IP_HISTORY.LAST_SEEN, lastSeen)
                .onConflict(IP_HISTORY.UUID, IP_HISTORY.IP_TOKEN)
                .doUpdate()
                .set(IP_HISTORY.LAST_SEEN, lastSeen)
                .execute();
    }
}
