package com.uxplima.uxmessentials.migration.convert.essentialsx.parse;

import java.io.IOException;
import java.io.Reader;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;
import org.spongepowered.configurate.ConfigurationNode;

@NullMarked
public final class JailMuteParser {

    public EssXModeration parseUser(ConfigurationNode root) {
        Optional<EssXMute> mute = root.node("muted").getBoolean(false) ? Optional.of(mute(root)) : Optional.empty();
        Optional<EssXJail> jail = root.node("jailed").getBoolean(false) ? jail(root) : Optional.empty();
        if (mute.isEmpty() && jail.isEmpty()) {
            return EssXModeration.none();
        }
        return new EssXModeration(mute, jail);
    }

    public Map<String, EssXLocation> parseDefinitions(Reader reader) throws IOException {
        return definitions(YamlSource.load(reader));
    }

    private EssXMute mute(ConfigurationNode root) {
        Optional<String> reason = optionalString(root.node("muteReason").getString());
        return new EssXMute(reason, muteExpiry(root));
    }

    private Optional<EssXJail> jail(ConfigurationNode root) {
        String name = root.node("jail").getString();
        if (name == null || name.isBlank()) {
            return Optional.empty();
        }
        ConfigurationNode timestamps = root.node("timestamps");
        return Optional.of(new EssXJail(
                name.strip(),
                positiveMillis(timestamps.node("jail").getLong(0L)),
                positiveMillis(timestamps.node("onlinejail").getLong(0L))));
    }

    private Optional<Long> muteExpiry(ConfigurationNode root) {
        long nested = root.node("timestamps", "mute").getLong(0L);
        long expiry = nested > 0L ? nested : root.node("muteTimeout").getLong(0L);
        return positiveMillis(expiry);
    }

    private Map<String, EssXLocation> definitions(ConfigurationNode root) {
        Map<String, EssXLocation> jails = new LinkedHashMap<>();
        for (Map.Entry<Object, ? extends ConfigurationNode> entry :
                root.node("jails").childrenMap().entrySet()) {
            EssXLocation location = LocationNodes.read(entry.getValue());
            if (location != null) {
                jails.put(String.valueOf(entry.getKey()), location);
            }
        }
        return jails;
    }

    private static Optional<Long> positiveMillis(long value) {
        return value > 0L ? Optional.of(value) : Optional.empty();
    }

    private static Optional<String> optionalString(@Nullable String raw) {
        return raw == null || raw.isBlank() ? Optional.empty() : Optional.of(raw.strip());
    }
}
