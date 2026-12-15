package com.uxplima.uxmessentials.kits.adapter.inbound.gui;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;

import com.uxplima.uxmessentials.kits.adapter.outbound.KitItemCodec;
import com.uxplima.uxmessentials.kits.application.KitAccess;
import com.uxplima.uxmessentials.kits.domain.KitCategory;
import com.uxplima.uxmessentials.kits.domain.KitDefinition;
import com.uxplima.uxmessentials.kits.domain.KitsMessageKey;
import com.uxplima.uxmessentials.shared.adapter.inbound.gui.GuiLayout;
import com.uxplima.uxmessentials.shared.adapter.outbound.papi.PlaceholderApiSupport;
import com.uxplima.uxmessentials.shared.adapter.outbound.style.StyledText;
import com.uxplima.uxmessentials.shared.adapter.outbound.style.Tiles;
import com.uxplima.uxmessentials.shared.application.message.TrustedMarkup;
import com.uxplima.uxmessentials.shared.application.port.Messages;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.message.MessageKey;
import com.uxplima.uxmlib.item.ItemBuilder;
import org.jspecify.annotations.NullMarked;

@NullMarked
final class KitIconRenderer {

    private final Messages messages;
    private final KitAccess access;
    private final GuiLayout layout;
    private final MiniMessage miniMessage;
    private final Clock clock;

