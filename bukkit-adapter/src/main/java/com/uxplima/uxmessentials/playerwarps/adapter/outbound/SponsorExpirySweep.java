package com.uxplima.uxmessentials.playerwarps.adapter.outbound;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Objects;

import com.uxplima.uxmessentials.playerwarps.application.SponsorConfig;
import com.uxplima.uxmessentials.playerwarps.application.port.PlayerWarpRepository;
import com.uxplima.uxmessentials.playerwarps.domain.PlayerWarp;
import com.uxplima.uxmessentials.playerwarps.domain.PlayerWarpId;
import com.uxplima.uxmessentials.playerwarps.domain.Sponsorship;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class SponsorExpirySweep extends AbstractPeriodicSweep {

    private final PlayerWarpRepository repository;
    private final SponsorConfig config;

    public SponsorExpirySweep(
            PlayerWarpRepository repository,
            SponsorConfig config,
            Scheduler scheduler,
            Duration interval,
            Clock clock,
            Logger log) {
        super(scheduler, interval, clock, log);
        this.repository = Objects.requireNonNull(repository, "repository");
        this.config = Objects.requireNonNull(config, "config");
    }

    @Override
    protected boolean enabled() {
        return config.enabled();
    }

    @Override
    public void sweepOnce() {
        Instant now = clock.instant();
        List<PlayerWarp> expired = repository.expiredSponsorships(now, BATCH_LIMIT);
        int retired = 0;
        for (PlayerWarp warp : expired) {
            try {
                if (retire(warp)) {
                    retired++;
                }
            } catch (RuntimeException failure) {
                log.error("event=playerwarp_sponsor_expiry_failed warp=" + warpId(warp), failure);
            }
        }
        if (retired > 0) {
            log.info("event=playerwarp_sponsor_sweep retired={}", retired);
        }
    }

    private boolean retire(PlayerWarp warp) {
        Sponsorship sponsorship = warp.sponsorship().orElse(null);
        PlayerWarpId id = warp.id().orElse(null);
        if (sponsorship == null || id == null) {
            return false;
        }
        repository.expireSponsorship(id, sponsorship.activeUntil().plus(config.cooldown()));
        return true;
    }
}
