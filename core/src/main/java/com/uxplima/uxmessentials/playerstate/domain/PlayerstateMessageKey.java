package com.uxplima.uxmessentials.playerstate.domain;

import com.uxplima.uxmessentials.shared.domain.message.MessageKey;

public enum PlayerstateMessageKey implements MessageKey {
    GOD_ON("playerstate.god.on"),
    GOD_OFF("playerstate.god.off"),
    GOD_OTHER_ON("playerstate.god.other-on"),
    GOD_OTHER_OFF("playerstate.god.other-off"),

    FLY_ON("playerstate.fly.on"),
    FLY_OFF("playerstate.fly.off"),
    FLY_OTHER_ON("playerstate.fly.other-on"),
    FLY_OTHER_OFF("playerstate.fly.other-off"),
    FLY_WORLD_DISABLED("playerstate.fly.world-disabled"),
    FLY_REGION_DISABLED("playerstate.fly.region-disabled"),
    GOD_REGION_DISABLED("playerstate.god.region-disabled"),

    HEALED("playerstate.heal.self"),
    HEALED_OTHER("playerstate.heal.other"),

    FED("playerstate.feed.self"),
    FED_OTHER("playerstate.feed.other"),

    FOOD_SET("playerstate.foodlevel.set"),
    FOOD_SET_OTHER("playerstate.foodlevel.set-other"),

    HEALTH_SET("playerstate.health.set"),
    HEALTH_SET_OTHER("playerstate.health.set-other"),

    GAMEMODE_SET("playerstate.gamemode.self"),
    GAMEMODE_SET_OTHER("playerstate.gamemode.other"),
    GAMEMODE_INVALID("playerstate.gamemode.invalid"),

    SPEED_WALK_SET("playerstate.speed.walk-self"),
    SPEED_FLY_SET("playerstate.speed.fly-self"),
    SPEED_WALK_SET_OTHER("playerstate.speed.walk-other"),
    SPEED_FLY_SET_OTHER("playerstate.speed.fly-other"),

    EXTINGUISHED("playerstate.extinguish.self"),
    EXTINGUISHED_OTHER("playerstate.extinguish.other"),

    INVENTORY_CLEARED("playerstate.clearinventory.self"),
    INVENTORY_CLEARED_OTHER("playerstate.clearinventory.other"),
    INVENTORY_CLEAR_CONFIRM("playerstate.clearinventory.confirm"),

    CLEAR_CONFIRM_ON("playerstate.clearinventory.confirm-on"),
    CLEAR_CONFIRM_OFF("playerstate.clearinventory.confirm-off"),

    INVSEE_OPENED("playerstate.invsee.opened"),
    INVSEE_TITLE("playerstate.invsee.title"),
    INVSEE_HUB_TILE("playerstate.invsee.hub-tile"),
    INVSEE_PICK_TITLE("playerstate.invsee.pick-title"),

    ENDERSEE_OPENED("playerstate.endersee.opened"),
    ENDERSEE_TITLE("playerstate.endersee.title"),
    ENDERSEE_HUB_TILE("playerstate.endersee.hub-tile"),
    ENDERSEE_PICK_TITLE("playerstate.endersee.pick-title"),

    OFFLINE_UNAVAILABLE("playerstate.offline.unavailable"),
    OFFLINE_NO_DATA("playerstate.offline.no-data"),
    OFFLINE_READ_FAILED("playerstate.offline.read-failed"),
    OFFLINE_JOINING("playerstate.offline.joining"),
    OFFLINE_VIEW_ONLY_OLD("playerstate.offline.view-only-old"),
    OFFLINE_LOGIN_BUSY("playerstate.offline.login-busy"),

    MIRROR_VIEW_ONLY_EDITED("playerstate.mirror.view-only-edited"),
    MIRROR_VIEW_ONLY_SAVING("playerstate.mirror.view-only-saving"),
    MIRROR_OPEN_REFUSED("playerstate.mirror.open-refused"),
    MIRROR_UNDONE_PRESENT("playerstate.mirror.undone-present"),
    MIRROR_UNDONE_CHANGED("playerstate.mirror.undone-changed"),
    MIRROR_UNDONE_FAILED("playerstate.mirror.undone-failed"),
    MIRROR_PARTLY_SAVED("playerstate.mirror.partly-saved"),
    MIRROR_NOT_RECLAIMED("playerstate.mirror.not-reclaimed"),

    SUICIDE("playerstate.suicide"),

    NEAR_HEADER("playerstate.near.header"),
    NEAR_ENTRY("playerstate.near.entry"),
    NEAR_EMPTY("playerstate.near.empty"),

    NIGHTVISION_ON("playerstate.nightvision.on"),
    NIGHTVISION_OFF("playerstate.nightvision.off"),
    NIGHTVISION_ON_OTHER("playerstate.nightvision.on-other"),
    NIGHTVISION_OFF_OTHER("playerstate.nightvision.off-other"),

    GLOW_ON("playerstate.glow.on"),
    GLOW_OFF("playerstate.glow.off"),
    GLOW_ON_OTHER("playerstate.glow.on-other"),
    GLOW_OFF_OTHER("playerstate.glow.off-other"),
    GLOW_COLOR("playerstate.glow.color"),
    GLOW_COLOR_OTHER("playerstate.glow.color-other"),
    GLOW_COLOR_INVALID("playerstate.glow.color-invalid"),

