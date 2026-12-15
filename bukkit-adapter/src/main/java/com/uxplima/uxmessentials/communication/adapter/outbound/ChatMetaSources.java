package com.uxplima.uxmessentials.communication.adapter.outbound;

import java.util.Objects;
import java.util.UUID;
import java.util.function.Function;

import org.bukkit.Server;

import com.uxplima.uxmessentials.shared.adapter.outbound.hud.ReaderText;
import com.uxplima.uxmessentials.shared.adapter.outbound.permission.LuckPermsAccess;
import net.luckperms.api.LuckPermsProvider;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class ChatMetaSources {

    private ChatMetaSources() {}

    public static Function<UUID, ReaderText.Affix> affixes(Server server) {
        ChatMetaSource meta = create(server);
        return who -> {
            ChatMeta held = meta.metaFor(who);
            return new ReaderText.Affix(held.prefix(), held.suffix());
        };
    }

    public static ChatMetaSource create(Server server) {
        Objects.requireNonNull(server, "server");
        if (!LuckPermsAccess.isPresent(server)) {
            return ChatMetaSource.empty();
        }
        return new LuckPermsChatMetaSource(LuckPermsProvider.get());
    }
}
