package com.uxplima.uxmessentials.scenario;

import static org.assertj.core.api.Assertions.assertThat;

import java.lang.reflect.Proxy;
import java.util.HashSet;
import java.util.List;
import java.util.Map;

import org.bukkit.GameMode;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryAction;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.event.player.AsyncPlayerChatEvent;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;
import org.bukkit.inventory.InventoryView;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.view.AnvilView;

import io.papermc.paper.event.player.AsyncChatEvent;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;

import com.uxplima.uxmlib.bedrock.BedrockMenuChoice;
import org.geysermc.cumulus.form.impl.FormDefinitions;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.mockbukkit.mockbukkit.MockBukkit;

@Tag("integration")
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
@SuppressWarnings("deprecation")
class BedrockPinScenarioTest {

    private static final String TEXT_INPUT = """
            default-mode = anvil
            cancel-keywords = ["cancel"]
            modes {
              "security.verify-pin" = chat
              "security.create-pin" = anvil
            }
            """;

    private static final String PIN = "482916";
    private static final String OTHER_PIN = "135790";

    private static final String CREATE_PROMPT = "type a new pin";

    private static final String SMALL_CAPITALS = "ᴀʙᴄᴅᴇꜰɢʜɪᴊᴋʟᴍ" + "ɴᴏᴘǫʀꜱᴛᴜᴠᴡxʏᴢ";

    private static final String BACKOFF = "event=security_pin_prompt_backoff";

    private static final String CHAT_REFUSED = "event=security_input_chat_refused";

    private static final int[] DIGIT_SLOTS = {11, 12, 13, 14, 15, 20, 21, 22, 23, 24};

    private static final int SUBMIT_SLOT = 33;

    private static final GeyserServer GEYSER = GeyserServer.installed();

    private RunningPlugin running;

    @BeforeAll
    void start() {
        GEYSER.reset();
        running = RunningPlugin.start(Map.of("text-input.conf", TEXT_INPUT));
        MockBukkit.createMockPlugin("Geyser-Spigot");
    }

    @AfterAll
    void stop() {
        running.close();
        GEYSER.reset();
    }

    @Test
    void aBedrockPlayerHeldAtJoinVerificationTypesTheirPinIntoAnAnvilAndIsLetGo() {
        ScenarioPlayer player = bedrockPlayerWithPin("Bea");

        running.console("security force Bea");

        assertThat(asked(player)).isTrue();
        type(player, PIN);
        assertThat(said(player)).anyMatch(line -> line.contains("verified. welcome back."));
        running.run(player, "pin");
        assertThat(said(player)).anyMatch(line -> line.contains("a pin is set on your account."));
        assertThat(running.problems()).anyMatch(line -> line.contains(CHAT_REFUSED));
        assertThat(otherProblems()).isEmpty();
    }

    @Test
    void aBedrockPlayerWhoDismissesThePromptWhileHeldIsAskedAgain() {
        ScenarioPlayer player = bedrockPlayerWithPin("Bram");
        running.console("security force Bram");

        dismiss(player);

        assertThat(awaitAsked(player)).isTrue();
        type(player, PIN);
        assertThat(said(player)).anyMatch(line -> line.contains("verified. welcome back."));
        assertThat(otherProblems()).isEmpty();
    }

    @Test
    void aWrongTypedPinIsAskedForAgainAndCountsTowardTheSameLockout() {
        ScenarioPlayer player = bedrockPlayerWithPin("Bodhi");
        running.console("security force Bodhi");
        said(player);

        type(player, OTHER_PIN);

        assertThat(said(player)).anyMatch(line -> line.contains("attempts left: 2"));
        assertThat(awaitAsked(player)).isTrue();
        type(player, OTHER_PIN);
        assertThat(awaitAsked(player)).isTrue();
        type(player, OTHER_PIN);
        assertThat(player.isOnline()).isFalse();
    }

    @Test
    void aBedrockPlayerTheServerRequiresAPinFromCreatesOneByTypingItTwice() {
        ScenarioPlayer player = running.join("Cleo", joining -> {
            bedrockOnChests(joining);
            joining.addAttachment(running.plugin, "uxmessentials.security.pin.required", true);
        });

        assertThat(asked(player)).isTrue();
        type(player, PIN);
        assertThat(awaitAsked(player)).isTrue();
        dismiss(player);
        assertThat(awaitAsked(player)).isTrue();
        type(player, PIN);
        assertThat(said(player)).anyMatch(line -> line.contains("pin set."));
        running.run(player, "pin");
        assertThat(said(player)).anyMatch(line -> line.contains("a pin is set on your account."));
        assertThat(otherProblems()).isEmpty();
    }

