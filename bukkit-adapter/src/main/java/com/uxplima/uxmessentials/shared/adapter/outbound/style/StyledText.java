package com.uxplima.uxmessentials.shared.adapter.outbound.style;

import java.util.List;
import java.util.Objects;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TranslatableComponent;
import net.kyori.adventure.text.TranslationArgument;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.format.Style;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;

import com.uxplima.uxmessentials.shared.adapter.outbound.papi.PlaceholderShield;
import com.uxplima.uxmessentials.shared.application.message.TrustedMarkup;
import com.uxplima.uxmessentials.shared.domain.message.TypedText;
import com.uxplima.uxmlib.gui.style.MenuTitles;
import com.uxplima.uxmlib.text.Text;
import com.uxplima.uxmlib.text.style.StyleTokens;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class StyledText {

    private StyledText() {}

    public static Component render(String source) {
        return render(source, new TagResolver[0]);
    }

    public static Component render(String source, TagResolver... extra) {
        Objects.requireNonNull(source, "source");
        Objects.requireNonNull(extra, "extra");
        TagResolver[] all = new TagResolver[extra.length + 1];
        all[0] = StyleTags.resolver();
        System.arraycopy(extra, 0, all, 1, extra.length);
        String clean = TrustedMarkup.strip(source);
        Component drawn = Text.mini(StyleTokens.expand(clean, StyleTags.theme(), false), all);
        return PlaceholderShield.marked(clean) ? exactActions(drawn) : drawn;
    }

    private static Component exactActions(Component drawn) {
        Style style = drawn.style();
        ClickEvent<?> click = style.clickEvent();
        if (click != null && click.payload() instanceof ClickEvent.Payload.Text text) {
            style = style.clickEvent(exact(click, PlaceholderShield.unshield(text.value())));
        }
        String insertion = style.insertion();
        if (insertion != null) {
            style = style.insertion(PlaceholderShield.unshield(insertion));
        }
        List<Component> children =
                drawn.children().stream().map(StyledText::exactActions).toList();
        Component walked = drawn.style(style).children(children);
        if (walked instanceof TranslatableComponent translatable
                && !translatable.arguments().isEmpty()) {
            return translatable.arguments(translatable.arguments().stream()
                    .map(StyledText::exactArgument)
                    .toList());
        }
        return walked;
    }

    private static TranslationArgument exactArgument(TranslationArgument argument) {
        return argument.value() instanceof Component component
                ? TranslationArgument.component(exactActions(component))
                : argument;
    }

    private static ClickEvent<?> exact(ClickEvent<?> click, String value) {
        ClickEvent.Action<?> action = click.action();
        if (action.equals(ClickEvent.Action.OPEN_URL)) {
            return ClickEvent.openUrl(value);
        }
        if (action.equals(ClickEvent.Action.OPEN_FILE)) {
            return ClickEvent.openFile(value);
        }
        if (action.equals(ClickEvent.Action.RUN_COMMAND)) {
            return ClickEvent.runCommand(value);
        }
        if (action.equals(ClickEvent.Action.SUGGEST_COMMAND)) {
            return ClickEvent.suggestCommand(value);
        }
        if (action.equals(ClickEvent.Action.COPY_TO_CLIPBOARD)) {
            return ClickEvent.copyToClipboard(value);
        }
        return click;
    }

    public static Component title(String source) {
        return title(render(source));
    }

    public static Component title(Component drawn) {
        Objects.requireNonNull(drawn, "drawn");
        return MenuTitles.lay(drawn, StyleTags.theme().titleAlignment());
    }

    public static String escape(String text) {
        return TypedText.asWords(text);
    }
}
