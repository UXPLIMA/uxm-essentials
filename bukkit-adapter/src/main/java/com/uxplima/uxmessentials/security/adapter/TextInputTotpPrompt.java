package com.uxplima.uxmessentials.security.adapter;

import java.util.Objects;
import java.util.function.Consumer;

import org.bukkit.entity.Player;

import com.uxplima.uxmessentials.security.domain.SecurityMessageKey;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class TextInputTotpPrompt implements TotpPrompt {

    private static final String INPUT_KEY = "security.verify-totp";

    private final SecureEntryInput input;

    public TextInputTotpPrompt(SecureEntryInput input) {
        this.input = Objects.requireNonNull(input, "input");
    }

    @Override
    public void prompt(Player player, PlayerRef viewer, Consumer<String> onSubmit, Runnable onCancel) {
        Objects.requireNonNull(onSubmit, "onSubmit");
        input.prompt(
                player,
                viewer,
                INPUT_KEY,
                SecurityMessageKey.SECURITY_VERIFY_TOTP_PROMPT.key(),
                typed -> onSubmit.accept(SecureEntryInput.normalise(typed)),
                onCancel,
                () -> true);
    }
}
