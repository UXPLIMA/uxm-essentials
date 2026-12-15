package com.uxplima.uxmessentials.vote.adapter.inbound.gui;

import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import org.bukkit.Material;
import org.bukkit.entity.Player;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;

import com.uxplima.uxmessentials.shared.adapter.inbound.gui.MenuText;
import com.uxplima.uxmessentials.shared.adapter.outbound.BukkitRefs;
import com.uxplima.uxmessentials.shared.adapter.outbound.EngineLog;
import com.uxplima.uxmessentials.shared.adapter.outbound.style.StyledText;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.application.port.Messages;
import com.uxplima.uxmessentials.shared.domain.DurationText;
import com.uxplima.uxmessentials.vote.application.port.VoteRepository;
import com.uxplima.uxmessentials.vote.domain.SiteCooldown;
import com.uxplima.uxmessentials.vote.domain.VoteMessageKey;
import com.uxplima.uxmessentials.vote.domain.VoteSiteCatalog;
import com.uxplima.uxmessentials.vote.domain.VoteSiteSpec;
import com.uxplima.uxmlib.menu.Menus;
import com.uxplima.uxmlib.menu.binding.MenuBindings;
import com.uxplima.uxmlib.menu.runtime.MenuActionContext;
import com.uxplima.uxmlib.menu.runtime.MenuContext;
import com.uxplima.uxmlib.menu.spec.MenuSpecs;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class VoteSitesMenu {

    public static final String SPEC_ID = "vote-sites";

    private static final String SPEC_RESOURCE = "modules/vote/gui/vote-sites.conf";

    public record GuiConfig(boolean enabled, Material votableMaterial, Material cooldownMaterial) {

        private static final Material DEFAULT_VOTABLE = Material.PAPER;

        private static final Material DEFAULT_COOLDOWN = Material.CLOCK;

        public GuiConfig {
            Objects.requireNonNull(votableMaterial, "votableMaterial");
            Objects.requireNonNull(cooldownMaterial, "cooldownMaterial");
        }

        public static Material parseMaterial(String name, Material fallback) {
            Objects.requireNonNull(name, "name");
            Objects.requireNonNull(fallback, "fallback");
            if (name.isBlank()) {
                return fallback;
            }
            try {
                Material parsed = Material.valueOf(name.strip().toUpperCase(Locale.ROOT));
                return parsed == Material.AIR ? fallback : parsed;
            } catch (IllegalArgumentException unknown) {
                return fallback;
            }
        }

        public static GuiConfig defaults() {
            return new GuiConfig(true, DEFAULT_VOTABLE, DEFAULT_COOLDOWN);
        }
    }

    private final Menus menus;
    private final Messages messages;
    private final VoteSiteCatalog catalog;
    private final VoteRepository repository;
    private final GuiConfig guiConfig;

    public VoteSitesMenu(
            Menus menus, Messages messages, VoteSiteCatalog catalog, VoteRepository repository, GuiConfig guiConfig) {
        this.menus = Objects.requireNonNull(menus, "menus");
        this.messages = Objects.requireNonNull(messages, "messages");
        this.catalog = Objects.requireNonNull(catalog, "catalog");
        this.repository = Objects.requireNonNull(repository, "repository");
        this.guiConfig = Objects.requireNonNull(guiConfig, "guiConfig");
    }

    public void register(MenuBindings bindings, Path dataFolder, Logger log) {
        Objects.requireNonNull(bindings, "bindings");
        Objects.requireNonNull(dataFolder, "dataFolder");
        Objects.requireNonNull(log, "log");
        bindings.list("vote:sites", this::entries);
        MenuText.text(
                bindings, "vote_site_icon", ctx -> materialOf(entryOf(ctx)).name());
        MenuText.text(bindings, "vote_site_name", ctx -> entryOf(ctx).spec().name());
        MenuText.markup(bindings, "vote_site_lore", this::lore);
        bindings.action("vote:site-open", this::siteClicked);
        menus.registerSpec(SPEC_ID, MenuSpecs.loadOrBundled(SPEC_RESOURCE, dataFolder, 3, EngineLog.of(log)));
    }

    public boolean isEnabled() {
        return guiConfig.enabled();
    }

    public VoteSiteCatalog catalog() {
        return catalog;
    }

    public void open(Player viewer) {
        Objects.requireNonNull(viewer, "viewer");
        menus.open(viewer, SPEC_ID, new Board(Instant.now()));
    }

    private List<Object> entries(MenuContext ctx) {
        Instant now = ctx.subject(Board.class).openedAt();
        List<VoteSiteSpec> sites = catalog.sites();
        List<Object> entries = new ArrayList<>(sites.size());
        for (VoteSiteSpec site : sites) {
            Optional<Instant> lastVote = repository.lastVoteAtSite(BukkitRefs.toRef(ctx.viewer()), site.service());
            SiteCooldown cooldown = new SiteCooldown(site.name(), lastVote, site.cooldown());
            boolean votable = cooldown.isVotable(now);
            entries.add(new SiteEntry(site, votable, votable ? Duration.ZERO : cooldown.remaining(now)));
        }
        return entries;
    }

    private String lore(MenuContext ctx) {
        SiteEntry entry = entryOf(ctx);
        List<String> lines = new ArrayList<>(2);
        entry.spec().url().ifPresent(url -> lines.add("<cta>" + url + "</cta>"));
        if (entry.votable()) {
            lines.add(messages.resolve(BukkitRefs.toRef(ctx.viewer()), VoteMessageKey.VOTE_GUI_SITE_VOTABLE, Map.of()));
        } else {
            lines.add(messages.resolve(
                    BukkitRefs.toRef(ctx.viewer()),
                    VoteMessageKey.VOTE_GUI_SITE_COOLDOWN,
                    Map.of("time", DurationText.humanize(entry.remaining()))));
        }
        return String.join("\n", lines);
    }

    private void siteClicked(MenuActionContext ctx) {
        SiteEntry entry = ctx.entry(SiteEntry.class);
        if (!entry.votable() || entry.spec().url().isEmpty()) {
            return;
        }
        String url = entry.spec().url().orElseThrow();
        Component link = StyledText.render(messages.resolve(
                        BukkitRefs.toRef(ctx.viewer()), VoteMessageKey.VOTE_GUI_CLICK, Map.of("url", url)))
                .clickEvent(ClickEvent.openUrl(url));
        ctx.player().closeInventory();
        ctx.player().sendMessage(link);
    }

    private Material materialOf(SiteEntry entry) {
        return entry.votable() ? guiConfig.votableMaterial() : guiConfig.cooldownMaterial();
    }

    private static SiteEntry entryOf(MenuContext ctx) {
        return ctx.entry(SiteEntry.class);
    }

    public record Board(Instant openedAt) {

        public Board {
            Objects.requireNonNull(openedAt, "openedAt");
        }
    }

    public record SiteEntry(VoteSiteSpec spec, boolean votable, Duration remaining) {

        public SiteEntry {
            Objects.requireNonNull(spec, "spec");
            Objects.requireNonNull(remaining, "remaining");
        }
    }
}
