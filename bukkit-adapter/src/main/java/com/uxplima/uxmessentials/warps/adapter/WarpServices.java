package com.uxplima.uxmessentials.warps.adapter;

import java.util.Objects;

import com.uxplima.uxmessentials.shared.application.port.PlayerLookup;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.warps.adapter.inbound.gui.WarpBrowseMenu;
import com.uxplima.uxmessentials.warps.adapter.inbound.gui.WarpEditorView;
import com.uxplima.uxmessentials.warps.adapter.inbound.gui.WarpManagerMenu;
import com.uxplima.uxmessentials.warps.application.DelWarp;
import com.uxplima.uxmessentials.warps.application.ListWarps;
import com.uxplima.uxmessentials.warps.application.MoveWarp;
import com.uxplima.uxmessentials.warps.application.SetWarp;
import com.uxplima.uxmessentials.warps.application.SetWarpServer;
import com.uxplima.uxmessentials.warps.application.UseWarp;
import com.uxplima.uxmessentials.warps.application.WarpInfo;
import com.uxplima.uxmessentials.warps.application.port.WarpRepository;
import org.jspecify.annotations.NullMarked;

@NullMarked
public record WarpServices(
        UseWarp useWarp,
        SetWarp setWarp,
        DelWarp delWarp,
        ListWarps listWarps,
        WarpInfo warpInfo,
        MoveWarp moveWarp,
        WarpBrowseMenu warpMenu,
        PlayerLookup players,
        WarpRepository repository,
        @org.jspecify.annotations.Nullable WarpEditorView editorView,
        @org.jspecify.annotations.Nullable WarpManagerMenu managerView,
        Scheduler scheduler,
        SetWarpServer setWarpServer) {

    public WarpServices {
        Objects.requireNonNull(useWarp, "useWarp");
        Objects.requireNonNull(setWarp, "setWarp");
        Objects.requireNonNull(delWarp, "delWarp");
        Objects.requireNonNull(listWarps, "listWarps");
        Objects.requireNonNull(warpInfo, "warpInfo");
        Objects.requireNonNull(moveWarp, "moveWarp");
        Objects.requireNonNull(warpMenu, "warpMenu");
        Objects.requireNonNull(players, "players");
        Objects.requireNonNull(repository, "repository");
        Objects.requireNonNull(scheduler, "scheduler");
        Objects.requireNonNull(setWarpServer, "setWarpServer");
    }
}
