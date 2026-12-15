package com.uxplima.uxmessentials.shared.adapter.outbound.hud;

import java.lang.management.ManagementFactory;
import java.time.Duration;
import java.util.Objects;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;

import com.uxplima.uxmessentials.shared.adapter.outbound.papi.PlaceholderShield;
import com.uxplima.uxmessentials.shared.adapter.outbound.style.StyledText;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class BuiltinTokens {

    private static final PlainTextComponentSerializer PLAIN = PlainTextComponentSerializer.plainText();
    private static final long BYTES_PER_MB = 1024L * 1024L;

    private BuiltinTokens() {}

    public static String apply(Player player, String source) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(source, "source");
        if (source.indexOf('{') < 0) {
            return source;
        }
        String out = source;
        out = replace(out, "{player}", () -> PlaceholderShield.shield(StyledText.escape(player.getName())));
        out = replace(out, "{displayname}", () -> PlaceholderShield.shield(StyledText.escape(displayName(player))));
        out = replace(
                out,
                "{online}",
                () -> Integer.toString(Bukkit.getOnlinePlayers().size()));
        out = replace(out, "{max_players}", () -> Integer.toString(Bukkit.getMaxPlayers()));
        out = replace(out, "{world}", () -> player.getWorld().getName());
        out = replace(out, "{ping}", () -> Integer.toString(player.getPing()));
        out = replace(out, "{tps}", BuiltinTokens::tps);
        out = replace(out, "{tps_colored}", BuiltinTokens::tpsColored);
        out = replace(out, "{uptime}", BuiltinTokens::uptime);
        out = replace(out, "{ram_used}", () -> Long.toString(usedMemoryMb()));
        out = replace(out, "{ram_max}", () -> Long.toString(Runtime.getRuntime().maxMemory() / BYTES_PER_MB));
        return out;
    }

    private static String tps() {
        return formatTps(oneMinuteTps());
    }

    private static String tpsColored() {
        double value = oneMinuteTps();
        String colour = value >= 18.0 ? "green" : value >= 15.0 ? "yellow" : "red";
        return "<" + colour + ">" + formatTps(value) + "</" + colour + ">";
    }

    private static double oneMinuteTps() {
        double[] live = Bukkit.getTPS();
        return live.length > 0 ? Math.min(20.0, live[0]) : 20.0;
    }

    private static String formatTps(double value) {
        return new java.math.BigDecimal(value)
                .setScale(2, java.math.RoundingMode.HALF_UP)
                .stripTrailingZeros()
                .toPlainString();
    }

    private static String uptime() {
        return compact(Duration.ofMillis(ManagementFactory.getRuntimeMXBean().getUptime()));
    }

    private static long usedMemoryMb() {
        Runtime runtime = Runtime.getRuntime();
        return (runtime.totalMemory() - runtime.freeMemory()) / BYTES_PER_MB;
    }

    private static String compact(Duration duration) {
        long total = Math.max(0, duration.toSeconds());
        if (total == 0) {
            return "0s";
        }
        StringBuilder out = new StringBuilder();
        appendUnit(out, total / 86_400, 'd');
        appendUnit(out, total % 86_400 / 3_600, 'h');
        appendUnit(out, total % 3_600 / 60, 'm');
        appendUnit(out, total % 60, 's');
        return out.toString();
    }

    private static void appendUnit(StringBuilder out, long value, char unit) {
        if (value > 0) {
            out.append(value).append(unit);
        }
    }

    private static String replace(String source, String token, java.util.function.Supplier<String> value) {
        if (!source.contains(token)) {
            return source;
        }
        return source.replace(token, value.get());
    }

    private static String displayName(Player player) {
        String plain = PLAIN.serialize(player.displayName());
        return plain.isEmpty() ? player.getName() : plain;
    }
}
