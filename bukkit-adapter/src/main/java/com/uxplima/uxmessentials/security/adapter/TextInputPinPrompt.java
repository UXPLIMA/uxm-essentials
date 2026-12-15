package com.uxplima.uxmessentials.security.adapter;

import java.util.Objects;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

import org.bukkit.entity.Player;

import com.uxplima.uxmessentials.security.domain.SecurityMessageKey;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class TextInputPinPrompt implements PinEntryPrompt {

    static final String VERIFY_KEY = "security.verify-pin";

    static final String CREATE_KEY = "security.create-pin";

    private final SecureEntryInput input;

    public TextInputPinPrompt(SecureEntryInput input) {
        this.input = Objects.requireNonNull(input, "input");
    }

    @Override
    public boolean typesEntry(Player player) {
        return input.isBedrock(player);
    }

    @Override
    public void prompt(
            Player player,
            PlayerRef viewer,
            Step step,
            Consumer<String> onSubmit,
            Runnable onCancel,
            BooleanSupplier current) {
        Objects.requireNonNull(step, "step");
        switch (step) {
            case VERIFY ->
                input.prompt(
                        player,
                        viewer,
                        VERIFY_KEY,
                        SecurityMessageKey.SECURITY_VERIFY_ENTRY_PROMPT.key(),
                        onSubmit,
                        onCancel,
                        current);
            case CREATE ->
                input.prompt(
                        player,
                        viewer,
                        CREATE_KEY,
                        SecurityMessageKey.SECURITY_PIN_CREATE_ENTRY.key(),
                        onSubmit,
                        onCancel,
                        current);
            case CONFIRM ->
                input.prompt(
                        player,
                        viewer,
                        CREATE_KEY,
                        SecurityMessageKey.SECURITY_PIN_CONFIRM_ENTRY.key(),
                        onSubmit,
                        onCancel,
                        current);
        }
    }
}
