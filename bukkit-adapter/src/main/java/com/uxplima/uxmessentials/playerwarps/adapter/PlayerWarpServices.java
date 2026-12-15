package com.uxplima.uxmessentials.playerwarps.adapter;

import java.util.List;
import java.util.Objects;

import com.uxplima.uxmessentials.playerwarps.adapter.inbound.gui.PlayerWarpBrowseMenu;
import com.uxplima.uxmessentials.playerwarps.adapter.inbound.gui.PlayerWarpCategoriesMenu;
import com.uxplima.uxmessentials.playerwarps.adapter.inbound.gui.PlayerWarpListMenu;
import com.uxplima.uxmessentials.playerwarps.application.ArchivePlayerWarp;
import com.uxplima.uxmessentials.playerwarps.application.BuySponsorship;
import com.uxplima.uxmessentials.playerwarps.application.EditPlayerWarp;
import com.uxplima.uxmessentials.playerwarps.application.FavouritePlayerWarp;
import com.uxplima.uxmessentials.playerwarps.application.ListPlayerWarps;
import com.uxplima.uxmessentials.playerwarps.application.ManageBans;
import com.uxplima.uxmessentials.playerwarps.application.ManageMembers;
import com.uxplima.uxmessentials.playerwarps.application.ManageWhitelist;
import com.uxplima.uxmessentials.playerwarps.application.RatePlayerWarp;
import com.uxplima.uxmessentials.playerwarps.application.SetPlayerWarp;
import com.uxplima.uxmessentials.playerwarps.application.SetPlayerWarpVisibility;
import com.uxplima.uxmessentials.playerwarps.application.SponsorConfig;
import com.uxplima.uxmessentials.playerwarps.application.TransferPlayerWarp;
import com.uxplima.uxmessentials.playerwarps.application.UsePlayerWarp;
import com.uxplima.uxmessentials.playerwarps.application.WithdrawEarnings;
import com.uxplima.uxmessentials.playerwarps.application.port.PlayerWarpRepository;
import com.uxplima.uxmessentials.playerwarps.domain.PlayerWarp;
import com.uxplima.uxmessentials.shared.application.port.PlayerLookup;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.warps.adapter.inbound.gui.WarpEditorView;
import org.jspecify.annotations.NullMarked;

@NullMarked
public record PlayerWarpServices(
        SetPlayerWarp setPlayerWarp,
        ArchivePlayerWarp archivePlayerWarp,
        UsePlayerWarp usePlayerWarp,
        ListPlayerWarps listPlayerWarps,
        SetPlayerWarpVisibility visibility,
        PlayerLookup players,
        PlayerWarpRepository repository,
        @org.jspecify.annotations.Nullable WarpEditorView editorView,
        Scheduler scheduler,
        PlayerWarpListMenu listView,
        PlayerWarpBrowseMenu browseView,
        PlayerWarpCategoriesMenu categoriesView,
        RatePlayerWarp ratePlayerWarp,
        FavouritePlayerWarp favouritePlayerWarp,
        ManageMembers manageMembers,
        ManageWhitelist manageWhitelist,
        ManageBans manageBans,
        WithdrawEarnings withdrawEarnings,
        EditPlayerWarp editPlayerWarp,
        TransferPlayerWarp transferPlayerWarp,
        BuySponsorship buySponsorship,
        SponsorConfig sponsorConfig) {

    public PlayerWarpServices {
        Objects.requireNonNull(setPlayerWarp, "setPlayerWarp");
        Objects.requireNonNull(archivePlayerWarp, "archivePlayerWarp");
        Objects.requireNonNull(usePlayerWarp, "usePlayerWarp");
        Objects.requireNonNull(listPlayerWarps, "listPlayerWarps");
        Objects.requireNonNull(visibility, "visibility");
        Objects.requireNonNull(players, "players");
        Objects.requireNonNull(repository, "repository");
        Objects.requireNonNull(scheduler, "scheduler");
        Objects.requireNonNull(listView, "listView");
        Objects.requireNonNull(browseView, "browseView");
        Objects.requireNonNull(categoriesView, "categoriesView");
        Objects.requireNonNull(ratePlayerWarp, "ratePlayerWarp");
        Objects.requireNonNull(favouritePlayerWarp, "favouritePlayerWarp");
        Objects.requireNonNull(manageMembers, "manageMembers");
        Objects.requireNonNull(manageWhitelist, "manageWhitelist");
        Objects.requireNonNull(manageBans, "manageBans");
        Objects.requireNonNull(withdrawEarnings, "withdrawEarnings");
        Objects.requireNonNull(editPlayerWarp, "editPlayerWarp");
        Objects.requireNonNull(transferPlayerWarp, "transferPlayerWarp");
        Objects.requireNonNull(buySponsorship, "buySponsorship");
        Objects.requireNonNull(sponsorConfig, "sponsorConfig");
    }

    public List<String> ownWarpNames(PlayerRef owner) {
        Objects.requireNonNull(owner, "owner");
        return repository.peekOwned(owner).orElseGet(List::of).stream()
                .map(PlayerWarp::name)
                .map(name -> name.value())
                .toList();
    }
}
