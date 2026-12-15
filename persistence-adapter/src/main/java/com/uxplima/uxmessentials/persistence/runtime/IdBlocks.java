package com.uxplima.uxmessentials.persistence.runtime;

import static com.uxplima.uxmessentials.persistence.jooq.tables.IdAllocator.ID_ALLOCATOR;

import java.util.Objects;

import org.jooq.DSLContext;
import org.jooq.Field;
import org.jooq.Table;
import org.jooq.impl.DSL;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class IdBlocks {

    private final DSLContext dsl;
    private final String sequence;

    public IdBlocks(DSLContext dsl, String sequence) {
        this.dsl = Objects.requireNonNull(dsl, "dsl");
        this.sequence = Objects.requireNonNull(sequence, "sequence");
    }

    public long reserve(int count) {
        if (count <= 0) {
            throw new IllegalArgumentException("count must be positive: " + count);
        }
        return Transactions.inTransaction(dsl, tx -> {
            int updated = tx.update(ID_ALLOCATOR)
                    .set(ID_ALLOCATOR.NEXT_ID, ID_ALLOCATOR.NEXT_ID.plus(count))
                    .where(ID_ALLOCATOR.SEQUENCE_NAME.eq(sequence))
                    .execute();
            if (updated != 1) {
                throw new IllegalStateException("no id sequence named " + sequence);
            }
            Long next = tx.select(ID_ALLOCATOR.NEXT_ID)
                    .from(ID_ALLOCATOR)
                    .where(ID_ALLOCATOR.SEQUENCE_NAME.eq(sequence))
                    .fetchOne(ID_ALLOCATOR.NEXT_ID);
            return Objects.requireNonNull(next, "next_id") - count;
        });
    }

    public void windPast(Table<?> table, Field<Long> id) {
        Transactions.inTransaction(dsl, tx -> {
            Long highest = tx.select(DSL.max(id)).from(table).fetchOne(0, Long.class);
            long floor = (highest == null ? 0L : highest) + 1;
            tx.update(ID_ALLOCATOR)
                    .set(
                            ID_ALLOCATOR.NEXT_ID,
                            DSL.when(ID_ALLOCATOR.NEXT_ID.gt(floor), ID_ALLOCATOR.NEXT_ID)
                                    .otherwise(DSL.val(floor)))
                    .where(ID_ALLOCATOR.SEQUENCE_NAME.eq(sequence))
                    .execute();
            return null;
        });
    }
}
