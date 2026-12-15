package com.uxplima.uxmessentials.skin.application;

import java.time.Duration;
import java.util.List;
import java.util.Objects;

import com.uxplima.uxmessentials.shared.application.port.ConfigStore;
import com.uxplima.uxmessentials.skin.domain.SkinPolicy;
import org.jspecify.annotations.NullMarked;

@NullMarked
public record SkinConfig(
        boolean enabled,
        boolean nameSource,
        boolean urlSource,
        boolean fileSource,
        boolean bedrockSource,
        boolean premiumSkin,
        List<String> defaultPool,
        Duration loginTimeout,
        boolean bedrockRefreshOnJoin,
        int bedrockRetries,
        Duration cooldown,
        List<String> blockedSkins,
        List<String> restrictedSkins,
        List<String> allowedUrlHosts,
        String mineskinApiKey,
        String skinFolder) {

    private static final int DEFAULT_LOGIN_TIMEOUT_SECONDS = 3;
    private static final int DEFAULT_BEDROCK_RETRIES = 2;
    private static final int DEFAULT_COOLDOWN_SECONDS = 30;
    private static final List<String> DEFAULT_URL_HOSTS = List.of("i.imgur.com", "textures.minecraft.net");
    private static final String DEFAULT_FOLDER = "skins";

    public SkinConfig {
        defaultPool = List.copyOf(Objects.requireNonNull(defaultPool, "defaultPool"));
        blockedSkins = List.copyOf(Objects.requireNonNull(blockedSkins, "blockedSkins"));
        restrictedSkins = List.copyOf(Objects.requireNonNull(restrictedSkins, "restrictedSkins"));
        allowedUrlHosts = List.copyOf(Objects.requireNonNull(allowedUrlHosts, "allowedUrlHosts"));
        Objects.requireNonNull(loginTimeout, "loginTimeout");
        Objects.requireNonNull(cooldown, "cooldown");
        Objects.requireNonNull(mineskinApiKey, "mineskinApiKey");
        Objects.requireNonNull(skinFolder, "skinFolder");
    }

    public static SkinConfig from(ConfigStore config) {
        Objects.requireNonNull(config, "config");
        return new SkinConfig(
                config.getBoolean("enabled", false),
                config.getBoolean("sources.name", true),
                config.getBoolean("sources.url", true),
                config.getBoolean("sources.file", true),
                config.getBoolean("sources.bedrock", true),
                config.getBoolean("login.premium-skin", true),
                config.getStringList("login.default-pool", List.of()),
                seconds(config.getInt("login.timeout-seconds", DEFAULT_LOGIN_TIMEOUT_SECONDS)),
                config.getBoolean("bedrock.refresh-on-join", true),
                Math.max(0, config.getInt("bedrock.retries", DEFAULT_BEDROCK_RETRIES)),
                seconds(config.getInt("limits.cooldown-seconds", DEFAULT_COOLDOWN_SECONDS)),
                config.getStringList("limits.blocked-skins", List.of()),
                config.getStringList("limits.restricted-skins", List.of()),
                config.getStringList("limits.allowed-url-hosts", DEFAULT_URL_HOSTS),
                config.getString("mineskin.api-key", ""),
                config.getString("mineskin.folder", DEFAULT_FOLDER));
    }

    public static SkinConfig defaults() {
        return from(new ConfigStore() {
            @Override
            public boolean getBoolean(String path, boolean fallback) {
                return fallback;
            }

            @Override
            public String getString(String path, String fallback) {
                return fallback;
            }

            @Override
            public int getInt(String path, int fallback) {
                return fallback;
            }
        });
    }

    public SkinPolicy policy() {
        return new SkinPolicy(blockedSkins, restrictedSkins, allowedUrlHosts, defaultPool);
    }

    public SkinConfig withBlockedSkins(List<String> blocked) {
        return new SkinConfig(
                enabled,
                nameSource,
                urlSource,
                fileSource,
                bedrockSource,
                premiumSkin,
                defaultPool,
                loginTimeout,
                bedrockRefreshOnJoin,
                bedrockRetries,
                cooldown,
                blocked,
                restrictedSkins,
                allowedUrlHosts,
                mineskinApiKey,
                skinFolder);
    }

    public SkinConfig withRestrictedSkins(List<String> restricted) {
        return new SkinConfig(
                enabled,
                nameSource,
                urlSource,
                fileSource,
                bedrockSource,
                premiumSkin,
                defaultPool,
                loginTimeout,
                bedrockRefreshOnJoin,
                bedrockRetries,
                cooldown,
                blockedSkins,
                restricted,
                allowedUrlHosts,
                mineskinApiKey,
                skinFolder);
    }

    public SkinConfig withAllowedUrlHosts(List<String> hosts) {
        return new SkinConfig(
                enabled,
                nameSource,
                urlSource,
                fileSource,
                bedrockSource,
                premiumSkin,
                defaultPool,
                loginTimeout,
                bedrockRefreshOnJoin,
                bedrockRetries,
                cooldown,
                blockedSkins,
                restrictedSkins,
                hosts,
                mineskinApiKey,
                skinFolder);
    }

    public SkinConfig withDefaultPool(List<String> pool) {
        return new SkinConfig(
                enabled,
                nameSource,
                urlSource,
                fileSource,
                bedrockSource,
                premiumSkin,
                pool,
                loginTimeout,
                bedrockRefreshOnJoin,
                bedrockRetries,
                cooldown,
                blockedSkins,
                restrictedSkins,
                allowedUrlHosts,
                mineskinApiKey,
                skinFolder);
    }

    private static Duration seconds(int value) {
        return Duration.ofSeconds(Math.max(0, value));
    }
}