    PTIME_SET("playerstate.ptime.set"),
    PTIME_RESET("playerstate.ptime.reset"),
    PTIME_INVALID("playerstate.ptime.invalid"),

    PWEATHER_SET("playerstate.pweather.set"),
    PWEATHER_RESET("playerstate.pweather.reset"),
    PWEATHER_INVALID("playerstate.pweather.invalid"),

    EXP_SHOW("playerstate.exp.show"),
    EXP_SHOW_OTHER("playerstate.exp.show-other"),
    EXP_SET("playerstate.exp.set"),
    EXP_SET_OTHER("playerstate.exp.set-other"),

    AIR_SET("playerstate.air.set"),
    AIR_SET_OTHER("playerstate.air.set-other"),

    BURN_SET("playerstate.burn.set"),
    BURN_SET_OTHER("playerstate.burn.set-other"),

    FREEZE_SET("playerstate.ice.set"),
    FREEZE_SET_OTHER("playerstate.ice.set-other"),

    GETPOS_SHOW("playerstate.getpos.show"),
    GETPOS_SHOW_OTHER("playerstate.getpos.show-other"),

    PING_SHOW("playerstate.ping.show"),
    PING_SHOW_OTHER("playerstate.ping.show-other"),

    PLAYTIME_SHOW("playerstate.playtime.show"),
    PLAYTIME_SHOW_OTHER("playerstate.playtime.show-other"),

    PLAYTIME_RESET("playerstate.playtime.reset"),
    PLAYTIME_RESET_OTHER("playerstate.playtime.reset-other"),

    PLAYTIME_RESET_ALL("playerstate.playtime.reset-all"),

    PLAYTIME_SET("playerstate.playtime.set"),
    PLAYTIME_ADD("playerstate.playtime.add"),
    PLAYTIME_TAKE("playerstate.playtime.take"),
    PLAYTIME_BAD_AMOUNT("playerstate.playtime.bad-amount"),

    PLAYTIME_IMPORTED("playerstate.playtime.imported"),
    PLAYTIME_IMPORT_NOTHING("playerstate.playtime.import-nothing"),
    PLAYTIME_IMPORT_ALL_STARTED("playerstate.playtime.import-all-started"),
    PLAYTIME_IMPORT_ALL_DONE("playerstate.playtime.import-all-done"),

    PLAYTIME_GUI_TITLE("playerstate.playtime.gui.title"),
    PLAYTIME_GUI_TITLE_OTHER("playerstate.playtime.gui.title-other"),
    PLAYTIME_GUI_TODAY("playerstate.playtime.gui.today"),
    PLAYTIME_GUI_TODAY_LORE("playerstate.playtime.gui.today-lore"),
    PLAYTIME_GUI_WEEK("playerstate.playtime.gui.week"),
    PLAYTIME_GUI_WEEK_LORE("playerstate.playtime.gui.week-lore"),
    PLAYTIME_GUI_MONTH("playerstate.playtime.gui.month"),
    PLAYTIME_GUI_MONTH_LORE("playerstate.playtime.gui.month-lore"),
    PLAYTIME_GUI_TOTAL("playerstate.playtime.gui.total"),
    PLAYTIME_GUI_TOTAL_LORE("playerstate.playtime.gui.total-lore"),
    PLAYTIME_GUI_LIFETIME("playerstate.playtime.gui.lifetime"),
    PLAYTIME_GUI_LIFETIME_LORE("playerstate.playtime.gui.lifetime-lore"),
    PLAYTIME_GUI_ROW_VALUE("playerstate.playtime.gui.row-value"),
    PLAYTIME_GUI_LIFETIME_VALUE("playerstate.playtime.gui.lifetime-value"),

    REST_DONE("playerstate.rest.done"),
    REST_DONE_OTHER("playerstate.rest.done-other"),
    REST_DISABLED("playerstate.rest.disabled"),

    DEPTH_ABOVE("playerstate.depth.above"),
    DEPTH_AT("playerstate.depth.at"),
    DEPTH_BELOW("playerstate.depth.below"),

    BIOME_SHOW("playerstate.biome.show"),

    SEED_SHOW("playerstate.seed.show"),

    WORLD_SHOW("playerstate.world.show"),

    WORLD_COMMAND_BLOCKED("playerstate.world.command-blocked"),

    COMPASS_SHOW("playerstate.compass.show"),
    COMPASS_NORTH("playerstate.compass.north"),
    COMPASS_NORTH_EAST("playerstate.compass.north-east"),
    COMPASS_EAST("playerstate.compass.east"),
    COMPASS_SOUTH_EAST("playerstate.compass.south-east"),
    COMPASS_SOUTH("playerstate.compass.south"),
    COMPASS_SOUTH_WEST("playerstate.compass.south-west"),
    COMPASS_WEST("playerstate.compass.west"),
    COMPASS_NORTH_WEST("playerstate.compass.north-west"),

    DIMENSION_SHOW("playerstate.dimension.show");

    private final String key;

    PlayerstateMessageKey(String key) {
        this.key = key;
    }

    @Override
    public String key() {
        return key;
    }
}
