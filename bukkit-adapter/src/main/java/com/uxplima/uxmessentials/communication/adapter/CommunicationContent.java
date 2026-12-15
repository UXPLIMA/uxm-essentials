package com.uxplima.uxmessentials.communication.adapter;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

import com.uxplima.uxmessentials.communication.domain.AdvancementNoticeConfig;
import com.uxplima.uxmessentials.communication.domain.AnnouncerConfig;
import com.uxplima.uxmessentials.communication.domain.ChatFormatPolicy;
import com.uxplima.uxmessentials.communication.domain.DeathCausePolicies;
import com.uxplima.uxmessentials.communication.domain.InfoPage;
import com.uxplima.uxmessentials.communication.domain.JoinGroupPolicies;
import com.uxplima.uxmessentials.communication.domain.MessagePolicy;
import com.uxplima.uxmessentials.communication.domain.ServerSwitchPolicy;
import com.uxplima.uxmessentials.shared.adapter.outbound.hud.ChannelDisplay;
import org.jspecify.annotations.NullMarked;

@NullMarked
public record CommunicationContent(
        JoinGroupPolicies join,
        MessagePolicy quit,
        DeathCausePolicies death,
        AnnouncerConfig announcer,
        ChannelDisplay announcerDisplay,
        AdvancementNoticeConfig advancements,
        MessagePolicy firstJoin,
        List<String> motd,
        Optional<String> deathInfoPage,
        boolean motdOnJoin,
        List<InfoPage> infoPages,
        ChatFormatPolicy chat,
        ServerSwitchPolicy switches) {

    public CommunicationContent {
        Objects.requireNonNull(join, "join");
        Objects.requireNonNull(quit, "quit");
        Objects.requireNonNull(death, "death");
        Objects.requireNonNull(announcer, "announcer");
        Objects.requireNonNull(announcerDisplay, "announcerDisplay");
        Objects.requireNonNull(advancements, "advancements");
        Objects.requireNonNull(firstJoin, "firstJoin");
        motd = List.copyOf(Objects.requireNonNull(motd, "motd"));
        Objects.requireNonNull(deathInfoPage, "deathInfoPage");
        infoPages = List.copyOf(Objects.requireNonNull(infoPages, "infoPages"));
        Objects.requireNonNull(chat, "chat");
        Objects.requireNonNull(switches, "switches");
    }

    public static CommunicationContent inert() {
        return new CommunicationContent(
                JoinGroupPolicies.ofDefault(MessagePolicy.vanilla()),
                MessagePolicy.vanilla(),
                DeathCausePolicies.ofDefault(MessagePolicy.vanilla()),
                AnnouncerConfig.empty(),
                CommunicationContentCodec.defaultDisplay(),
                AdvancementNoticeConfig.disabled(),
                MessagePolicy.vanilla(),
                List.of(),
                Optional.empty(),
                false,
                List.of(),
                ChatFormatPolicy.disabled(),
                ServerSwitchPolicy.DEFAULT);
    }
}
