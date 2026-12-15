package com.uxplima.uxmessentials.holograms.adapter.outbound;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.function.UnaryOperator;

import org.bukkit.entity.Player;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.JoinConfiguration;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;

import com.uxplima.uxmessentials.holograms.domain.Hologram;
import com.uxplima.uxmessentials.holograms.domain.HologramLine;
import com.uxplima.uxmessentials.holograms.domain.HologramType;
import com.uxplima.uxmessentials.shared.adapter.outbound.board.BoardHeads;
import com.uxplima.uxmessentials.shared.adapter.outbound.hud.HudText;
import com.uxplima.uxmessentials.shared.adapter.outbound.papi.PlaceholderApiSupport;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
public final class HologramViewerText {

    private final Function<UUID, UnaryOperator<String>> bridgeFactory;
    private final ParsedText parsed;
    private final Supplier<TagResolver> globalTags;
    private final BoardHeads heads;
    private final HologramPageState pageState;

    public HologramViewerText(
            Function<UUID, UnaryOperator<String>> bridgeFactory,
            MiniMessage miniMessage,
            Supplier<TagResolver> globalTags,
            BoardHeads heads,
            HologramPageState pageState) {
        this.bridgeFactory = Objects.requireNonNull(bridgeFactory, "bridgeFactory");
        this.parsed = new ParsedText(Objects.requireNonNull(miniMessage, "miniMessage"));
        this.globalTags = Objects.requireNonNull(globalTags, "globalTags");
        this.heads = Objects.requireNonNull(heads, "heads");
        this.pageState = Objects.requireNonNull(pageState, "pageState");
    }

    boolean hasPerViewerText(Hologram hologram) {
        Objects.requireNonNull(hologram, "hologram");
        if (hologram.type() != HologramType.TEXT) {
            return false;
        }
        if (hologram.isMultiPage()) {
            return true;
        }
        for (HologramLine line : hologram.lines()) {
            if (PlaceholderApiSupport.hasPlaceholder(line.value())
                    || HologramTokens.hasToken(line.value())
                    || HudText.isCatalogLine(line.value())
                    || BoardHeads.mentionsReader(line.value())) {
                return true;
            }
        }
        return false;
    }

    int pageOf(Player viewer, Hologram hologram) {
        Objects.requireNonNull(viewer, "viewer");
        Objects.requireNonNull(hologram, "hologram");
        return hologram.isMultiPage()
                ? pageState.currentPage(hologram.name().value(), viewer.getUniqueId(), hologram.pageCount())
                : 0;
    }

    Component textFor(Player viewer, Hologram hologram, int phase) {
        Objects.requireNonNull(viewer, "viewer");
        Objects.requireNonNull(hologram, "hologram");
        UUID uuid = viewer.getUniqueId();
        UnaryOperator<String> bridge = bridgeFactory.apply(uuid);
        TagResolver tags = globalTags.get();
        int pages = hologram.pageCount();
        int page = pageOf(viewer, hologram);
        List<HologramLine> lines = hologram.isMultiPage() ? hologram.pageLines(page) : hologram.lines();
        List<Component> resolved = new ArrayList<>(lines.size());
        for (HologramLine line : lines) {
            String written = HudText.lineFor(uuid, line.value());
            String tokens = HologramTokens.resolve(written, viewer.getName(), page + 1, pages);
            String source = HologramAnimations.expand(bridge.apply(tokens), phase);
            resolved.add(parsed.parse(source, withHeads(source, tags, uuid, viewer.getName())));
        }
        return Component.join(JoinConfiguration.newlines(), resolved);
    }

    Component sharedText(Hologram hologram, UnaryOperator<String> globalBridge, int phase) {
        Objects.requireNonNull(hologram, "hologram");
        Objects.requireNonNull(globalBridge, "globalBridge");
        TagResolver tags = globalTags.get();
        List<Component> resolved = new ArrayList<>(hologram.lines().size());
        for (HologramLine line : hologram.lines()) {
            String source = HologramAnimations.expand(globalBridge.apply(line.value()), phase);
            resolved.add(parsed.parse(source, withHeads(source, tags, null, null)));
        }
        return Component.join(JoinConfiguration.newlines(), resolved);
    }

    private TagResolver withHeads(String source, TagResolver tags, @Nullable UUID reader, @Nullable String readerName) {
        return BoardHeads.mentions(source) ? TagResolver.resolver(heads.tags(reader, readerName), tags) : tags;
    }
}
