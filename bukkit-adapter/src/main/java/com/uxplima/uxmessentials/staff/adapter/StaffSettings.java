package com.uxplima.uxmessentials.staff.adapter;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import org.bukkit.Material;

import com.uxplima.uxmessentials.shared.application.permission.EnforcementPermissions;
import com.uxplima.uxmessentials.shared.application.port.ConfigStore;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class StaffSettings {

    public static final String DEFAULT_MODE = "default";

    private static final int HOTBAR_SLOTS = 9;
    private static final int DEFAULT_FOLLOW_INTERVAL_TICKS = 10;
    private static final Material DEFAULT_VANISH_MATERIAL = Material.SLIME_BALL;
    private static final Material DEFAULT_EXAMINE_MATERIAL = Material.BOOK;
    private static final Material DEFAULT_FREEZE_MATERIAL = Material.PACKED_ICE;
    private static final Material DEFAULT_COMPASS_MATERIAL = Material.COMPASS;
    private static final Material DEFAULT_FOLLOW_MATERIAL = Material.LEAD;
    private static final String DEFAULT_VANISH_NAME = "@staff.gadget.vanish";
    private static final String DEFAULT_EXAMINE_NAME = "@staff.gadget.examine";
    private static final String DEFAULT_FREEZE_NAME = "@staff.gadget.freeze";
    private static final String DEFAULT_COMPASS_NAME = "@staff.gadget.compass";
    private static final String DEFAULT_FOLLOW_NAME = "@staff.gadget.follow";

    private static final List<String> SHIPPED_NAMES = List.of(
            "<accent>ᴠᴀɴɪꜱʜ</accent>",
            "<accent>ᴇxᴀᴍɪɴᴇ</accent>",
            "<accent>ꜰʀᴇᴇᴢᴇ</accent>",
            "<accent>ɴᴀᴠɪɢᴀᴛᴏʀ</accent>",
            "<accent>ꜰᴏʟʟᴏᴡ</accent>",
            "<accent>Vanish</accent>",
            "<accent>Examine</accent>",
            "<accent>Freeze</accent>",
            "<accent>Navigator</accent>",
            "<accent>Follow</accent>");
    private static final List<String> GADGET_NODES = List.of(
            "gadgets.vanish.name",
            "gadgets.examine.name",
            "gadgets.freeze.name",
            "gadgets.compass.name",
            "gadgets.follow.name");
    private static final String DEFAULT_STAFF_CHAT_NODE = EnforcementPermissions.STAFF_CHAT;

    private final boolean vanishOnEnter;
    private final boolean flightOnEnter;
    private final boolean nightVisionOnEnter;
    private final List<GadgetSpec> gadgets;
    private final String staffChatNode;
    private final int followIntervalTicks;

    public StaffSettings(ConfigStore config, Logger log) {
        Objects.requireNonNull(config, "config");
        Objects.requireNonNull(log, "log");
        this.vanishOnEnter = config.getBoolean("vanish-on-enter", true);
        this.flightOnEnter = config.getBoolean("flight-on-enter", true);
        this.nightVisionOnEnter = config.getBoolean("night-vision-on-enter", true);
        this.staffChatNode = config.getString("staff-chat.receive-node", DEFAULT_STAFF_CHAT_NODE);
        this.followIntervalTicks = Math.max(1, config.getInt("follow.interval-ticks", DEFAULT_FOLLOW_INTERVAL_TICKS));
        this.gadgets = List.copyOf(parseGadgets(config, log));
    }

    public boolean vanishOnEnter() {
        return vanishOnEnter;
    }

    public boolean flightOnEnter() {
        return flightOnEnter;
    }

    public boolean nightVisionOnEnter() {
        return nightVisionOnEnter;
    }

    public List<GadgetSpec> gadgets() {
        return gadgets;
    }

    public String staffChatNode() {
        return staffChatNode;
    }

    public int followIntervalTicks() {
        return followIntervalTicks;
    }

    private static List<GadgetSpec> parseGadgets(ConfigStore config, Logger log) {
        List<GadgetSpec> specs = new ArrayList<>();
        parseGadget(config, log, StaffGadget.VANISH, "vanish", 0, DEFAULT_VANISH_MATERIAL, DEFAULT_VANISH_NAME)
                .ifPresent(specs::add);
        parseGadget(config, log, StaffGadget.EXAMINE, "examine", 1, DEFAULT_EXAMINE_MATERIAL, DEFAULT_EXAMINE_NAME)
                .ifPresent(specs::add);
        parseGadget(config, log, StaffGadget.FREEZE, "freeze", 2, DEFAULT_FREEZE_MATERIAL, DEFAULT_FREEZE_NAME)
                .ifPresent(specs::add);
        parseGadget(config, log, StaffGadget.COMPASS, "compass", 3, DEFAULT_COMPASS_MATERIAL, DEFAULT_COMPASS_NAME)
                .ifPresent(specs::add);
        parseGadget(config, log, StaffGadget.FOLLOW, "follow", 4, DEFAULT_FOLLOW_MATERIAL, DEFAULT_FOLLOW_NAME)
                .ifPresent(specs::add);
        if (GADGET_NODES.stream().anyMatch(node -> SHIPPED_NAMES.contains(config.getString(node, "")))) {
            log.info("modules/staff/config.conf still holds the shipped English gadget names; reading the"
                    + " @staff.gadget.* lines from the message files instead, in each staff member's language. Write"
                    + " your own name there to keep one of your own.");
        }
        return specs;
    }

    private static java.util.Optional<GadgetSpec> parseGadget(
            ConfigStore config,
            Logger log,
            StaffGadget gadget,
            String node,
            int defaultSlot,
            Material defaultMaterial,
            String defaultName) {
        String base = "gadgets." + node;
        if (!config.getBoolean(base + ".enabled", true)) {
            return java.util.Optional.empty();
        }
        int slot = config.getInt(base + ".slot", defaultSlot);
        if (slot < 0 || slot >= HOTBAR_SLOTS) {
            log.warn("staff gadget " + node + " has an out-of-range slot " + slot + " (0..8); dropping it");
            return java.util.Optional.empty();
        }
        Material material = parseMaterial(config.getString(base + ".material", ""), defaultMaterial, log, node);
        String name = config.getString(base + ".name", defaultName);
        if (SHIPPED_NAMES.contains(name)) {
            name = defaultName;
        }
        return java.util.Optional.of(new GadgetSpec(gadget, slot, material, name));
    }

    private static Material parseMaterial(String raw, Material fallback, Logger log, String node) {
        if (raw.isBlank()) {
            return fallback;
        }
        Material matched = Material.matchMaterial(raw);
        if (matched == null || !matched.isItem()) {
            log.warn("staff gadget " + node + " has an unknown material '" + raw + "'; using " + fallback);
            return fallback;
        }
        return matched;
    }

    public record GadgetSpec(StaffGadget gadget, int slot, Material material, String name) {

        public GadgetSpec {
            Objects.requireNonNull(gadget, "gadget");
            Objects.requireNonNull(material, "material");
            Objects.requireNonNull(name, "name");
            if (slot < 0 || slot >= HOTBAR_SLOTS) {
                throw new IllegalArgumentException("slot must be 0..8: " + slot);
            }
        }
    }
}
