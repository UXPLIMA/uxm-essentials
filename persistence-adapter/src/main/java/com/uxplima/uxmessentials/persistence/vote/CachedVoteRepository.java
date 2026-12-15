package com.uxplima.uxmessentials.persistence.vote;

import java.util.concurrent.atomic.AtomicInteger;

import com.uxplima.uxmessentials.vote.application.port.ForwardingVoteRepository;
import com.uxplima.uxmessentials.vote.application.port.VoteRepository;

public final class CachedVoteRepository extends ForwardingVoteRepository {

    private static final int UNLOADED = -1;

    private final AtomicInteger cachedCount = new AtomicInteger(UNLOADED);

    public CachedVoteRepository(VoteRepository delegate) {
        super(delegate);
    }

    @Override
    public int partyCount() {
        int cached = cachedCount.get();
        if (cached != UNLOADED) {
            return cached;
        }
        int loaded = delegate.partyCount();
        return cachedCount.compareAndSet(UNLOADED, loaded) ? loaded : orLoaded(loaded);
    }

    private int orLoaded(int loaded) {
        int current = cachedCount.get();
        return current == UNLOADED ? loaded : current;
    }

    @Override
    public void setPartyCount(int count) {
        delegate.setPartyCount(count);
        cachedCount.set(count);
    }

    @Override
    public int incrementAndGetPartyCount() {
        int durable = delegate.incrementAndGetPartyCount();
        cachedCount.set(durable);
        return durable;
    }

    @Override
    public boolean claimPartyFire(int threshold) {
        boolean won = delegate.claimPartyFire(threshold);
        if (won) {
            cachedCount.set(0);
        }
        return won;
    }

    public void reloadCount() {
        int current = cachedCount.get();
        int fresh = delegate.partyCount();
        cachedCount.compareAndSet(current, fresh);
    }

    public void invalidate() {
        cachedCount.set(UNLOADED);
    }
}
