package com.uxplima.uxmessentials.playerstate.domain;

public record FoodLevel(int value) {

    public static final int MAX_FOOD = 20;

    public static FoodLevel of(int requested) {
        return new FoodLevel(Math.max(0, Math.min(requested, MAX_FOOD)));
    }
}
