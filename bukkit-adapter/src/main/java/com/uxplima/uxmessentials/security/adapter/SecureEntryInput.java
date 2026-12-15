package com.uxplima.uxmessentials.security.adapter;

import java.text.Normalizer;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.regex.Pattern;

import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import net.kyori.adventure.text.Component;

import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmlib.bedrock.BedrockDetector;
import com.uxplima.uxmlib.bedrock.BedrockMenuChoice;
import com.uxplima.uxmlib.bedrock.BedrockScreen;
import com.uxplima.uxmlib.gui.GuiText;
import com.uxplima.uxmlib.gui.anvil.AnvilInput;
import com.uxplima.uxmlib.gui.anvil.AnvilResult;
import com.uxplima.uxmlib.gui.input.InputMode;
import com.uxplima.uxmlib.gui.input.InputRequest;
import com.uxplima.uxmlib.gui.input.InputSettings;
import com.uxplima.uxmlib.gui.input.TextInput;
import com.uxplima.uxmlib.item.ItemBuilder;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class SecureEntryInput {

    private static final Material PROMPT_ITEM = Material.PAPER;

    private static final Pattern WHITESPACE = Pattern.compile("\\s+");

    private final TextInput textInput;
    private final InputSettings settings;
    private final AnvilInput anvil;
    private final GuiText guiText;
    private final BedrockDetector bedrock;
    private final BedrockScreen bedrockScreen;
    private final BedrockMenuChoice menuChoice = BedrockMenuChoice.onServer();
    private final Scheduler scheduler;
    private final Logger log;
    private final AtomicBoolean chatRefusalLogged = new AtomicBoolean();

    public SecureEntryInput(
            TextInput textInput,
            InputSettings settings,
            AnvilInput anvil,
            GuiText guiText,
            BedrockDetector bedrock,
            BedrockScreen bedrockScreen,
            Scheduler scheduler,
            Logger log) {
        this.textInput = Objects.requireNonNull(textInput, "textInput");
        this.settings = Objects.requireNonNull(settings, "settings");
        this.anvil = Objects.requireNonNull(anvil, "anvil");
        this.guiText = Objects.requireNonNull(guiText, "guiText");
        this.bedrock = Objects.requireNonNull(bedrock, "bedrock");
        this.bedrockScreen = Objects.requireNonNull(bedrockScreen, "bedrockScreen");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.log = Objects.requireNonNull(log, "log");
    }

    public static String normalise(String typed) {
        Objects.requireNonNull(typed, "typed");
        return WHITESPACE
                .matcher(Normalizer.normalize(typed, Normalizer.Form.NFKC))
                .replaceAll("");
    }

    public boolean isBedrock(Player player) {
        return bedrock.isBedrock(Objects.requireNonNull(player, "player").getUniqueId());
    }

    public void prompt(
            Player player,
            PlayerRef viewer,
            String key,
            String label,
            Consumer<String> onSubmit,
            Runnable onCancel,
            BooleanSupplier current) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(viewer, "viewer");
        Objects.requireNonNull(key, "key");
        Objects.requireNonNull(label, "label");
        Objects.requireNonNull(onSubmit, "onSubmit");
        Objects.requireNonNull(onCancel, "onCancel");
        if (showsForm(player) || settings.modeFor(key) != InputMode.CHAT) {
            textInput.prompt(player, InputRequest.of(key, label).asSecret(), onSubmit, onCancel);
            return;
        }
        if (chatRefusalLogged.compareAndSet(false, true)) {
            log.warn(
                    "event=security_input_chat_refused key={} fallback=anvil reason=a pin or code typed into chat can"
                            + " reach chat loggers before it is captured",
                    key);
        }
        Component prompt = guiText.textUnprefixed(player, label, Map.of());
        ItemStack promptItem = ItemBuilder.of(PROMPT_ITEM).name(prompt).build();
        anvil.open(
                player,
                promptItem,
                result -> scheduler.onEntity(viewer, () -> settle(player, result, onSubmit, onCancel, current)));
    }

    private void settle(
            Player player, AnvilResult result, Consumer<String> onSubmit, Runnable onCancel, BooleanSupplier current) {
        if (result instanceof AnvilResult.Submitted submitted && !settings.isCancel(submitted.text())) {
            onSubmit.accept(submitted.text());
            return;
        }
        if (current.getAsBoolean()) {
            player.sendMessage(guiText.text(player, TextInput.CANCELLED_KEY));
        }
        onCancel.run();
    }

    private boolean showsForm(Player player) {
        return bedrockScreen.available() && isBedrock(player) && !menuChoice.wantsChest(player);
    }
}
