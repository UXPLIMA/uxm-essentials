package com.uxplima.uxmessentials.kits.adapter.inbound.gui;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;

import net.kyori.adventure.text.Component;

import com.uxplima.uxmessentials.kits.application.KitEditor;
import com.uxplima.uxmessentials.kits.domain.KitDefinition;
import com.uxplima.uxmessentials.kits.domain.KitItem;
import com.uxplima.uxmessentials.kits.domain.KitsMessageKey;
import com.uxplima.uxmessentials.shared.adapter.inbound.window.WindowShown;
import com.uxplima.uxmessentials.shared.adapter.outbound.style.StyledText;
import com.uxplima.uxmessentials.shared.application.port.Messages;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class KitEditorView {

    static final int ROWS = 6;

    private final Messages messages;
    private final KitEditor kitEditor;
    private final Scheduler scheduler;
    private final Set<KitEditorHolder> open = ConcurrentHashMap.newKeySet();

    public KitEditorView(Messages messages, KitEditor kitEditor, Scheduler scheduler) {
        this.messages = Objects.requireNonNull(messages, "messages");
        this.kitEditor = Objects.requireNonNull(kitEditor, "kitEditor");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
    }

    public void open(Player player, PlayerRef editor, KitDefinition kit) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(editor, "editor");
        Objects.requireNonNull(kit, "kit");
        scheduler.onEntity(editor, () -> {
            Player live = Bukkit.getPlayer(editor.uuid());
            if (live != null && live.isOnline()) {
                openResolved(live, editor, kit);
            }
        });
    }

    public void flushAll() {
        for (KitEditorHolder holder : Set.copyOf(open)) {
            if (open.remove(holder)) {
                persist(holder);
            }
        }
    }

    public int openCount() {
        return open.size();
    }

    void onClose(KitEditorHolder holder) {
        Objects.requireNonNull(holder, "holder");
        if (open.remove(holder)) {
            persist(holder);
        }
    }

    private void openResolved(Player player, PlayerRef editor, KitDefinition kit) {
        KitEditorHolder holder = new KitEditorHolder(editor, kit);
        Inventory menu = Bukkit.createInventory(holder, ROWS * KitGuiLayout.SLOTS_PER_ROW, title(editor, kit));
        holder.attach(menu);
        KitGuiLayout.seedEditable(menu, kit.items());
        open.add(holder);
        player.openInventory(menu);
        if (WindowShown.showing(player, menu)) {
            kitEditor.opened(editor, kit.id());
        } else {
            open.remove(holder);
        }
    }

    private void persist(KitEditorHolder holder) {
        List<KitItem> items = KitGuiLayout.encode(holder.getInventory());
        KitDefinition replacement = holder.kit().withItems(items);
        scheduler.async(() -> kitEditor.save(holder.editor(), replacement));
    }

    private Component title(PlayerRef editor, KitDefinition kit) {
        String rendered = messages.resolve(
                editor,
                KitsMessageKey.KIT_EDITOR_GUI_TITLE,
                Map.of("kit", kit.id().value()));
        return StyledText.title(rendered);
    }
}
