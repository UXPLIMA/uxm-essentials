package com.uxplima.uxmessentials.migration.convert.essentialsx.map;

import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.uxplima.uxmessentials.migration.convert.essentialsx.parse.EssXMail;
import com.uxplima.uxmessentials.migration.convert.map.ImportedMail;
import org.jspecify.annotations.NullMarked;

@NullMarked
final class MailMapper {

    static final String UNKNOWN_SENDER = "EssentialsX";

    private static final char SECTION = '§';

    private static final Pattern LEGACY_SENDER = Pattern.compile("^\\[([A-Za-z0-9_.]{1,16})]\\s*(.+)$", Pattern.DOTALL);

    Optional<ImportedMail> map(EssXMail src) {
        String text = stripColours(src.message()).strip();
        Optional<String> senderName = src.senderName()
                .map(MailMapper::stripColours)
                .map(String::strip)
                .filter(name -> !name.isEmpty());
        if (senderName.isEmpty()) {
            Matcher legacy = LEGACY_SENDER.matcher(text);
            if (legacy.matches()) {
                senderName = Optional.of(legacy.group(1));
                text = legacy.group(2).strip();
            }
        }
        if (text.isEmpty()) {
            return Optional.empty();
        }
        return Optional.of(new ImportedMail(
                src.senderId(), senderName.orElse(UNKNOWN_SENDER), text, src.sentAt(), src.expiresAt(), src.read()));
    }

    static String stripColours(String raw) {
        StringBuilder plain = new StringBuilder(raw.length());
        for (int i = 0; i < raw.length(); i++) {
            char character = raw.charAt(i);
            if (character == SECTION) {
                i++;
                continue;
            }
            plain.append(character);
        }
        return plain.toString();
    }
}
