package com.uxplima.uxmessentials.kits.adapter;

import java.util.Objects;

import com.uxplima.uxmessentials.kits.adapter.inbound.gui.KitBrowseMenu;
import com.uxplima.uxmessentials.kits.adapter.inbound.gui.KitCategoryManagerMenu;
import com.uxplima.uxmessentials.kits.adapter.inbound.gui.KitCategoryParentSelectorMenu;
import com.uxplima.uxmessentials.kits.adapter.inbound.gui.KitCategorySelectorMenu;
import com.uxplima.uxmessentials.kits.adapter.inbound.gui.KitCategorySettingsView;
import com.uxplima.uxmessentials.kits.adapter.inbound.gui.KitEditorView;
import com.uxplima.uxmessentials.kits.adapter.inbound.gui.KitManagerMenu;
import com.uxplima.uxmessentials.kits.adapter.inbound.gui.KitPreviewView;
import com.uxplima.uxmessentials.kits.application.ClaimKit;
import com.uxplima.uxmessentials.kits.application.CreateKit;
import com.uxplima.uxmessentials.kits.application.DelKit;
import com.uxplima.uxmessentials.kits.application.KitEditor;
import com.uxplima.uxmessentials.kits.application.KitReset;
import com.uxplima.uxmessentials.kits.application.ListKits;
import com.uxplima.uxmessentials.kits.application.ShowKit;
import com.uxplima.uxmessentials.shared.application.port.PlayerLookup;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
public record KitServices(
        ClaimKit claimKit,
        ListKits listKits,
        ShowKit showKit,
        CreateKit createKit,
        DelKit delKit,
        KitEditor kitEditor,
        KitReset kitReset,
        KitBrowseMenu kitMenu,
        KitPreviewView kitPreview,
        KitEditorView kitEditorView,
        @Nullable KitManagerMenu kitManager,
        PlayerLookup players,
        @Nullable KitCategoryManagerMenu kitCategoryManagerView,
        @Nullable KitCategorySettingsView kitCategorySettingsView,
        @Nullable KitCategorySelectorMenu kitCategorySelectorView,
        @Nullable KitCategoryParentSelectorMenu kitCategoryParentSelectorView) {

    public KitServices {
        Objects.requireNonNull(claimKit, "claimKit");
        Objects.requireNonNull(listKits, "listKits");
        Objects.requireNonNull(showKit, "showKit");
        Objects.requireNonNull(createKit, "createKit");
        Objects.requireNonNull(delKit, "delKit");
        Objects.requireNonNull(kitEditor, "kitEditor");
        Objects.requireNonNull(kitReset, "kitReset");
        Objects.requireNonNull(kitMenu, "kitMenu");
        Objects.requireNonNull(kitPreview, "kitPreview");
        Objects.requireNonNull(kitEditorView, "kitEditorView");
        Objects.requireNonNull(players, "players");
    }
}
