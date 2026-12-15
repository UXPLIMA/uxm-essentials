package com.uxplima.uxmessentials.communication.adapter.inbound.listener;

import java.util.Objects;
import java.util.UUID;
import java.util.function.BiFunction;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;

import io.papermc.paper.event.player.AsyncChatEvent;

import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.event.HoverEvent;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;

import com.uxplima.uxmessentials.communication.adapter.outbound.ChatMeta;
import com.uxplima.uxmessentials.communication.adapter.outbound.ChatMetaSource;
import com.uxplima.uxmessentials.communication.adapter.outbound.ChatPlaceholderExpander;
import com.uxplima.uxmessentials.communication.domain.ChatFormatPolicy;
import com.uxplima.uxmessentials.communication.domain.LegacyChatCodes;
import com.uxplima.uxmessentials.shared.adapter.outbound.style.StyledText;
import com.uxplima.uxmessentials.shared.application.permission.SocialPermissions;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmlib.text.Text;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class ChatFormatListener implements Listener {

    private static final String FORMAT_PERMISSION = SocialPermissions.COMMUNICATION_CHAT_FORMAT;
    private final BooleanSupplier leftToChat;

    private final Supplier<ChatFormatPolicy> policy;
    private final ChatMetaSource metaSource;
    private final ChatPlaceholderExpander expander;
    private final BiFunction<UUID, String, String> affixLines;

    public ChatFormatListener(
            Supplier<ChatFormatPolicy> policy,
            ChatMetaSource metaSource,
            ChatPlaceholderExpander expander,
            BiFunction<UUID, String, String> affixLines,
            BooleanSupplier leftToChat) {
        this.policy = Objects.requireNonNull(policy, "policy");
        this.metaSource = Objects.requireNonNull(metaSource, "metaSource");
        this.expander = Objects.requireNonNull(expander, "expander");
        this.affixLines = Objects.requireNonNull(affixLines, "affixLines");
        this.leftToChat = Objects.requireNonNull(leftToChat, "leftToChat");
    }

    @EventHandler(priority = EventPriority.NORMAL, ignoreCancelled = true)
    public void onChat(AsyncChatEvent event) {
        if (leftToChat.getAsBoolean()) {
            return;
        }
        ChatFormatPolicy current = policy.get();
        if (!current.enabled()) {
            return;
        }
        Player speaker = event.getPlayer();
        ChatMeta meta = metaSource.metaFor(speaker.getUniqueId());
        String format = expander.expand(
                speaker.getUniqueId(), current.formatFor(meta.primaryGroup().orElse(null)));
        boolean parseMessage = current.allowPlayerFormat() && speaker.hasPermission(FORMAT_PERMISSION);
        Rendering rendering = new Rendering(
                format,
                meta.prefix(),
                meta.suffix(),
                speaker.getName(),
                speaker.getWorld().getName(),
                parseMessage,
                current.nameHover(),
                current.nameClick(),
                affixLines,
                expander,
                speaker.getUniqueId());
        event.renderer((source, sourceDisplayName, message, viewer) ->
                rendering.render(sourceDisplayName, message, readerOf(viewer)));
    }

    private static UUID readerOf(Audience viewer) {
        return viewer instanceof Player player ? player.getUniqueId() : PlayerRef.SYSTEM_UUID;
    }

    private record Rendering(
            String format,
            String prefix,
            String suffix,
            String name,
            String world,
            boolean parseMessage,
            String nameHover,
            String nameClick,
            BiFunction<UUID, String, String> affixLines,
            ChatPlaceholderExpander expander,
            UUID speaker) {

        Component render(Component displayName, Component message, UUID reader) {
            TagResolver messageTag = messageTag(message);
            UUID relationalReader = PlayerRef.SYSTEM_UUID.equals(reader) ? speaker : reader;
            return StyledText.render(
                    expander.expandRelational(relationalReader, speaker, format),
                    affixTag("prefix", affixLines.apply(reader, prefix)),
                    affixTag("suffix", affixLines.apply(reader, suffix)),
                    Text.component("display_name", decorate(displayName)),
                    Text.placeholder("name", name),
                    Text.placeholder("world", world),
                    messageTag);
        }

        private TagResolver messageTag(Component message) {
            String raw = Text.plain(message);
            if (parseMessage && !Text.stripTags(raw).equals(raw)) {
                return Text.parsed("message", raw);
            }
            return Text.component("message", message);
        }

        private static TagResolver affixTag(String key, String affix) {
            if (LegacyChatCodes.containsLegacyCodes(affix)) {
                return Text.component(key, legacy(affix));
            }
            return Text.parsed(key, affix);
        }

        private static Component legacy(String affix) {
            LegacyComponentSerializer serializer = affix.indexOf(LegacyComponentSerializer.SECTION_CHAR) >= 0
                    ? LegacyComponentSerializer.legacySection()
                    : LegacyComponentSerializer.legacyAmpersand();
            return serializer.deserialize(affix);
        }

        private Component decorate(Component displayName) {
            Component result = displayName;
            if (!nameHover.isBlank()) {
                result = result.hoverEvent(
                        HoverEvent.showText(StyledText.render(nameHover, Text.placeholder("name", name))));
            }
            if (!nameClick.isBlank()) {
                result = result.clickEvent(ClickEvent.suggestCommand(nameClick.replace("{name}", name)));
            }
            return result;
        }
    }
}
