package com.uxplima.uxmessentials.warps.adapter.inbound.gui;

import java.util.Objects;

import com.uxplima.uxmessentials.playerwarps.application.port.PlayerWarpRepository;
import com.uxplima.uxmessentials.playerwarps.domain.PlayerWarpName;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.warps.application.port.WarpRepository;
import com.uxplima.uxmessentials.warps.domain.WarpName;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
final class EditableWarpLoader {

    private final WarpRepository warpRepository;
    private final WarpEditorView editorView;

    EditableWarpLoader(WarpRepository warpRepository, WarpEditorView editorView) {
        this.warpRepository = Objects.requireNonNull(warpRepository, "warpRepository");
        this.editorView = Objects.requireNonNull(editorView, "editorView");
    }

    @Nullable EditableWarp load(String name, @Nullable PlayerRef owner) {
        if (owner != null) {
            PlayerWarpRepository repo = editorView.playerWarpRepository();
            if (repo == null) {
                return null;
            }
            return repo.findByName(PlayerWarpName.of(name))
                    .filter(warp -> warp.owner().uuid().equals(owner.uuid()))
                    .map(warp -> EditableWarp.ofPlayer(warp, repo))
                    .orElse(null);
        }
        return warpRepository
                .find(WarpName.of(name))
                .map(warp -> EditableWarp.ofServer(warp, warpRepository))
                .orElse(null);
    }
}
