package com.uxplima.uxmessentials.shared.adapter.outbound.sink;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;
import java.util.function.UnaryOperator;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;

import com.uxplima.uxmessentials.shared.adapter.outbound.style.ChatCentre;
import com.uxplima.uxmessentials.shared.adapter.outbound.style.StyledText;
import com.uxplima.uxmessentials.shared.application.port.MessageSink;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmlib.text.CenteredTextPadder;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class BukkitMessageSink implements MessageSink {

    private final Scheduler scheduler;
    private final String prefixTemplate;
    private final Function<UUID, UnaryOperator<String>> preParse;

    public static final Function<UUID, UnaryOperator<String>> NO_PRE_PARSE = uuid -> UnaryOperator.identity();

    public BukkitMessageSink(Scheduler scheduler, String prefixTemplate) {
        this(scheduler, prefixTemplate, NO_PRE_PARSE);
    }

    public BukkitMessageSink(
            Scheduler scheduler, String prefixTemplate, Function<UUID, UnaryOperator<String>> preParse) {
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.prefixTemplate = Objects.requireNonNull(prefixTemplate, "prefixTemplate");
        this.preParse = Objects.requireNonNull(preParse, "preParse");
    }

    @Override
    public void deliver(PlayerRef viewer, String renderedText) {
        Objects.requireNonNull(viewer, "viewer");
        Objects.requireNonNull(renderedText, "renderedText");
        Component component = component(viewer, renderedText);
        if (viewer.isSystem()) {
            scheduler.onGlobal(() -> Bukkit.getConsoleSender().sendMessage(component));
            return;
        }
        scheduler.onEntity(viewer, () -> sendTo(viewer, component, () -> {}));
    }

    @Override
    public void deliver(PlayerRef viewer, String renderedText, Runnable unreached) {
        Objects.requireNonNull(unreached, "unreached");
        if (viewer.isSystem()) {
            deliver(viewer, renderedText);
            return;
        }
        Objects.requireNonNull(renderedText, "renderedText");
        Component component = component(viewer, renderedText);
        scheduler.onEntity(viewer, () -> sendTo(viewer, component, unreached), unreached);
    }

    private Component component(PlayerRef viewer, String renderedText) {
        UnaryOperator<String> placeholders = preParse.apply(viewer.uuid());
        String expanded = placeholders.apply(renderedText);
        TagResolver prefix = Placeholder.parsed("prefix", placeholders.apply(prefixTemplate));
        Optional<String> centred = ChatCentre.afterMarker(expanded);
        return centred.isPresent()
                ? CenteredTextPadder.centred(StyledText.render(centred.get(), prefix))
                : StyledText.render(expanded, prefix);
    }

    private void sendTo(PlayerRef viewer, Component component, Runnable unreached) {
        Player player = Bukkit.getPlayer(viewer.uuid());
        if (player != null) {
            player.sendMessage(component);
        } else {
            unreached.run();
        }
    }
}
