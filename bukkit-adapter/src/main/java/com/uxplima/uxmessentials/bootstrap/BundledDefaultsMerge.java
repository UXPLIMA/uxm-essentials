package com.uxplima.uxmessentials.bootstrap;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.StringReader;
import java.io.StringWriter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import org.jspecify.annotations.NullMarked;
import org.spongepowered.configurate.CommentedConfigurationNode;
import org.spongepowered.configurate.ConfigurateException;
import org.spongepowered.configurate.hocon.HoconConfigurationLoader;

@NullMarked
final class BundledDefaultsMerge {

    private static final Map<List<Object>, String> FORMER_NAMES = Map.of(
            List.of("storage", "type"), "backend",
            List.of("storage", "pool-size"), "read-pool-size");

    private static final Set<List<Object>> NEVER_APPENDED = Set.of(List.of("storage", "table-prefix"));

    private BundledDefaultsMerge() {}

    static Optional<String> newSettings(String bundled, String baseline, String operator) throws ConfigurateException {
        CommentedConfigurationNode fragment = CommentedConfigurationNode.root();
        collect(parse(bundled), parse(baseline), parse(operator), fragment, List.of());
        return fragment.empty() ? Optional.empty() : Optional.of(render(fragment));
    }

    private static final Pattern TOP_LEVEL_ENTRY = Pattern.compile("^\"([^\"]+)\"\\s*=.*$");

    static String updatedLines(String bundled, String baseline, String operator) {
        Map<String, String> was = topLevelLines(baseline);
        Map<String, String> now = topLevelLines(bundled);
        List<String> lines = new ArrayList<>(Arrays.asList(operator.split("\n", -1)));
        for (Map.Entry<String, String> entry : now.entrySet()) {
            String old = was.get(entry.getKey());
            if (old == null || old.equals(entry.getValue())) {
                continue;
            }
            int at = lines.indexOf(old);
            if (at >= 0 && lines.lastIndexOf(old) == at) {
                lines.set(at, entry.getValue());
            }
        }
        return String.join("\n", lines);
    }

    private static Map<String, String> topLevelLines(String text) {
        Map<String, String> lines = new HashMap<>();
        Set<String> twice = new HashSet<>();
        for (String line : text.split("\n", -1)) {
            Matcher entry = TOP_LEVEL_ENTRY.matcher(line);
            if (entry.matches() && lines.put(entry.group(1), line) != null) {
                twice.add(entry.group(1));
            }
        }
        lines.keySet().removeAll(twice);
        return lines;
    }

    private static void collect(
            CommentedConfigurationNode bundled,
            CommentedConfigurationNode baseline,
            CommentedConfigurationNode operator,
            CommentedConfigurationNode fragment,
            List<Object> path) {
        for (Map.Entry<Object, CommentedConfigurationNode> entry :
                bundled.childrenMap().entrySet()) {
            Object key = entry.getKey();
            CommentedConfigurationNode child = entry.getValue();
            CommentedConfigurationNode theirs = operator.node(key);
            List<Object> at = Stream.concat(path.stream(), Stream.of(key)).toList();
            if (!theirs.virtual()) {
                if (child.isMap() && theirs.isMap()) {
                    collect(child, baseline.node(key), theirs, fragment.node(key), at);
                }
            } else if (baseline.node(key).virtual()
                    && !writtenUnderFormerName(operator, at)
                    && !NEVER_APPENDED.contains(at)) {
                copy(child, fragment.node(key));
            }
        }
    }

    private static boolean writtenUnderFormerName(CommentedConfigurationNode operator, List<Object> path) {
        String former = FORMER_NAMES.get(path);
        return former != null && !operator.node(former).virtual();
    }

    private static void copy(CommentedConfigurationNode from, CommentedConfigurationNode to) {
        to.comment(from.comment());
        if (!from.isMap()) {
            to.raw(from.raw());
            return;
        }
        for (Map.Entry<Object, CommentedConfigurationNode> entry :
                from.childrenMap().entrySet()) {
            copy(entry.getValue(), to.node(entry.getKey()));
        }
        if (to.empty()) {
            to.raw(Map.of());
        }
    }

    private static CommentedConfigurationNode parse(String text) throws ConfigurateException {
        return HoconConfigurationLoader.builder()
                .source(() -> new BufferedReader(new StringReader(text)))
                .build()
                .load();
    }

    private static String render(CommentedConfigurationNode fragment) throws ConfigurateException {
        StringWriter text = new StringWriter();
        HoconConfigurationLoader.builder()
                .sink(() -> new BufferedWriter(text))
                .build()
                .save(fragment);
        return text.toString();
    }
}