    @Test
    void digitsFromAnotherScriptNeitherSlipPastTheBlockedListNorMakeAPinTheKeypadCannotEnter() {
        ScenarioPlayer player = running.join("Faye", joining -> {
            bedrockOnChests(joining);
            joining.addAttachment(running.plugin, "uxmessentials.security.pin.required", true);
        });
        said(player);

        type(player, "１２３４５６");
        assertThat(said(player)).anyMatch(line -> line.contains("that pin is too easy to guess."));
        assertThat(awaitAsked(player)).isTrue();
        type(player, "٤٨٢٩١٦");
        assertThat(said(player)).anyMatch(line -> line.contains("your pin must be digits only."));
        assertThat(awaitAsked(player)).isTrue();
        type(player, "４８２９１６");
        assertThat(awaitAsked(player)).isTrue();
        type(player, PIN);

        assertThat(said(player)).anyMatch(line -> line.contains("pin set."));
        assertThat(otherProblems()).isEmpty();
    }

    @Test
    void aBedrockPlayerTypesTheirPinToRunAProtectedCommand() {
        ScenarioPlayer player = bedrockPlayerWithPin("Rhea");
        player.addAttachment(running.plugin, "uxmessentials.gamemode.use", true);
        player.addAttachment(running.plugin, "uxmessentials.bypass.security", false);
        player.setGameMode(GameMode.SURVIVAL);

        typeCommand(player, "/gamemode creative");

        assertThat(player.getGameMode()).isEqualTo(GameMode.SURVIVAL);
        assertThat(asked(player)).isTrue();
        type(player, OTHER_PIN);
        assertThat(awaitAsked(player)).isTrue();
        type(player, PIN);
        assertThat(player.getGameMode()).isEqualTo(GameMode.CREATIVE);
        assertThat(otherProblems()).isEmpty();
    }

    @Test
    void aPromptDismissedTheMomentItOpensIsAskedAgainLessAndLessOften() {
        ScenarioPlayer player = bedrockPlayerWithPin("Basil");
        running.console("security force Basil");

        dismiss(player);
        assertThat(awaitAsked(player)).isTrue();
        dismiss(player);
        assertThat(awaitAsked(player)).isTrue();
        dismiss(player);

        assertThat(asked(player)).isFalse();
        assertThat(awaitAsked(player)).isTrue();
        type(player, PIN);
        assertThat(said(player)).anyMatch(line -> line.contains("verified. welcome back."));
        assertThat(running.problems()).anyMatch(line -> line.contains(BACKOFF));
        assertThat(otherProblems()).isEmpty();
    }

    @Test
    void aStillOpenReauthPromptAnsweredAfterAForcedReverifyLiftsTheFreeze() {
        ScenarioPlayer player = bedrockPlayerWithPin("Rory");
        player.addAttachment(running.plugin, "uxmessentials.gamemode.use", true);
        player.addAttachment(running.plugin, "uxmessentials.bypass.security", false);
        typeCommand(player, "/gamemode creative");

        running.console("security force Rory");
        type(player, PIN);

        assertThat(said(player)).anyMatch(line -> line.contains("verified. welcome back."));
        running.run(player, "pin");
        assertThat(said(player)).anyMatch(line -> line.contains("a pin is set on your account."));
    }

    @Test
    void aBedrockPromptStillUpWhenAResetSendsThePlayerToCreateAPinIsReplacedByTheRightQuestion() {
        ScenarioPlayer player = bedrockPlayerWithPin("Reese");
        running.console("security force Reese");
        assertThat(asked(player)).isTrue();
        player.addAttachment(running.plugin, "uxmessentials.security.pin.required", true);
        said(player);

        running.console("security reset Reese all");

        assertThat(said(player)).noneMatch(line -> line.contains("input cancelled"));
        assertThat(asked(player)).isTrue();
        assertThat(question(player)).contains(CREATE_PROMPT);
        type(player, OTHER_PIN);
        assertThat(awaitAsked(player)).isTrue();
        type(player, OTHER_PIN);
        assertThat(said(player)).anyMatch(line -> line.contains("pin set."));
    }

