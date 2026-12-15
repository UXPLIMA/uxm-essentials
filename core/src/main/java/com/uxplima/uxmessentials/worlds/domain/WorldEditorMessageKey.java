package com.uxplima.uxmessentials.worlds.domain;

import com.uxplima.uxmessentials.shared.domain.message.MessageKey;

public enum WorldEditorMessageKey implements MessageKey {
    LIST_TITLE("world.editor.list-title"),
    CREATE_TITLE("world.editor.create-title"),
    MAIN_TITLE("world.editor.main-title"),
    RULES_TITLE("world.editor.rules-title"),
    GENERATION_TITLE("world.editor.generation-title"),
    ACCESS_TITLE("world.editor.access-title"),

    NAV_RULES("world.editor.nav.rules"),

    NAV_RULES_LORE("world.editor.nav.rules-lore"),
    NAV_GENERATION("world.editor.nav.generation"),
    NAV_GENERATION_LORE("world.editor.nav.generation-lore"),
    NAV_ACCESS("world.editor.nav.access"),
    NAV_ACCESS_LORE("world.editor.nav.access-lore"),
    NAV_BACK("world.editor.nav.back"),
    NAV_LOAD("world.editor.nav.load"),
    NAV_LOAD_LORE("world.editor.nav.load-lore"),
    NAV_UNLOAD("world.editor.nav.unload"),
    VALUE_YES("world.editor.value.yes"),
    VALUE_NO("world.editor.value.no"),
    VALUE_ALL_SERVERS("world.editor.value.all-servers"),
    VALUE_ENVIRONMENT_NORMAL("world.editor.value.environment.normal"),
    VALUE_ENVIRONMENT_NETHER("world.editor.value.environment.nether"),
    VALUE_ENVIRONMENT_THE_END("world.editor.value.environment.the-end"),
    VALUE_TYPE_NORMAL("world.editor.value.type.normal"),
    VALUE_TYPE_FLAT("world.editor.value.type.flat"),
    VALUE_TYPE_LARGE_BIOMES("world.editor.value.type.large-biomes"),
    VALUE_TYPE_AMPLIFIED("world.editor.value.type.amplified"),
    NAV_UNLOAD_LORE("world.editor.nav.unload-lore"),
    NAV_PREV("world.editor.nav.prev"),
    NAV_NEXT("world.editor.nav.next"),

    LIST_ENTRY_NAME("world.editor.list.entry-name"),
    LIST_ENTRY_LORE("world.editor.list.entry-lore"),

    CREATE_BUTTON_NAME("world.editor.create.button-name"),
    CREATE_BUTTON_LORE("world.editor.create.button-lore"),
    CREATE_NAME("world.editor.create.name"),
    CREATE_NAME_LORE("world.editor.create.name-lore"),
    CREATE_NAME_PROMPT("world.editor.create.name-prompt"),
    CREATE_NAME_REQUIRED("world.editor.create.name-required"),
    CREATE_ENVIRONMENT("world.editor.create.environment"),
    CREATE_TYPE("world.editor.create.type"),
    CREATE_GENERATOR("world.editor.create.generator"),
    CREATE_SEED("world.editor.create.seed"),
    CREATE_SEED_LORE("world.editor.create.seed-lore"),
    CREATE_SEED_PROMPT("world.editor.create.seed-prompt"),
    CREATE_SEED_INVALID("world.editor.create.seed-invalid"),
    CREATE_ENVIRONMENT_LORE("world.editor.create.environment-lore"),
    CREATE_TYPE_LORE("world.editor.create.type-lore"),
    CREATE_GENERATOR_LORE("world.editor.create.generator-lore"),
    CREATE_CONFIRM("world.editor.create.confirm"),
    CREATE_CONFIRM_LORE("world.editor.create.confirm-lore"),

    MAIN_SUMMARY_NAME("world.editor.main.summary-name"),
    MAIN_SUMMARY_LORE("world.editor.main.summary-lore"),

    GEN_ENVIRONMENT("world.editor.gen.environment"),
    GEN_TYPE("world.editor.gen.type"),
    GEN_GENERATOR("world.editor.gen.generator"),
    GEN_SEED("world.editor.gen.seed"),

    PROPERTY_LORE("world.editor.property.lore"),

    PROP_PVP("world.editor.prop.pvp"),
    PROP_DIFFICULTY("world.editor.prop.difficulty"),
    PROP_FORCE_GAMEMODE("world.editor.prop.force-gamemode"),
    PROP_SPAWN_ANIMALS("world.editor.prop.spawn-animals"),
    PROP_SPAWN_MONSTERS("world.editor.prop.spawn-monsters"),
    PROP_TIME("world.editor.prop.time"),
    PROP_WEATHER("world.editor.prop.weather"),
    PROP_ACCESS_RESTRICTED("world.editor.prop.access-restricted"),
    PROP_PLAYER_LIMIT("world.editor.prop.player-limit"),
    PROP_ENTRY_FEE("world.editor.prop.entry-fee"),
    PROP_PORTAL_NETHER_LINK("world.editor.prop.portal-nether-link"),
    PROP_PORTAL_END_LINK("world.editor.prop.portal-end-link");

    private final String key;

    WorldEditorMessageKey(String key) {
        this.key = key;
    }

    @Override
    public String key() {
        return key;
    }
}
