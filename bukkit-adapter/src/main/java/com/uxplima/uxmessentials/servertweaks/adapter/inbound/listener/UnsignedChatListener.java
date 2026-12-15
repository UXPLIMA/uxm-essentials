package com.uxplima.uxmessentials.servertweaks.adapter.inbound.listener;

import java.util.List;
import java.util.Objects;

import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;

import io.papermc.paper.chat.ChatRenderer;
import io.papermc.paper.event.player.AsyncChatEvent;

import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.text.Component;

import com.uxplima.uxmessentials.servertweaks.domain.ChatReportPolicy;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class UnsignedChatListener implements Listener {

    private final ChatReportPolicy policy;

    public UnsignedChatListener(ChatReportPolicy policy) {
        this.policy = Objects.requireNonNull(policy, "policy");
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onChat(AsyncChatEvent event) {
        if (!policy.shouldDeliverUnsigned(event.signedMessage().isSystem())) {
            return;
        }
        Player source = event.getPlayer();
        ChatRenderer renderer = event.renderer();
        Component displayName = source.displayName();
        Component message = event.message();
        for (Audience viewer : List.copyOf(event.viewers())) {
            viewer.sendMessage(renderer.render(source, displayName, message, viewer));
        }
        event.setCancelled(true);
    }
}
