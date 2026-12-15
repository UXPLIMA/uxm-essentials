package com.uxplima.uxmessentials.villagers.domain;

public record TradeRecipeDraft(int ingredientCount, boolean hasResult) {

    public static final int MAX_INGREDIENTS = 2;

    public TradeRecipeDraft {
        if (ingredientCount < 0) {
            throw new IllegalArgumentException("ingredientCount must not be negative: " + ingredientCount);
        }
    }

    public boolean isValid() {
        return hasResult && ingredientCount >= 1 && ingredientCount <= MAX_INGREDIENTS;
    }
}