    @Test
    void aPromptLeftWithNothingToProveIsTakenAwayAndNoLongerHoldsChat() {
        ScenarioPlayer player = bedrockPlayerWithPin("Nell");
        running.console("security force Nell");
        assertThat(asked(player)).isTrue();

        running.console("security reset Nell all");

        assertThat(asked(player)).isFalse();
        said(player);
        running.chat(player, "hello");
        assertThat(said(player)).noneMatch(line -> line.contains("verify your account first"));
        assertThat(otherProblems()).isEmpty();
    }

    @Test
    void aBedrockCreateSessionLeftByAQuitCannotTakeTheNextVerificationsEntriesAsANewPin() {
        ScenarioPlayer first = running.join("Stella", joining -> {
            bedrockOnChests(joining);
            joining.addAttachment(running.plugin, "uxmessentials.security.pin.required", true);
        });
        assertThat(asked(first)).isTrue();
        running.quit(first);
        ScenarioPlayer player = running.join("Stella", BedrockPinScenarioTest::bedrockOnChests);
        running.run(player, "pin set " + PIN);
        running.console("security force Stella");
        said(player);

        type(player, OTHER_PIN);
        assertThat(awaitAsked(player)).isTrue();
        type(player, OTHER_PIN);

        List<String> said = said(player);
        assertThat(said).noneMatch(line -> line.contains("pin set."));
        assertThat(said).anyMatch(line -> line.contains("attempts left: 1"));
        stillHeld(player);
    }

    @Test
    void aJavaCreateSessionLeftByAQuitCannotTakeTheNextVerificationsEntriesAsANewPin() {
        ScenarioPlayer first = running.join(
                "Jules", joining -> joining.addAttachment(running.plugin, "uxmessentials.security.pin.required", true));
        assertThat(first.getOpenInventory().getType()).isEqualTo(InventoryType.CHEST);
        running.quit(first);
        ScenarioPlayer player = running.join("Jules");
        running.run(player, "pin set " + PIN);
        running.console("security force Jules");
        said(player);

        tap(player, OTHER_PIN);
        tap(player, OTHER_PIN);

        List<String> said = said(player);
        assertThat(said).noneMatch(line -> line.contains("pin set."));
        assertThat(said).anyMatch(line -> line.contains("attempts left: 1"));
        stillHeld(player);
    }

    @Test
    void aPlayerWhoNeverCreatesTheRequiredPinIsLetGoByTheEntryTimeout() {
        ScenarioPlayer player = running.join("Tess", joining -> {
            bedrockOnChests(joining);
            joining.addAttachment(running.plugin, "uxmessentials.security.pin.required", true);
        });
        assertThat(asked(player)).isTrue();

        for (int second = 0; second < 62 && player.isOnline(); second++) {
            running.settle();
        }

        assertThat(player.isOnline()).isFalse();
    }

    @Test
    void nothingAHeldPlayerTypesIntoChatReachesChat() {
        ScenarioPlayer player = bedrockPlayerWithPin("Gale");
        running.console("security force Gale");

        AsyncChatEvent chat = running.chat(player, PIN);
        AsyncPlayerChatEvent legacy =
                new AsyncPlayerChatEvent(true, player, PIN, new HashSet<>(running.server.getOnlinePlayers()));
        running.callOffTick(legacy);

        assertThat(chat.isCancelled()).isTrue();
        assertThat(legacy.isCancelled()).isTrue();
        type(player, PIN);
        assertThat(said(player)).anyMatch(line -> line.contains("verified. welcome back."));
    }

    @Test
    void aBedrockPlayerWhoKeepsFormsAnswersTheirPinInAForm() throws Exception {
        ScenarioPlayer player = running.join("Fern", joining -> GEYSER.connect(joining.getUniqueId()));
        running.run(player, "pin set " + PIN);
        said(player);
        int before = GEYSER.sent().size();

        running.console("security force Fern");

        List<GeyserServer.Sent> sent = GEYSER.sent();
        assertThat(sent).hasSize(before + 1);
        GeyserServer.Sent form = sent.getLast();
        assertThat(form.player()).isEqualTo(player.getUniqueId());
        assertThat(asked(player)).isFalse();
        FormDefinitions.instance().definitionFor(form.form()).handleFormResponse(form.form(), "[\"" + PIN + "\"]");
        running.settle();
        assertThat(said(player)).anyMatch(line -> line.contains("verified. welcome back."));
    }

