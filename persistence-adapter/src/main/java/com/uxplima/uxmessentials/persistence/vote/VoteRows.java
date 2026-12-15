package com.uxplima.uxmessentials.persistence.vote;

import java.time.Instant;

import com.uxplima.uxmessentials.persistence.jooq.tables.VoteQueue;
import org.jooq.Record;

final class VoteRows {

    private static final VoteQueue VOTE_QUEUE = VoteQueue.VOTE_QUEUE;

    private VoteRows() {}

    static String toCommand(Record row) {
        return row.get(VOTE_QUEUE.COMMAND);
    }

    static Instant toQueuedAt(Record row) {
        return Instant.ofEpochMilli(row.get(VOTE_QUEUE.QUEUED_AT));
    }
}
