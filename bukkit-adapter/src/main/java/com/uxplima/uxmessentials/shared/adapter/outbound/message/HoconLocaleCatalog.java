package com.uxplima.uxmessentials.shared.adapter.outbound.message;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Supplier;

import com.uxplima.uxmessentials.shared.application.port.LocaleCatalog;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.domain.message.MessageKey;
import com.uxplima.uxmlib.text.style.StyleTokens;
import com.uxplima.uxmlib.text.style.Theme;
import com.uxplima.uxmlib.text.style.Typography;
import org.jspecify.annotations.NullMarked;
import org.spongepowered.configurate.ConfigurateException;
import org.spongepowered.configurate.ConfigurationNode;
import org.spongepowered.configurate.hocon.HoconConfigurationLoader;

@NullMarked
public final class HoconLocaleCatalog implements LocaleCatalog {

    private static final String RESOURCE_DIR = "messages/";

    private static final String META_PREFIX = "meta.";

    private static final String SMALL_CAPS_KEY = META_PREFIX + "small-caps";

    private final Logger log;
    private final Path messagesDir;
    private final Supplier<Theme> theme;
    private final AtomicReference<Map<String, Map<String, String>>> byLanguage;

    private final ConcurrentHashMap<String, Boolean> written = new ConcurrentHashMap<>();

    private volatile boolean everyLanguageLoaded;

    public HoconLocaleCatalog(Logger log, Path messagesDir, Supplier<Theme> theme) {
        this.log = Objects.requireNonNull(log, "log");
        this.messagesDir = Objects.requireNonNull(messagesDir, "messagesDir");
        this.theme = Objects.requireNonNull(theme, "theme");
        this.byLanguage = new AtomicReference<>(
                Map.of(Locale.ENGLISH.getLanguage(), loadLanguage(Locale.ENGLISH.getLanguage(), false)));
    }

    @Override
    public String template(Locale locale, MessageKey key) {
        Objects.requireNonNull(locale, "locale");
        Objects.requireNonNull(key, "key");
        String fromLocale = tableFor(locale.getLanguage()).get(key.key());
        if (fromLocale != null) {
            return fromLocale;
        }
        String fromEnglish = tableFor(Locale.ENGLISH.getLanguage()).get(key.key());
        return fromEnglish != null ? fromEnglish : key.key();
    }

    @Override
    public Set<Locale> loadedLocales() {
        Set<Locale> locales = new LinkedHashSet<>();
        locales.add(Locale.ENGLISH);
        for (String language : snapshot().keySet()) {
            locales.add(Locale.forLanguageTag(language));
        }
        return Set.copyOf(locales);
    }

    @Override
    public boolean declares(String key) {
        Objects.requireNonNull(key, "key");
        if (anyLoadedTableHolds(key)) {
            return true;
        }
        if (everyLanguageLoaded) {
            return false;
        }
        for (Locale locale : availableLocales()) {
            tableFor(locale.getLanguage());
        }
        everyLanguageLoaded = true;
        return anyLoadedTableHolds(key);
    }

    private boolean anyLoadedTableHolds(String key) {
        for (Map<String, String> table : snapshot().values()) {
            if (table.containsKey(key)) {
                return true;
            }
        }
        return false;
    }

    @Override
    public Set<Locale> availableLocales() {
        Set<Locale> locales = new LinkedHashSet<>(loadedLocales());
        if (!Files.isDirectory(messagesDir)) {
            return Set.copyOf(locales);
        }
        try (java.util.stream.Stream<Path> files = Files.list(messagesDir)) {
            files.map(file -> file.getFileName().toString())
                    .filter(name -> name.startsWith("messages_") && name.endsWith(".conf"))
                    .map(name -> name.substring("messages_".length(), name.length() - ".conf".length()))
                    .filter(language -> !language.isEmpty())
                    .forEach(language -> locales.add(Locale.forLanguageTag(language)));
        } catch (java.io.IOException unreadable) {
            log.warn("event=catalog_list_failed dir={} error={}", messagesDir, unreadable.toString());
        }
        return Set.copyOf(locales);
    }

