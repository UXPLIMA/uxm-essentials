package com.uxplima.uxmessentials.vote.adapter.outbound;

import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Function;

import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.domain.DomainEvent;
import com.uxplima.uxmessentials.vote.application.port.VoteRanking;
import com.uxplima.uxmessentials.vote.domain.event.VotePartyTriggered;
import com.uxplima.uxmessentials.vote.domain.event.VoteReceived;
import com.uxplima.uxmlib.discord.DiscordEmbed;
import com.uxplima.uxmlib.discord.DiscordWebhook;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
public final class VoteDiscordNotifier implements Consumer<DomainEvent> {

    private static final int EMBED_COLOR = 0x5865F2;

    private final @Nullable DiscordWebhook webhook;
    private final VoteDiscordSettings settings;
    private final Logger log;

    public VoteDiscordNotifier(VoteDiscordSettings settings, Logger log) {
        this.settings = Objects.requireNonNull(settings, "settings");
        this.log = Objects.requireNonNull(log, "log");
        this.webhook = createWebhook(settings, log);
    }

    private static @Nullable DiscordWebhook createWebhook(VoteDiscordSettings settings, Logger log) {
        if (!settings.enabled()) {
            return null;
        }
        try {
            return new DiscordWebhook(settings.webhookUrl());
        } catch (IllegalArgumentException malformed) {
            log.warn("Vote Discord webhook URL is malformed; Discord vote notifications are disabled.");
            return null;
        }
    }

    public boolean active() {
        return webhook != null;
    }

    @Override
    public void accept(DomainEvent event) {
        Objects.requireNonNull(event, "event");
        if (webhook == null) {
            return;
        }
        if (event instanceof VoteReceived received && settings.voteEnabled()) {
            send(buildVoteEmbed(settings.voteTemplate(), received), "vote");
        } else if (event instanceof VotePartyTriggered party && settings.partyEnabled()) {
            send(buildPartyEmbed(settings.partyTemplate(), party), "party");
        }
    }

    public void postTopVoter(List<VoteRanking> rankings, Function<UUID, String> nameResolver) {
        Objects.requireNonNull(rankings, "rankings");
        Objects.requireNonNull(nameResolver, "nameResolver");
        if (webhook == null || rankings.isEmpty()) {
            return;
        }
        send(buildTopVoterEmbed(settings.topVoter().title(), rankings, nameResolver), "top-voter");
    }

    private void send(DiscordEmbed embed, String kind) {
        DiscordWebhook target = Objects.requireNonNull(webhook, "webhook");
        var ignored = target.sendEmbed(embed).whenComplete((status, error) -> {
            if (error != null) {
                log.debug("Discord {} notification failed to send: {}", kind, error.toString());
            } else if (status == null || status < 200 || status >= 300) {
                log.debug("Discord {} notification was not delivered (HTTP status {})", kind, status);
            }
        });
    }

    public static DiscordEmbed buildVoteEmbed(String template, VoteReceived event) {
        Objects.requireNonNull(template, "template");
        Objects.requireNonNull(event, "event");
        String description = template.replace("{player}", event.voter().name()).replace("{service}", event.service());
        return DiscordEmbed.colored("New Vote", description, EMBED_COLOR);
    }

    public static DiscordEmbed buildPartyEmbed(String template, VotePartyTriggered event) {
        Objects.requireNonNull(template, "template");
        Objects.requireNonNull(event, "event");
        String description = template.replace("{threshold}", Integer.toString(event.threshold()));
        return DiscordEmbed.colored("Vote Party", description, EMBED_COLOR);
    }

    public static DiscordEmbed buildTopVoterEmbed(
            String title, List<VoteRanking> rankings, Function<UUID, String> nameResolver) {
        Objects.requireNonNull(title, "title");
        Objects.requireNonNull(rankings, "rankings");
        Objects.requireNonNull(nameResolver, "nameResolver");
        DiscordEmbed.Builder builder = DiscordEmbed.builder().title(title).color(EMBED_COLOR);
        for (int i = 0; i < rankings.size(); i++) {
            VoteRanking row = rankings.get(i);
            String name = nameResolver.apply(row.player().uuid());
            builder.field("#" + (i + 1) + " " + name, Long.toString(row.votes()), true);
        }
        return builder.build();
    }
}
