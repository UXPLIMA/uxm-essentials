package com.uxplima.uxmessentials.vaults.application;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import com.uxplima.uxmessentials.shared.application.message.Notifier;
import com.uxplima.uxmessentials.shared.application.port.MessageSink;
import com.uxplima.uxmessentials.shared.application.port.Messages;
import com.uxplima.uxmessentials.shared.domain.NameMatch;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.message.MessageKey;
import com.uxplima.uxmessentials.shared.domain.message.MessageLine;
import com.uxplima.uxmessentials.vaults.domain.VaultAmount;
import com.uxplima.uxmessentials.vaults.domain.VaultSize;
import com.uxplima.uxmessentials.vaults.domain.VaultsMessageKey;

public final class VaultNotifier {

    private final Notifier notifier;

    public VaultNotifier(Messages messages, MessageSink sink) {
        this.notifier = new Notifier(messages, sink);
    }

    public void opened(PlayerRef viewer, int index) {
        send(viewer, VaultsMessageKey.VAULT_OPENED, Map.of("index", Integer.toString(index)));
    }

    public void adminOpened(PlayerRef actor, PlayerRef owner, int index) {
        send(
                actor,
                VaultsMessageKey.VAULT_ADMIN_OPENED,
                Map.of("player", owner.name(), "index", Integer.toString(index)));
    }

    public void list(PlayerRef viewer, List<Integer> indices) {
        send(viewer, VaultsMessageKey.VAULT_LIST_HEADER, Map.of("count", Integer.toString(indices.size())));
        String joined = indices.stream().map(Object::toString).collect(Collectors.joining(", "));
        send(viewer, VaultsMessageKey.VAULT_LIST_ENTRY, Map.of("vaults", joined));
    }

    public void noneOwned(PlayerRef viewer) {
        send(viewer, VaultsMessageKey.VAULT_NONE_OWNED, Map.of());
    }

    public void showInfo(PlayerRef viewer, int ownedCount, VaultAmount cap, VaultSize size) {
        send(viewer, VaultsMessageKey.VAULT_INFO_HEADER, Map.of("owned", Integer.toString(ownedCount)));
        send(
                viewer,
                VaultsMessageKey.VAULT_INFO_LINE,
                Map.of(
                        "owned", Integer.toString(ownedCount),
                        "cap", cap.unlimited() ? "∞" : Integer.toString(cap.cap()),
                        "size", Integer.toString(size.slots())));
    }

    public void amountExceeded(PlayerRef viewer, int index) {
        send(viewer, VaultsMessageKey.VAULT_AMOUNT_EXCEEDED, Map.of("index", Integer.toString(index)));
    }

    public void deleted(PlayerRef viewer, int index) {
        send(viewer, VaultsMessageKey.VAULT_DELETED, Map.of("index", Integer.toString(index)));
    }

    public void deleteUnknown(PlayerRef viewer, int index) {
        send(viewer, VaultsMessageKey.VAULT_DELETE_UNKNOWN, Map.of("index", Integer.toString(index)));
    }

    public void renamed(PlayerRef viewer, int index, String name) {
        send(viewer, VaultsMessageKey.VAULT_RENAMED, Map.of("index", Integer.toString(index), "name", name));
    }

    public void nameCleared(PlayerRef viewer, int index) {
        send(viewer, VaultsMessageKey.VAULT_NAME_CLEARED, Map.of("index", Integer.toString(index)));
    }

    public void iconSet(PlayerRef viewer, int index, String material) {
        send(viewer, VaultsMessageKey.VAULT_ICON_SET, Map.of("index", Integer.toString(index), "material", material));
    }

    public void renameUnknown(PlayerRef viewer, int index) {
        send(viewer, VaultsMessageKey.VAULT_RENAME_UNKNOWN, Map.of("index", Integer.toString(index)));
    }

    public void nameTooLong(PlayerRef viewer, int max) {
        send(viewer, VaultsMessageKey.VAULT_NAME_TOO_LONG, Map.of("max", Integer.toString(max)));
    }

    public void unknownMaterial(PlayerRef viewer, String material) {
        send(viewer, VaultsMessageKey.VAULT_UNKNOWN_MATERIAL, Map.of("material", material));
    }

    public void iconNotAllowed(PlayerRef viewer) {
        send(viewer, VaultsMessageKey.VAULT_ICON_NOT_ALLOWED, Map.of());
    }

    public void iconNoHeldItem(PlayerRef viewer) {
        send(viewer, VaultsMessageKey.VAULT_ICON_NO_HELD_ITEM, Map.of());
    }

    public void cannotAfford(PlayerRef viewer, String cost) {
        send(viewer, VaultsMessageKey.VAULT_CANNOT_AFFORD, Map.of("cost", cost));
    }

    public void unknownTarget(PlayerRef actor, String name) {
        unknownTarget(actor, name, NameMatch.unknown());
    }

    public void unknownTarget(PlayerRef actor, String name, NameMatch match) {
        MessageLine miss = match.miss(VaultsMessageKey.VAULT_ADMIN_UNKNOWN_TARGET, Map.of("player", name));
        send(actor, miss.key(), miss.args());
    }

    public void tell(PlayerRef actor, MessageLine line) {
        send(actor, line.key(), line.args());
    }

    public void playersOnly(PlayerRef sender) {
        send(sender, VaultsMessageKey.VAULT_PLAYERS_ONLY, Map.of());
    }

    public void itemsReturned(PlayerRef owner, int count) {
        send(owner, VaultsMessageKey.VAULT_DELETED_RETURNED, Map.of("count", Integer.toString(count)));
    }

    public void returnsKept(PlayerRef owner, int count) {
        send(owner, VaultsMessageKey.VAULT_RETURNS_KEPT, Map.of("count", Integer.toString(count)));
    }

    private void send(PlayerRef viewer, MessageKey key, Map<String, String> placeholders) {
        notifier.send(viewer, key, placeholders);
    }
}