    @Test
    void aJavaPlayerStillTapsTheKeypad() {
        ScenarioPlayer player = running.join("Jade");
        running.run(player, "pin set " + PIN);

        running.console("security force Jade");

        assertThat(player.getOpenInventory().getType()).isEqualTo(InventoryType.CHEST);
        tap(player, PIN);
        assertThat(said(player)).anyMatch(line -> line.contains("verified. welcome back."));
    }

    private static void bedrockOnChests(ScenarioPlayer joining) {
        GEYSER.connect(joining.getUniqueId());
        BedrockMenuChoice.onServer().write(joining, true);
    }

    private ScenarioPlayer bedrockPlayerWithPin(String name) {
        ScenarioPlayer player = running.join(name, BedrockPinScenarioTest::bedrockOnChests);
        running.run(player, "pin set " + PIN);
        said(player);
        return player;
    }

    private static boolean asked(ScenarioPlayer player) {
        return player.getOpenInventory().getType() == InventoryType.ANVIL;
    }

    private static String question(ScenarioPlayer player) {
        ItemStack paper = player.getOpenInventory().getTopInventory().getItem(0);
        assertThat(paper).as("the anvil's question").isNotNull();
        Component name = paper.getItemMeta().displayName();
        assertThat(name).as("the anvil's question").isNotNull();
        return fold(PlainTextComponentSerializer.plainText().serialize(name));
    }

    private boolean awaitAsked(ScenarioPlayer player) {
        for (int second = 0; second < 10 && !asked(player); second++) {
            running.settle();
        }
        return asked(player);
    }

    private void type(ScenarioPlayer player, String text) {
        InventoryView open = player.getOpenInventory();
        assertThat(open.getType()).as("an anvil to type into").isEqualTo(InventoryType.ANVIL);
        AnvilView anvil = (AnvilView) Proxy.newProxyInstance(
                AnvilView.class.getClassLoader(), new Class<?>[] {AnvilView.class}, (proxy, method, args) -> {
                    if (method.getName().equals("getRenameText")) {
                        return text;
                    }
                    if (method.getDeclaringClass() == Object.class) {
                        return switch (method.getName()) {
                            case "equals" -> proxy == args[0];
                            case "hashCode" -> System.identityHashCode(proxy);
                            default -> "typed anvil";
                        };
                    }
                    return InventoryView.class
                            .getMethod(method.getName(), method.getParameterTypes())
                            .invoke(open, args);
                });
        InventoryClickEvent take = new InventoryClickEvent(
                anvil, InventoryType.SlotType.RESULT, 2, ClickType.LEFT, InventoryAction.PICKUP_ALL);
        running.server.getPluginManager().callEvent(take);
        running.settle();
    }

    private void dismiss(ScenarioPlayer player) {
        player.closeInventory();
        running.settle();
    }

    private void tap(ScenarioPlayer player, String digits) {
        assertThat(player.getOpenInventory().getType()).as("a keypad to tap").isEqualTo(InventoryType.CHEST);
        digits.chars().forEach(digit -> running.click(player, DIGIT_SLOTS[digit - '0']));
        running.click(player, SUBMIT_SLOT);
    }

    private void stillHeld(ScenarioPlayer player) {
        said(player);
        running.run(player, "pin");
        assertThat(said(player)).anyMatch(line -> line.contains("verify your account first"));
    }

    private List<String> otherProblems() {
        return running.problems().stream()
                .filter(line -> !line.contains(BACKOFF) && !line.contains(CHAT_REFUSED))
                .toList();
    }

    private static List<String> said(ScenarioPlayer player) {
        return RunningPlugin.said(player).stream()
                .map(BedrockPinScenarioTest::fold)
                .toList();
    }

    private static String fold(String line) {
        StringBuilder folded = new StringBuilder(line.length());
        line.codePoints().forEach(point -> {
            int index = SMALL_CAPITALS.indexOf(point);
            folded.append(index < 0 ? Character.toString(point) : Character.toString('a' + index));
        });
        return folded.toString();
    }

    private void typeCommand(ScenarioPlayer player, String line) {
        PlayerCommandPreprocessEvent typed = new PlayerCommandPreprocessEvent(player, line);
        running.server.getPluginManager().callEvent(typed);
        if (!typed.isCancelled()) {
            player.performCommand(typed.getMessage().substring(1));
        }
        running.settle();
    }
}
