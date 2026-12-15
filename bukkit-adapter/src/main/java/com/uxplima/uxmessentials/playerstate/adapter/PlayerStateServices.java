package com.uxplima.uxmessentials.playerstate.adapter;

import java.util.Objects;

import com.uxplima.uxmessentials.playerstate.application.Burn;
import com.uxplima.uxmessentials.playerstate.application.ClearInventory;
import com.uxplima.uxmessentials.playerstate.application.Extinguish;
import com.uxplima.uxmessentials.playerstate.application.Feed;
import com.uxplima.uxmessentials.playerstate.application.Freeze;
import com.uxplima.uxmessentials.playerstate.application.Heal;
import com.uxplima.uxmessentials.playerstate.application.ListNearby;
import com.uxplima.uxmessentials.playerstate.application.OpenContainer;
import com.uxplima.uxmessentials.playerstate.application.ResetPlaytime;
import com.uxplima.uxmessentials.playerstate.application.ResetRest;
import com.uxplima.uxmessentials.playerstate.application.SetAir;
import com.uxplima.uxmessentials.playerstate.application.SetExperience;
import com.uxplima.uxmessentials.playerstate.application.SetFoodLevel;
import com.uxplima.uxmessentials.playerstate.application.SetGamemode;
import com.uxplima.uxmessentials.playerstate.application.SetHealth;
import com.uxplima.uxmessentials.playerstate.application.SetPersonalTime;
import com.uxplima.uxmessentials.playerstate.application.SetPersonalWeather;
import com.uxplima.uxmessentials.playerstate.application.SetSpeed;
import com.uxplima.uxmessentials.playerstate.application.ShowPing;
import com.uxplima.uxmessentials.playerstate.application.ShowPlaytime;
import com.uxplima.uxmessentials.playerstate.application.ShowPosition;
import com.uxplima.uxmessentials.playerstate.application.Suicide;
import com.uxplima.uxmessentials.playerstate.application.ToggleClearInventoryConfirm;
import com.uxplima.uxmessentials.playerstate.application.ToggleFly;
import com.uxplima.uxmessentials.playerstate.application.ToggleGlow;
import com.uxplima.uxmessentials.playerstate.application.ToggleGod;
import com.uxplima.uxmessentials.playerstate.application.ToggleNightVision;
import com.uxplima.uxmessentials.shared.adapter.inbound.command.NetworkTargets;
import com.uxplima.uxmessentials.shared.application.port.PlayerLookup;
import org.jspecify.annotations.NullMarked;

@NullMarked
public record PlayerStateServices(
        ToggleGod toggleGod,
        ToggleFly toggleFly,
        Heal heal,
        Feed feed,
        SetFoodLevel foodLevel,
        SetHealth health,
        SetGamemode setGamemode,
        SetSpeed setSpeed,
        Extinguish extinguish,
        ClearInventory clearInventory,
        ToggleClearInventoryConfirm clearInventoryConfirmToggle,
        OpenContainer openContainer,
        Suicide suicide,
        ListNearby listNearby,
        ToggleNightVision toggleNightVision,
        ToggleGlow toggleGlow,
        SetPersonalTime personalTime,
        SetPersonalWeather personalWeather,
        SetExperience experience,
        SetAir air,
        Burn burn,
        Freeze freeze,
        ShowPosition showPosition,
        ShowPing showPing,
        ShowPlaytime showPlaytime,
        ResetPlaytime resetPlaytime,
        ResetRest resetRest,
        PlayerLookup players,
        NetworkTargets targets) {

    public PlayerStateServices {
        Objects.requireNonNull(toggleGod, "toggleGod");
        Objects.requireNonNull(toggleFly, "toggleFly");
        Objects.requireNonNull(heal, "heal");
        Objects.requireNonNull(feed, "feed");
        Objects.requireNonNull(foodLevel, "foodLevel");
        Objects.requireNonNull(health, "health");
        Objects.requireNonNull(setGamemode, "setGamemode");
        Objects.requireNonNull(setSpeed, "setSpeed");
        Objects.requireNonNull(extinguish, "extinguish");
        Objects.requireNonNull(clearInventory, "clearInventory");
        Objects.requireNonNull(clearInventoryConfirmToggle, "clearInventoryConfirmToggle");
        Objects.requireNonNull(openContainer, "openContainer");
        Objects.requireNonNull(suicide, "suicide");
        Objects.requireNonNull(listNearby, "listNearby");
        Objects.requireNonNull(toggleNightVision, "toggleNightVision");
        Objects.requireNonNull(toggleGlow, "toggleGlow");
        Objects.requireNonNull(personalTime, "personalTime");
        Objects.requireNonNull(personalWeather, "personalWeather");
        Objects.requireNonNull(experience, "experience");
        Objects.requireNonNull(air, "air");
        Objects.requireNonNull(burn, "burn");
        Objects.requireNonNull(freeze, "freeze");
        Objects.requireNonNull(showPosition, "showPosition");
        Objects.requireNonNull(showPing, "showPing");
        Objects.requireNonNull(showPlaytime, "showPlaytime");
        Objects.requireNonNull(resetPlaytime, "resetPlaytime");
        Objects.requireNonNull(resetRest, "resetRest");
        Objects.requireNonNull(players, "players");
        Objects.requireNonNull(targets, "targets");
    }
}