    KitIconRenderer(Messages messages, KitAccess access, GuiLayout layout, MiniMessage miniMessage, Clock clock) {
        this.messages = Objects.requireNonNull(messages, "messages");
        this.access = Objects.requireNonNull(access, "access");
        this.layout = Objects.requireNonNull(layout, "layout");
        this.miniMessage = Objects.requireNonNull(miniMessage, "miniMessage");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    ItemStack categoryIcon(PlayerRef viewer, KitCategory category) {
        Component name =
                text(viewer, KitsMessageKey.KIT_MENU_CATEGORY_NAME, Map.of("category", categoryName(category)));
        List<Component> loreLines = new ArrayList<>();
        if (!category.displayLore().isEmpty()) {
            for (String customLine : category.displayLore()) {
                loreLines.add(miniMessage.deserialize(customLine));
            }
        } else {
            loreLines.add(text(viewer, KitsMessageKey.KIT_MENU_CATEGORY_LORE, Map.of()));
        }

        return ItemBuilder.of(categoryMaterial(category))
                .name(Tiles.blankName())
                .lore(Tiles.titled(name, loreLines))
                .build();
    }

    ItemStack icon(PlayerRef viewer, KitDefinition base) {
        KitDefinition kit = access.resolveVariant(viewer, base);
        return ItemBuilder.of(resolveMaterial(viewer, kit))
                .name(Tiles.blankName())
                .lore(Tiles.titled(resolveName(viewer, kit), resolveLore(viewer, kit)))
                .build();
    }

    String kitMaterialName(PlayerRef viewer, KitDefinition variant) {
        return resolveMaterial(viewer, variant).name();
    }

    String kitNameSource(PlayerRef viewer, KitDefinition variant) {
        return nameSource(viewer, variant);
    }

    String kitLoreSource(PlayerRef viewer, KitDefinition variant) {
        return String.join("\n", loreSource(viewer, variant));
    }

    KitDefinition variantOf(PlayerRef viewer, KitDefinition base) {
        return access.resolveVariant(viewer, base);
    }

    String categoryMaterialName(KitCategory category) {
        return categoryMaterial(category).name();
    }

    String categoryNameSource(PlayerRef viewer, KitCategory category) {
        return messages.resolve(
                viewer, KitsMessageKey.KIT_MENU_CATEGORY_NAME, Map.of("category", categoryName(category)));
    }

    private static String categoryName(KitCategory category) {
        return TrustedMarkup.of(category.displayName());
    }

    String categoryLoreSource(PlayerRef viewer, KitCategory category) {
        if (!category.displayLore().isEmpty()) {
            return String.join("\n", category.displayLore());
        }
        return messages.resolve(viewer, KitsMessageKey.KIT_MENU_CATEGORY_LORE, Map.of());
    }

    private Material categoryMaterial(KitCategory category) {
        if (category.displayMaterial().isPresent()) {
            try {
                Material parsed =
                        Material.matchMaterial(category.displayMaterial().get().toUpperCase(java.util.Locale.ROOT));
                if (parsed != null && !parsed.isAir()) {
                    return parsed;
                }
            } catch (IllegalArgumentException absent) {
                // ignored
            }
        }
        return Material.BOOK;
    }

    private String formatDuration(java.time.Duration duration) {
        long seconds = duration.toSeconds();
        if (seconds <= 0) {
            return "0s";
        }
        long h = seconds / 3600;
        long m = (seconds % 3600) / 60;
        long s = seconds % 60;
        StringBuilder sb = new StringBuilder();
        if (h > 0) sb.append(h).append("h ");
        if (m > 0) sb.append(m).append("m ");
        if (s > 0 || sb.length() == 0) sb.append(s).append("s");
        return sb.toString().trim();
    }

    private java.time.Duration remainingCooldown(PlayerRef viewer, KitDefinition kit) {
        var res = access.remaining(viewer, kit);
        if (res.isErr()) {
            return res.errorOrThrow();
        }
        return java.time.Duration.ZERO;
    }

    private String processPlaceholders(PlayerRef viewer, KitDefinition kit, String text) {
        String processed = text;
        processed = processed.replace("%cost%", kit.cost().amount().toPlainString());
        if (processed.contains("%cooldown%")) {
            processed = processed.replace("%cooldown%", formatDuration(remainingCooldown(viewer, kit)));
        }
        if (PlaceholderApiSupport.isPresent()) {
            processed = PlaceholderApiSupport.markupBridge(viewer.uuid()).apply(processed);
        }
        return processed;
    }

    private enum DisplayState {
        UNAVAILABLE,
        NO_PERMISSION,
        CLAIMED,
        ON_COOLDOWN,
        REQUIREMENTS,
        OUT_OF_STOCK,
        UNAFFORDABLE,
        NORMAL
    }

    private DisplayState stateOf(PlayerRef viewer, KitDefinition kit) {
        if (!kit.isAvailableAt(LocalDateTime.now(clock))) {
            return DisplayState.UNAVAILABLE;
        }
        if (!access.hasPermission(viewer, kit)) {
            return DisplayState.NO_PERMISSION;
        }
        if (access.hasClaimedOneTime(viewer, kit)) {
            return DisplayState.CLAIMED;
        }
        if (access.isOnCooldown(viewer, kit)) {
            return DisplayState.ON_COOLDOWN;
        }
        if (!access.meetsRequirements(viewer, kit)) {
            return DisplayState.REQUIREMENTS;
        }
        if (access.isOutOfStock(kit)) {
            return DisplayState.OUT_OF_STOCK;
        }
        if (!access.canAfford(viewer, kit)) {
            return DisplayState.UNAFFORDABLE;
        }
        return DisplayState.NORMAL;
    }

    private Component resolveName(PlayerRef viewer, KitDefinition kit) {
        return StyledText.render(nameSource(viewer, kit));
    }

    private String nameSource(PlayerRef viewer, KitDefinition kit) {
        DisplayState state = stateOf(viewer, kit);
        Optional<String> nameOpt =
                switch (state) {
                    case NO_PERMISSION -> kit.noPermission().name();
                    case CLAIMED -> kit.claimed().name();
                    case ON_COOLDOWN -> kit.cooldownDisplay().name();
                    case REQUIREMENTS -> kit.requirementsDisplay().name();
                    case UNAFFORDABLE -> kit.unaffordable().name();
                    case NORMAL -> kit.display().name();
                    case UNAVAILABLE, OUT_OF_STOCK -> Optional.empty();
                };
        if (nameOpt.isPresent()) {
            return processPlaceholders(viewer, kit, nameOpt.get());
        }
        KitsMessageKey defaultKey =
                switch (state) {
                    case UNAVAILABLE -> KitsMessageKey.KIT_MENU_UNAVAILABLE_NAME;
                    case OUT_OF_STOCK -> KitsMessageKey.KIT_MENU_OUT_OF_STOCK_NAME;
                    default -> KitsMessageKey.KIT_MENU_ENTRY_NAME;
                };
        String rawName =
                messages.resolve(viewer, defaultKey, Map.of("kit", kit.id().value()));
        return processPlaceholders(viewer, kit, rawName);
    }

    private Material resolveMaterial(PlayerRef viewer, KitDefinition kit) {
        DisplayState state = stateOf(viewer, kit);
        switch (state) {
            case UNAVAILABLE -> {
                return Material.CLOCK;
            }
            case OUT_OF_STOCK -> {
                return Material.BARRIER;
            }
            default -> {}
        }
        Optional<String> matOpt =
                switch (state) {
                    case NO_PERMISSION -> kit.noPermission().material();
                    case CLAIMED -> kit.claimed().material();
                    case ON_COOLDOWN -> kit.cooldownDisplay().material();
                    case REQUIREMENTS -> kit.requirementsDisplay().material();
                    case UNAFFORDABLE -> kit.unaffordable().material();
                    case NORMAL -> kit.display().material();
                    case UNAVAILABLE, OUT_OF_STOCK -> Optional.empty();
                };

        if (matOpt.isPresent()) {
            try {
                Material mat = Material.matchMaterial(matOpt.get().toUpperCase(java.util.Locale.ROOT));
                if (mat != null && !mat.isAir()) {
                    return mat;
                }
            } catch (IllegalArgumentException absent) {
                // ignored
            }
        }

        if (kit.items().isEmpty()) {
            return layout.fallbackIcon();
        }
        Material type = KitItemCodec.decode(kit.items().get(0)).getType();
        return type.isAir() ? layout.fallbackIcon() : type;
    }

    private List<Component> resolveLore(PlayerRef viewer, KitDefinition kit) {
        List<Component> lines = new ArrayList<>();
        for (String line : loreSource(viewer, kit)) {
            lines.add(StyledText.render(line));
        }
        return lines;
    }

    private List<String> loreSource(PlayerRef viewer, KitDefinition kit) {
        DisplayState state = stateOf(viewer, kit);
        if (state == DisplayState.UNAVAILABLE || state == DisplayState.OUT_OF_STOCK) {
            return lockedLoreSource(viewer, kit, state);
        }
        List<String> stateLore =
                switch (state) {
                    case NO_PERMISSION -> kit.noPermission().lore();
                    case CLAIMED -> kit.claimed().lore();
                    case ON_COOLDOWN -> kit.cooldownDisplay().lore();
                    case REQUIREMENTS -> kit.requirementsDisplay().lore();
                    case UNAFFORDABLE -> kit.unaffordable().lore();
                    case NORMAL -> List.of();
                    case UNAVAILABLE, OUT_OF_STOCK -> List.of();
                };
        boolean hasOverride = !stateLore.isEmpty();
        List<String> rawLore = hasOverride ? stateLore : kit.display().lore();

        List<String> about = new ArrayList<>();
        for (String line : rawLore) {
            about.add(processPlaceholders(viewer, kit, line));
        }

        List<String> facts = new ArrayList<>();
        appendRequirementStatus(viewer, kit, facts);

        List<String> actions = new ArrayList<>();
        if (!hasOverride) {
            java.time.Duration left = remainingCooldown(viewer, kit);
            java.time.Duration shown =
                    left.isZero() || left.isNegative() ? java.time.Duration.ofSeconds(kit.cooldownSeconds()) : left;
            if (!shown.isZero()) {
                facts.add(resolve(
                        viewer,
                        KitsMessageKey.KIT_MENU_LORE_COOLDOWN,
                        Map.of("seconds", com.uxplima.uxmlib.common.Durations.format(shown))));
            }
            if (kit.isOneTime()) {
                facts.add(resolve(viewer, KitsMessageKey.KIT_MENU_LORE_ONETIME, Map.of()));
            }
            if (kit.hasCost()) {
                facts.add(resolve(
                        viewer,
                        KitsMessageKey.KIT_MENU_LORE_COST,
                        Map.of("amount", kit.cost().amount().toPlainString())));
            }
            actions.add(resolve(
                    viewer,
                    KitsMessageKey.KIT_MENU_LORE_CLAIMABLE,
                    Map.of("kit", kit.id().value())));
        }
        if (kit.preview()) {
            actions.add(resolve(viewer, KitsMessageKey.KIT_MENU_PREVIEW_HINT, Map.of()));
        }
        return shaped(viewer, about, facts, actions);
    }

    private List<String> shaped(PlayerRef viewer, List<String> about, List<String> facts, List<String> actions) {
        List<String> lines = new ArrayList<>();
        lines.add(resolve(viewer, KitsMessageKey.KIT_MENU_LORE_CRUMB, Map.of()));
        if (!about.isEmpty()) {
            lines.add("");
            lines.add(resolve(viewer, KitsMessageKey.KIT_MENU_LORE_DESCRIPTION_HEAD, Map.of()));
            about.forEach(line -> lines.add("    " + line));
        }
        if (!facts.isEmpty()) {
            lines.add("");
            lines.add(resolve(viewer, KitsMessageKey.KIT_MENU_LORE_INFORMATION_HEAD, Map.of()));
            facts.forEach(line -> lines.add("    " + line));
        }
        if (!actions.isEmpty()) {
            lines.add("");
            lines.addAll(actions);
        }
        return lines;
    }

    private List<String> lockedLoreSource(PlayerRef viewer, KitDefinition kit, DisplayState state) {
        List<String> about = new ArrayList<>();
        for (String line : kit.display().lore()) {
            about.add(processPlaceholders(viewer, kit, line));
        }
        KitsMessageKey reason = state == DisplayState.UNAVAILABLE
                ? KitsMessageKey.KIT_MENU_LORE_UNAVAILABLE
                : KitsMessageKey.KIT_MENU_LORE_OUT_OF_STOCK;
        List<String> facts =
                List.of(resolve(viewer, reason, Map.of("kit", kit.id().value())));
        List<String> actions =
                kit.preview() ? List.of(resolve(viewer, KitsMessageKey.KIT_MENU_PREVIEW_HINT, Map.of())) : List.of();
        return shaped(viewer, about, facts, actions);
    }

    private void appendRequirementStatus(PlayerRef viewer, KitDefinition kit, List<String> lines) {
        if (!kit.hasRequirements()) {
            return;
        }
        for (com.uxplima.uxmessentials.kits.domain.KitRequirement requirement : kit.requirements()) {
            boolean met = access.meetsRequirement(viewer, requirement);
            KitsMessageKey key = met ? KitsMessageKey.KIT_REQUIREMENT_MET : KitsMessageKey.KIT_REQUIREMENT_UNMET;
            lines.add(resolve(viewer, key, Map.of("condition", requirement.asText())));
        }
    }

    private Component text(PlayerRef viewer, MessageKey key, Map<String, String> placeholders) {
        return StyledText.render(resolve(viewer, key, placeholders));
    }

    private String resolve(PlayerRef viewer, MessageKey key, Map<String, String> placeholders) {
        return messages.resolve(viewer, key, placeholders);
    }
}
