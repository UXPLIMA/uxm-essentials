package com.uxplima.uxmessentials.vote.adapter.outbound;

import java.util.Locale;
import java.util.Objects;

import com.uxplima.uxmessentials.shared.application.port.ConfigStore;
import com.uxplima.uxmessentials.vote.domain.VotePeriod;
import org.jspecify.annotations.NullMarked;

@NullMarked
public record VoteDiscordSettings(
        boolean enabled,
        String webhookUrl,
        boolean voteEnabled,
        String voteTemplate,
        boolean partyEnabled,
        String partyTemplate,
        TopVoter topVoter) {

    public VoteDiscordSettings {
        Objects.requireNonNull(webhookUrl, "webhookUrl");
        Objects.requireNonNull(voteTemplate, "voteTemplate");
        Objects.requireNonNull(partyTemplate, "partyTemplate");
        Objects.requireNonNull(topVoter, "topVoter");
    }

    public record TopVoter(boolean enabled, VotePeriod period, int limit, long intervalMinutes, String title) {

        public TopVoter {
            Objects.requireNonNull(period, "period");
            Objects.requireNonNull(title, "title");
            if (limit < 1) {
                throw new IllegalArgumentException("limit must be at least one: " + limit);
            }
            if (intervalMinutes < 1) {
                throw new IllegalArgumentException("intervalMinutes must be at least one: " + intervalMinutes);
            }
        }
    }

    public static VoteDiscordSettings fromConfig(ConfigStore config) {
        Objects.requireNonNull(config, "config");
        String webhookUrl = config.getString("discord.webhook-url", "").strip();
        boolean enabled = !webhookUrl.isBlank();
        boolean voteEnabled = config.getBoolean("discord.vote.enabled", true);
        String voteTemplate = config.getString("discord.vote.template", "{player} just voted on {service}!");
        boolean partyEnabled = config.getBoolean("discord.party.enabled", true);
        String partyTemplate = config.getString("discord.party.template", "The vote party fired at {threshold} votes!");
        TopVoter topVoter = topVoterFrom(config);
        return new VoteDiscordSettings(
                enabled, webhookUrl, voteEnabled, voteTemplate, partyEnabled, partyTemplate, topVoter);
    }

    private static TopVoter topVoterFrom(ConfigStore config) {
        boolean enabled = config.getBoolean("discord.top-voter.enabled", false);
        VotePeriod period = parsePeriod(config.getString("discord.top-voter.period", "MONTHLY"));
        int limit = Math.max(1, config.getInt("discord.top-voter.limit", 10));
        long intervalMinutes = Math.max(1L, config.getLong("discord.top-voter.interval-minutes", 1440L));
        String title = config.getString("discord.top-voter.title", "Top Voters");
        return new TopVoter(enabled, period, limit, intervalMinutes, title);
    }

    private static VotePeriod parsePeriod(String raw) {
        try {
            return VotePeriod.valueOf(raw.strip().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException unknown) {
            return VotePeriod.MONTHLY;
        }
    }
}
