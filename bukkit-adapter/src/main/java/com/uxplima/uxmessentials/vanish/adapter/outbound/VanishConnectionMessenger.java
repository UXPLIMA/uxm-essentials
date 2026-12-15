package com.uxplima.uxmessentials.vanish.adapter.outbound;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.UnaryOperator;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;

import com.uxplima.uxmessentials.shared.adapter.outbound.BukkitRefs;
import com.uxplima.uxmessentials.shared.adapter.outbound.hud.HudText;
import com.uxplima.uxmessentials.shared.adapter.outbound.papi.PlaceholderApiSupport;
import com.uxplima.uxmessentials.shared.adapter.outbound.style.ChatCentre;
import com.uxplima.uxmessentials.shared.adapter.outbound.style.StyledText;
import com.uxplima.uxmessentials.shared.application.port.Messages;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.message.MessageKey;
import com.uxplima.uxmessentials.vanish.application.VanishConfig;
import com.uxplima.uxmessentials.vanish.application.port.VanishLevelResolver;
import com.uxplima.uxmessentials.vanish.domain.VanishLevel;
import com.uxplima.uxmessentials.vanish.domain.VanishLevels;
import com.uxplima.uxmlib.bedrock.BedrockDetector;
import com.uxplima.uxmlib.condition.action.NameFill;
import com.uxplima.uxmlib.text.CenteredTextPadder;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class VanishConnectionMessenger {

    private static final MessageKey PREFIX = () -> "prefix";

    private final Scheduler scheduler;
    private final Messages messages;
    private final VanishLevelResolver levels;
    private final VanishConfig config;
    private final BedrockDetector bedrock;

    public VanishConnectionMessenger(
            Scheduler scheduler,
            Messages messages,
            VanishLevelResolver levels,
            VanishConfig config,
            BedrockDetector bedrock) {
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.messages = Objects.requireNonNull(messages, "messages");
        this.levels = Objects.requireNonNull(levels, "levels");
        this.config = Objects.requireNonNull(config, "config");
        this.bedrock = Objects.requireNonNull(bedrock, "bedrock");
    }

    public void announceVanish(PlayerRef who) {
        Objects.requireNonNull(who, "who");
        broadcast(who, config.fakeQuitMessage(), config.fakeQuitMessageStaff());
    }

    public void announceReappear(PlayerRef who) {
        Objects.requireNonNull(who, "who");
        broadcast(who, config.fakeJoinMessage(), config.fakeJoinMessageStaff());
    }

    private void broadcast(PlayerRef who, String publicTemplate, String staffTemplate) {
        if (!config.fakeJoinQuit()) {
            return;
        }
        VanishLevel useLevel = levels.useLevel(who);
        scheduler.onGlobal(() -> {
            List<Recipient> recipients = new ArrayList<>();
            for (Player online : Bukkit.getOnlinePlayers()) {
                PlayerRef viewer = BukkitRefs.toRef(online);
                if (viewer.equals(who)) {
                    continue;
                }
                boolean canSee = VanishLevels.sees(levels.seeLevel(viewer), useLevel);
                String template = canSee ? staffTemplate : publicTemplate;
                if (!template.isBlank()) {
                    recipients.add(new Recipient(
                            online,
                            viewer,
                            new Pending(
                                    HudText.lineFor(viewer.uuid(), template),
                                    messages.resolve(viewer, PREFIX, Map.of()))));
                }
            }
            if (recipients.isEmpty()) {
                return;
            }
            scheduler.onEntity(
                    who,
                    () -> {
                        Player subject = Bukkit.getPlayer(who.uuid());
                        Component display = subject != null ? subject.teamDisplayName() : Component.text(who.name());
                        deliver(recipients, who, display, PlaceholderApiSupport.markupBridge(who.uuid()));
                    },
                    () -> deliver(recipients, who, Component.text(who.name()), UnaryOperator.identity()));
        });
    }

    private void deliver(List<Recipient> recipients, PlayerRef who, Component display, UnaryOperator<String> subject) {
        Map<String, String> expanded = new HashMap<>();
        UnaryOperator<String> once = source -> expanded.computeIfAbsent(source, subject);
        for (Recipient recipient : recipients) {
            Pending pending = recipient.pending();
            subjectLine(pending.line(), who.name(), bedrock.namePrefix(), once)
                    .ifPresent(line -> scheduler.onEntity(recipient.ref(), () -> {
                        String prefix = PlaceholderApiSupport.markupBridge(
                                        recipient.ref().uuid())
                                .apply(pending.prefix());
                        recipient.player().sendMessage(draw(line, display, prefix));
                    }));
        }
    }

    static List<Optional<Component>> finish(
            List<Pending> pending,
            String name,
            String bedrockPrefix,
            Component display,
            UnaryOperator<String> subject) {
        Map<String, String> expanded = new HashMap<>();
        UnaryOperator<String> once = source -> expanded.computeIfAbsent(source, subject);
        List<Optional<Component>> lines = new ArrayList<>(pending.size());
        for (Pending line : pending) {
            lines.add(render(line.line(), name, bedrockPrefix, display, once, line.prefix()));
        }
        return lines;
    }

    record Pending(String line, String prefix) {}

    private record Recipient(Player player, PlayerRef ref, Pending pending) {}

    static Optional<Component> render(
            String line,
            String name,
            String bedrockPrefix,
            Component display,
            UnaryOperator<String> bridge,
            String prefix) {
        return subjectLine(line, name, bedrockPrefix, bridge).map(expanded -> draw(expanded, display, prefix));
    }

    private static Optional<String> subjectLine(
            String line, String name, String bedrockPrefix, UnaryOperator<String> bridge) {
        if (line.isBlank()) {
            return Optional.empty();
        }
        return NameFill.intoConnected(line, name, bedrockPrefix).map(bridge);
    }

    private static Component draw(String expanded, Component display, String prefix) {
        TagResolver tags = TagResolver.resolver(
                Placeholder.component("display_name", display), Placeholder.parsed("prefix", prefix));
        Optional<String> centred = ChatCentre.afterMarker(expanded);
        return centred.isPresent()
                ? CenteredTextPadder.centred(StyledText.render(centred.get(), tags))
                : StyledText.render(expanded, tags);
    }
}
