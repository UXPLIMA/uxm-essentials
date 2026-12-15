package com.uxplima.uxmessentials.shared.adapter.outbound.style;

import java.util.Objects;

import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.minimessage.tag.Tag;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;

import com.uxplima.uxmlib.text.Text;
import com.uxplima.uxmlib.text.style.StyleTokens;
import com.uxplima.uxmlib.text.style.Theme;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class StyleTags {

    private static volatile Theme theme = ThemeFile.shippedTheme();
    private static volatile TagResolver resolver = build(theme);

    private StyleTags() {}

    public static Theme theme() {
        return theme;
    }

    public static void use(Theme loaded) {
        Objects.requireNonNull(loaded, "loaded");
        theme = loaded;
        resolver = build(loaded);
    }

    public static String titleGlyph() {
        return theme.glyph("title");
    }

    public static TagResolver resolver() {
        return resolver;
    }

    public static TextColor accent() {
        return theme.colour("accent");
    }

    public static TextColor value() {
        return theme.colour("value");
    }

    public static TextColor body() {
        return theme.colour("body");
    }

    public static TextColor subtext() {
        return theme.colour("subtext");
    }

    public static TextColor muted() {
        return theme.colour("muted");
    }

    public static TextColor dim() {
        return theme.colour("dim");
    }

    public static TextColor icon() {
        return theme.colour("icon");
    }

    public static TextColor crumb() {
        return theme.colour("crumb");
    }

    public static TextColor good() {
        return theme.colour("good");
    }

    public static TextColor bad() {
        return theme.colour("bad");
    }

    public static TextColor gold() {
        return theme.colour("warn");
    }

    public static TextColor money() {
        return theme.colour("money");
    }

    public static TextColor level() {
        return theme.colour("level");
    }

    public static TextColor cta() {
        return theme.colour("cta");
    }

    public static TextColor info() {
        return theme.colour("info");
    }

    public static TextColor rank() {
        return theme.colour("rank");
    }

    public static TextColor event() {
        return theme.colour("event");
    }

    private static TagResolver build(Theme look) {
        return TagResolver.resolver(Placeholder.styling("plain"), channel("helpop", look), channel("staffchat", look));
    }

    private static TagResolver channel(String name, Theme look) {
        return TagResolver.resolver(
                name, Tag.selfClosingInserting(Text.mini(StyleTokens.expand("<tag:'" + name + "'>", look, false))));
    }
}