    @Override
    public boolean covers(Locale locale) {
        Objects.requireNonNull(locale, "locale");
        String language = locale.getLanguage();
        if (language.isEmpty()) {
            return false;
        }
        return written.computeIfAbsent(
                language,
                key -> getClass().getClassLoader().getResource(RESOURCE_DIR + "messages_" + key + ".conf") != null
                        || Files.isRegularFile(messagesDir.resolve("messages_" + key + ".conf")));
    }

    @Override
    public void reload() {
        Map<String, Map<String, String>> current = snapshot();
        Map<String, Map<String, String>> candidate = new java.util.HashMap<>();
        for (String language : current.keySet()) {
            candidate.put(language, loadLanguage(language, true));
        }
        candidate.computeIfAbsent(Locale.ENGLISH.getLanguage(), language -> loadLanguage(language, true));
        byLanguage.set(Map.copyOf(candidate));
        written.clear();
        everyLanguageLoaded = false;
    }

    private Map<String, String> tableFor(String language) {
        while (true) {
            Map<String, Map<String, String>> current = snapshot();
            Map<String, String> found = current.get(language);
            if (found != null) {
                return found;
            }
            Map<String, String> loaded = loadLanguage(language, false);
            Map<String, Map<String, String>> expanded = new java.util.HashMap<>(current);
            expanded.put(language, loaded);
            if (byLanguage.compareAndSet(current, Map.copyOf(expanded))) {
                return loaded;
            }
        }
    }

    private Map<String, Map<String, String>> snapshot() {
        return Objects.requireNonNull(byLanguage.get(), "byLanguage");
    }

    private Map<String, String> loadLanguage(String language, boolean failOnReadError) {
        Map<String, String> bundled = loadBundled(language, failOnReadError);
        Map<String, String> onDisk = loadOnDisk(language, failOnReadError);
        Map<String, String> merged = new java.util.HashMap<>(bundled);
        merged.putAll(onDisk);
        return styled(merged, language);
    }

    private Map<String, String> styled(Map<String, String> merged, String language) {
        Theme look = theme.get();
        boolean smallCaps = Boolean.parseBoolean(merged.getOrDefault(
                SMALL_CAPS_KEY, String.valueOf(Locale.ENGLISH.getLanguage().equals(language))));
        Map<String, String> table = new java.util.HashMap<>(merged.size());
        for (Map.Entry<String, String> entry : merged.entrySet()) {
            if (entry.getKey().startsWith(META_PREFIX)) {
                continue;
            }
            table.put(
                    entry.getKey(), StyleTokens.expand(Typography.apply(entry.getValue(), smallCaps), look, smallCaps));
        }
        return Map.copyOf(table);
    }

    private Map<String, String> loadBundled(String language, boolean failOnReadError) {
        String resource = RESOURCE_DIR + "messages_" + language + ".conf";
        if (getClass().getClassLoader().getResource(resource) == null) {
            return Map.of();
        }
        return parse(
                HoconConfigurationLoader.builder()
                        .source(() -> openReader(resource))
                        .build(),
                resource,
                failOnReadError);
    }

    private Map<String, String> loadOnDisk(String language, boolean failOnReadError) {
        Path onDisk = messagesDir.resolve("messages_" + language + ".conf");
        if (!Files.isRegularFile(onDisk)) {
            return Map.of();
        }
        return parse(HoconConfigurationLoader.builder().path(onDisk).build(), onDisk.toString(), failOnReadError);
    }

    private Map<String, String> parse(HoconConfigurationLoader loader, String origin, boolean failOnReadError) {
        ConfigurationNode root;
        try {
            root = loader.load();
        } catch (ConfigurateException failure) {
            log.error("failed to load message catalog " + origin, failure);
            if (failOnReadError) {
                throw new IllegalStateException("failed to parse message catalog " + origin, failure);
            }
            return Map.of();
        }
        Map<String, String> table = new java.util.HashMap<>();
        for (Map.Entry<Object, ? extends ConfigurationNode> entry :
                root.childrenMap().entrySet()) {
            String value = entry.getValue().getString();
            if (value != null) {
                table.put(String.valueOf(entry.getKey()), value);
            }
        }
        return Map.copyOf(table);
    }

    private BufferedReader openReader(String resource) throws java.io.IOException {
        InputStream in = getClass().getClassLoader().getResourceAsStream(resource);
        if (in == null) {
            throw new java.io.FileNotFoundException(resource);
        }
        return new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
    }
}
