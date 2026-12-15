package com.uxplima.uxmessentials.playerstate.application.port;

import com.uxplima.uxmessentials.playerstate.domain.AirAmount;
import com.uxplima.uxmessentials.playerstate.domain.BurnDuration;
import com.uxplima.uxmessentials.playerstate.domain.ExperienceChange;
import com.uxplima.uxmessentials.playerstate.domain.FoodLevel;
import com.uxplima.uxmessentials.playerstate.domain.FreezeDuration;
import com.uxplima.uxmessentials.playerstate.domain.GlowColor;
import com.uxplima.uxmessentials.playerstate.domain.HealthLevel;
import com.uxplima.uxmessentials.playerstate.domain.PersonalTime;
import com.uxplima.uxmessentials.playerstate.domain.PersonalWeather;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public interface PlayerEffects {

    void heal(PlayerRef who, boolean clearEffects);

    void feed(PlayerRef who);

    void extinguish(PlayerRef who);

    void clearInventory(PlayerRef who);

    void kill(PlayerRef who);

    boolean toggleNightVision(PlayerRef who);

    boolean toggleGlow(PlayerRef who);

    void setGlow(PlayerRef who, GlowColor colour);

    void applyTime(PlayerRef who, PersonalTime time);

    void applyWeather(PlayerRef who, PersonalWeather weather);

    void applyExperience(
            PlayerRef who, ExperienceChange change, java.util.function.Consumer<ExperienceReport> onResult);

    void setRemainingAir(PlayerRef who, AirAmount air);

    void setFire(PlayerRef who, BurnDuration duration);

    void setFreeze(PlayerRef who, FreezeDuration duration);

    void setFoodLevel(PlayerRef who, FoodLevel food);

    void setHealth(PlayerRef who, HealthLevel value);

    void resetRest(PlayerRef who);

    record ExperienceReport(int level, int totalPoints) {}
}
