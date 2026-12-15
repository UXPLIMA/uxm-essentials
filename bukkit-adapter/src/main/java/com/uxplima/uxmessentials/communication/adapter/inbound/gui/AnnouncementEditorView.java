package com.uxplima.uxmessentials.communication.adapter.inbound.gui;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.Supplier;
import java.util.function.UnaryOperator;

import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import com.uxplima.uxmessentials.communication.application.port.AnnouncementStore;
import com.uxplima.uxmessentials.communication.application.port.AnnouncerSettingsStore;
import com.uxplima.uxmessentials.communication.domain.AnnouncerSettings;
import com.uxplima.uxmessentials.communication.domain.CommunicationMessageKey;
import com.uxplima.uxmessentials.communication.domain.StoredAnnouncement;
import com.uxplima.uxmessentials.shared.adapter.inbound.command.CommandFeedback;
import com.uxplima.uxmessentials.shared.adapter.inbound.gui.DescribedSetting;
import com.uxplima.uxmessentials.shared.adapter.inbound.gui.EditorLayoutDefaults;
import com.uxplima.uxmessentials.shared.adapter.inbound.gui.EntityListLayout;
import com.uxplima.uxmessentials.shared.adapter.inbound.gui.EntityListView;
import com.uxplima.uxmessentials.shared.adapter.inbound.gui.GuiLayouts;
import com.uxplima.uxmessentials.shared.adapter.inbound.gui.GuiText;
import com.uxplima.uxmessentials.shared.adapter.outbound.BukkitRefs;
import com.uxplima.uxmessentials.shared.adapter.outbound.style.Tiles;
import com.uxplima.uxmessentials.shared.application.message.TrustedMarkup;
import com.uxplima.uxmessentials.shared.application.port.Messages;
import com.uxplima.uxmessentials.shared.display.BroadcastChannel;
import com.uxplima.uxmessentials.shared.display.ConditionTargets;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.message.MessageKey;
import com.uxplima.uxmessentials.shared.domain.message.SharedMessageKey;
import com.uxplima.uxmlib.gui.input.InputRequest;
import com.uxplima.uxmlib.gui.input.TextInput;
import com.uxplima.uxmlib.item.ItemBuilder;
import com.uxplima.uxmlib.menu.EntityEditorLayout;
import com.uxplima.uxmlib.menu.EntityEditorView;
import com.uxplima.uxmlib.menu.Menus;
import com.uxplima.uxmlib.menu.property.EditableProperty;
import com.uxplima.uxmlib.menu.property.ListProperty;
import com.uxplima.uxmlib.menu.property.ListPropertyLayout;
import com.uxplima.uxmlib.menu.property.ListPropertyText;
import com.uxplima.uxmlib.menu.property.TextProperty;
import com.uxplima.uxmlib.menu.property.ToggleProperty;
import com.uxplima.uxmlib.scheduler.Scheduler;
import com.uxplima.uxmlib.text.style.Theme;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class AnnouncementEditorView {

    private static final String MODULE = "communication";
    private static final String LIST_LAYOUT = "announcement-editor-list";
    private static final String EDITOR_LAYOUT = "announcement-editor";
    private static final String SETTINGS_LAYOUT = "announcer-settings";

    private static final String CREATE_INPUT_KEY = "communication.announce-create";
    private static final String TEXT_FIELD_INPUT_KEY = "editor.text-field";
    private static final String LIST_ENTRY_INPUT_KEY = "editor.list-entry";

    private static final List<Integer> DEFAULT_PROPERTY_SLOTS = List.of(10, 11, 12, 13, 14, 15, 16, 19, 20);

    private static final int DEFAULT_BACK_SLOT = 22;
    private static final int DEFAULT_DELETE_SLOT = 26;
    private static final int DEFAULT_CREATE_SLOT = 45;

    private static final int SETTINGS_BUTTON_SLOT = 53;

    private static final List<Integer> SETTINGS_PROPERTY_SLOTS = List.of(11, 15);

    private static final int SETTINGS_BACK_SLOT = 22;

    private static final Object SETTINGS_SINGLETON = new Object();

    private static final PlayerRef GUI_ACTOR = new PlayerRef(new java.util.UUID(0L, 0L), "announce-gui");

    private final GuiText guiText;

    private final Supplier<Theme> theme;

    private final Scheduler scheduler;
    private final Messages messages;
    private final AnnouncementStore store;
    private final AnnouncerSettingsStore settingsStore;
    private final TextInput textInput;
    private final CommandFeedback feedback;
    private final ListPropertyLayout messageListLayout;
    private final EntityListView<StoredAnnouncement> list;
    private final EntityEditorView<StoredAnnouncement> editor;
    private final EntityEditorView<Object> settings;

    public AnnouncementEditorView(
            Menus menus,
            GuiText guiText,
            Supplier<Theme> theme,
            Scheduler scheduler,
            Messages messages,
            AnnouncementStore store,
            AnnouncerSettingsStore settingsStore,
            GuiLayouts guiLayouts,
            TextInput textInput) {
        Objects.requireNonNull(menus, "menus");
        this.guiText = Objects.requireNonNull(guiText, "guiText");
        this.theme = Objects.requireNonNull(theme, "theme");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.messages = Objects.requireNonNull(messages, "messages");
        this.feedback = new CommandFeedback(messages);
        this.store = Objects.requireNonNull(store, "store");
        this.settingsStore = Objects.requireNonNull(settingsStore, "settingsStore");
        this.textInput = Objects.requireNonNull(textInput, "textInput");
        Objects.requireNonNull(guiLayouts, "guiLayouts");

        this.messageListLayout = defaultMessageLayout();

        EntityEditorLayout editorLayout = guiLayouts.loadEntityEditor(
                MODULE,
                EDITOR_LAYOUT,
                EditorLayoutDefaults.withDelete(DEFAULT_PROPERTY_SLOTS, DEFAULT_BACK_SLOT, DEFAULT_DELETE_SLOT));
        this.editor = EntityEditorView.<StoredAnnouncement>builder()
                .menus(menus)
                .guiText(guiText)
                .layout(editorLayout)
                .title((viewer, announcement) -> guiText.text(
                        viewer, CommunicationMessageKey.ANNOUNCE_EDITOR_TITLE.key(), Map.of("id", announcement.id())))
                .valueLore("")
                .backName(CommunicationMessageKey.ANNOUNCE_EDITOR_BACK.key())
                .properties(announcement -> DescribedSetting.all(guiText, properties(announcement)))
                .onBack(player -> openList(player, BukkitRefs.toRef(player)))
                .onDelete(
                        CommunicationMessageKey.ANNOUNCE_EDITOR_DELETE.key(),
                        CommunicationMessageKey.ANNOUNCE_EDITOR_DELETE_CONFIRM.key(),
                        this::deleteAnnouncement)
                .deleteLore(CommunicationMessageKey.ANNOUNCE_EDITOR_DELETE_LORE.key())
                .build();

        EntityListLayout listLayout = guiLayouts.loadEntityList(
                MODULE,
                LIST_LAYOUT,
                EntityListLayout.withCreate(Material.PAPER, DEFAULT_CREATE_SLOT, Material.LIME_DYE)
                        .withAction(SETTINGS_BUTTON_SLOT, Material.COMPARATOR));
        EntityEditorLayout settingsLayout = guiLayouts.loadEntityEditor(
                MODULE, SETTINGS_LAYOUT, EditorLayoutDefaults.backOnly(SETTINGS_PROPERTY_SLOTS, SETTINGS_BACK_SLOT));
        this.settings = EntityEditorView.builder()
                .menus(menus)
                .guiText(guiText)
                .layout(settingsLayout)
                .title((viewer, ignored) -> guiText.text(viewer, CommunicationMessageKey.ANNOUNCE_SETTINGS_TITLE.key()))
                .valueLore("")
                .backName(CommunicationMessageKey.ANNOUNCE_SETTINGS_BACK.key())
                .properties(ignored -> DescribedSetting.all(guiText, settingsProperties()))
                .onBack(player -> openList(player, BukkitRefs.toRef(player)))
                .build();

        this.list = EntityListView.<StoredAnnouncement>builder()
                .menus(menus)
                .guiText(guiText)
                .layout(listLayout)
                .title(CommunicationMessageKey.ANNOUNCE_EDITOR_LIST_TITLE)
                .navNames(
                        CommunicationMessageKey.ANNOUNCE_EDITOR_LIST_PREV,
                        CommunicationMessageKey.ANNOUNCE_EDITOR_LIST_NEXT)
                .entities(store::all)
                .iconRenderer(this::listIcon)
                .onSelect((player, announcement) -> editor.open(player, announcement))
                .emptyTile(
                        CommunicationMessageKey.ANNOUNCE_EDITOR_LIST_EMPTY_NAME,
                        CommunicationMessageKey.ANNOUNCE_EDITOR_LIST_EMPTY_LORE)
                .onCreate(
                        CommunicationMessageKey.ANNOUNCE_EDITOR_LIST_CREATE,
                        CommunicationMessageKey.ANNOUNCE_EDITOR_LIST_CREATE_LORE,
                        this::promptCreate)
                .onAction(
                        CommunicationMessageKey.ANNOUNCE_SETTINGS_BUTTON,
                        CommunicationMessageKey.ANNOUNCE_SETTINGS_BUTTON_LORE,
                        this::openSettings)
                .build();
    }

    public void open(Player player, PlayerRef viewer) {
        list.open(player, viewer);
    }

    private void openList(Player player, PlayerRef viewer) {
        list.open(player, viewer);
    }

    private void openSettings(Player player) {
        settings.open(player, SETTINGS_SINGLETON);
    }

    public EntityEditorView<Object> settings() {
        return settings;
    }

    private List<EditableProperty> settingsProperties() {
        return List.of(intervalProperty(), minPlayersProperty());
    }

    private EditableProperty intervalProperty() {
        return new TextProperty(
                TEXT_FIELD_INPUT_KEY,
                CommunicationMessageKey.ANNOUNCE_SETTINGS_PROP_INTERVAL.key(),
                CommunicationMessageKey.ANNOUNCE_SETTINGS_PROP_INTERVAL_PROMPT.key(),
                Material.CLOCK,
                () -> intervalWord(currentSettings()),
                AnnouncementEditorView::parseLong,
                raw -> saveSettings(settings -> settings.withIntervalSeconds(parseLongOrClear(raw))),
                textInput::prompt,
                scheduler);
    }

    private EditableProperty minPlayersProperty() {
        return new TextProperty(
                TEXT_FIELD_INPUT_KEY,
                CommunicationMessageKey.ANNOUNCE_SETTINGS_PROP_MIN_PLAYERS.key(),
                CommunicationMessageKey.ANNOUNCE_SETTINGS_PROP_MIN_PLAYERS_PROMPT.key(),
                Material.PLAYER_HEAD,
                () -> minPlayersWord(currentSettings()),
                AnnouncementEditorView::parseLong,
                raw -> saveSettings(settings -> settings.withMinOnlinePlayers((int) parseLongOrClear(raw))),
                textInput::prompt,
                scheduler);
    }

    private AnnouncerSettings currentSettings() {
        return settingsStore.load();
    }

    private void saveSettings(UnaryOperator<AnnouncerSettings> mutation) {
        settingsStore.save(mutation.apply(currentSettings()));
    }

    private String intervalWord(AnnouncerSettings settings) {
        return settings.interval()
                .map(duration -> Long.toString(duration.toSeconds()))
                .orElseGet(this::defaultWord);
    }

    private String minPlayersWord(AnnouncerSettings settings) {
        return settings.minOnlinePlayers().isPresent()
                ? Integer.toString(settings.minOnlinePlayers().getAsInt())
                : defaultWord();
    }

    private String defaultWord() {
        return messages.resolve(GUI_ACTOR, CommunicationMessageKey.ANNOUNCE_SETTINGS_VALUE_DEFAULT, Map.of());
    }

    private static Optional<String> parseLong(String raw) {
        String trimmed = raw.trim();
        if (isClearToken(trimmed)) {
            return Optional.of(trimmed);
        }
        try {
            long value = Long.parseLong(trimmed);
            return value >= 0 ? Optional.of(Long.toString(value)) : Optional.empty();
        } catch (NumberFormatException notANumber) {
            return Optional.empty();
        }
    }

    private static long parseLongOrClear(String accepted) {
        String trimmed = accepted.trim();
        if (isClearToken(trimmed)) {
            return -1L;
        }
        return Long.parseLong(trimmed);
    }

    private static boolean isClearToken(String trimmed) {
        return trimmed.equals("-") || trimmed.equalsIgnoreCase("default") || trimmed.equalsIgnoreCase("clear");
    }

    private void deleteAnnouncement(Player player, StoredAnnouncement announcement) {
        PlayerRef viewer = BukkitRefs.toRef(player);
        scheduler.async(() -> {
            store.delete(announcement.id());
            scheduler.entity(player, () -> list.open(player, viewer));
        });
    }

    public EntityEditorView<StoredAnnouncement> editor() {
        return editor;
    }

    public EntityListView<StoredAnnouncement> list() {
        return list;
    }

    private ItemStack listIcon(PlayerRef viewer, StoredAnnouncement announcement, int position) {
        Map<String, String> placeholders = Map.of(
                "id", announcement.id(),
                "state", TrustedMarkup.of(enabledWord(viewer, announcement.enabled())),
                "lines", Integer.toString(announcement.lines().size()),
                "channels", channels(announcement));
        return ItemBuilder.of(announcement.enabled() ? Material.PAPER : Material.GRAY_DYE)
                .name(Tiles.blankName())
                .lore(Tiles.titled(
                        guiText.text(viewer, CommunicationMessageKey.ANNOUNCE_EDITOR_ENTRY_NAME, placeholders),
                        guiText.text(viewer, CommunicationMessageKey.ANNOUNCE_EDITOR_ENTRY_LORE, placeholders),
                        position))
                .build();
    }

    private void promptCreate(Player player) {
        PlayerRef viewer = BukkitRefs.toRef(player);
        textInput.prompt(
                player,
                InputRequest.of(CREATE_INPUT_KEY, CommunicationMessageKey.ANNOUNCE_EDITOR_LIST_CREATE_PROMPT.key()),
                text -> handleCreate(player, text),
                () -> list.open(player, viewer));
    }

    private void handleCreate(Player player, String text) {
        PlayerRef viewer = BukkitRefs.toRef(player);
        if (text.isBlank()) {
            list.open(player, viewer);
            return;
        }
        create(player, text.trim());
    }

    void create(Player player, String id) {
        PlayerRef viewer = BukkitRefs.toRef(player);
        scheduler.async(() -> {
            if (store.exists(id)) {
                scheduler.entity(player, () -> {
                    feedback.send(player, CommunicationMessageKey.ANNOUNCE_EDITOR_CREATE_EXISTS, Map.of("id", id));
                    list.open(player, viewer);
                });
                return;
            }
            store.save(StoredAnnouncement.fresh(id, "<muted>" + id));
            store.find(id)
                    .ifPresent(created -> scheduler.entity(player, () -> {
                        feedback.send(player, CommunicationMessageKey.ANNOUNCE_EDITOR_CREATED, Map.of("id", id));
                        editor.open(player, created);
                    }));
        });
    }

    private List<EditableProperty> properties(StoredAnnouncement announcement) {
        String id = announcement.id();
        List<EditableProperty> props = new ArrayList<>();
        props.add(messageProperty(id));
        props.add(enabledProperty(id));
        props.add(channelProperty(
                id, BroadcastChannel.CHAT, CommunicationMessageKey.ANNOUNCE_EDITOR_PROP_CHANNEL_CHAT, Material.PAPER));
        props.add(channelProperty(
                id,
                BroadcastChannel.ACTION_BAR,
                CommunicationMessageKey.ANNOUNCE_EDITOR_PROP_CHANNEL_ACTION_BAR,
                Material.SPRUCE_SIGN));
        props.add(channelProperty(
                id,
                BroadcastChannel.TITLE,
                CommunicationMessageKey.ANNOUNCE_EDITOR_PROP_CHANNEL_TITLE,
                Material.OAK_SIGN));
        props.add(channelProperty(
                id,
                BroadcastChannel.SUBTITLE,
                CommunicationMessageKey.ANNOUNCE_EDITOR_PROP_CHANNEL_SUBTITLE,
                Material.BIRCH_SIGN));
        props.add(channelProperty(
                id,
                BroadcastChannel.BOSS_BAR,
                CommunicationMessageKey.ANNOUNCE_EDITOR_PROP_CHANNEL_BOSS_BAR,
                Material.DRAGON_HEAD));
        props.add(worldProperty(id));
        props.add(permissionProperty(id));
        return props;
    }

    private EditableProperty messageProperty(String id) {
        return new ListProperty(
                LIST_ENTRY_INPUT_KEY,
                CommunicationMessageKey.ANNOUNCE_EDITOR_PROP_MESSAGE.key(),
                Material.WRITABLE_BOOK,
                guiText,
                theme,
                () -> current(id).map(StoredAnnouncement::lines).orElse(List.of()),
                lines -> applyLines(id, lines),
                new ListPropertyText(
                        CommunicationMessageKey.ANNOUNCE_EDITOR_MESSAGE_TITLE.key(),
                        CommunicationMessageKey.ANNOUNCE_EDITOR_MESSAGE_ENTRY_NAME.key(),
                        CommunicationMessageKey.ANNOUNCE_EDITOR_MESSAGE_ENTRY_HINTS.key(),
                        CommunicationMessageKey.ANNOUNCE_EDITOR_MESSAGE_ADD.key(),
                        CommunicationMessageKey.ANNOUNCE_EDITOR_MESSAGE_ADD_PROMPT.key(),
                        CommunicationMessageKey.ANNOUNCE_EDITOR_MESSAGE_EDIT_PROMPT.key(),
                        CommunicationMessageKey.ANNOUNCE_EDITOR_MESSAGE_REMOVE_CONFIRM.key(),
                        CommunicationMessageKey.ANNOUNCE_EDITOR_MESSAGE_BACK.key(),
                        SharedMessageKey.EDITOR_VALUE_NONE.key(),
                        ""),
                messageListLayout,
                textInput::prompt,
                scheduler);
    }

    private void applyLines(String id, List<String> next) {
        List<String> lines = next.isEmpty() ? List.of(" ") : next;
        update(id, announcement -> announcement.withLines(lines));
    }

    private EditableProperty enabledProperty(String id) {
        return ToggleProperty.ofBoolean(
                CommunicationMessageKey.ANNOUNCE_EDITOR_PROP_ENABLED.key(),
                Material.LEVER,
                () -> current(id).map(StoredAnnouncement::enabled).orElse(false),
                this::enabledWord,
                value -> update(id, announcement -> announcement.withEnabled(value)),
                scheduler);
    }

    private EditableProperty channelProperty(String id, BroadcastChannel channel, MessageKey label, Material icon) {
        return ToggleProperty.ofBoolean(
                label.key(),
                icon,
                () -> current(id)
                        .map(announcement -> announcement.channels().contains(channel))
                        .orElse(false),
                this::onOff,
                value -> update(
                        id,
                        announcement ->
                                announcement.withChannels(toggleChannel(announcement.channels(), channel, value))),
                scheduler);
    }

    private static Set<BroadcastChannel> toggleChannel(
            Set<BroadcastChannel> current, BroadcastChannel channel, boolean on) {
        Set<BroadcastChannel> next = new LinkedHashSet<>(current);
        if (on) {
            next.add(channel);
        } else {
            next.remove(channel);
        }
        return next;
    }

    private EditableProperty worldProperty(String id) {
        return new TextProperty(
                TEXT_FIELD_INPUT_KEY,
                CommunicationMessageKey.ANNOUNCE_EDITOR_PROP_WORLD.key(),
                CommunicationMessageKey.ANNOUNCE_EDITOR_PROP_WORLD_PROMPT.key(),
                Material.GRASS_BLOCK,
                () -> current(id)
                        .flatMap(announcement -> ConditionTargets.world(announcement.condition()))
                        .orElseGet(this::none),
                raw -> Optional.of(clearToken(raw)),
                value -> update(
                        id,
                        announcement -> announcement.withCondition(
                                ConditionTargets.withWorld(announcement.condition(), value))),
                textInput::prompt,
                scheduler);
    }

    private EditableProperty permissionProperty(String id) {
        return new TextProperty(
                TEXT_FIELD_INPUT_KEY,
                CommunicationMessageKey.ANNOUNCE_EDITOR_PROP_PERMISSION.key(),
                CommunicationMessageKey.ANNOUNCE_EDITOR_PROP_PERMISSION_PROMPT.key(),
                Material.NAME_TAG,
                () -> current(id)
                        .flatMap(announcement -> ConditionTargets.permission(announcement.condition()))
                        .orElseGet(this::none),
                raw -> Optional.of(clearToken(raw)),
                value -> update(
                        id,
                        announcement -> announcement.withCondition(
                                ConditionTargets.withPermission(announcement.condition(), value))),
                textInput::prompt,
                scheduler);
    }

    private Optional<StoredAnnouncement> current(String id) {
        return store.find(id);
    }

    private void update(String id, UnaryOperator<StoredAnnouncement> mutation) {
        current(id).ifPresent(announcement -> store.save(mutation.apply(announcement)));
    }

    private static String clearToken(String raw) {
        String trimmed = raw.trim();
        if (trimmed.equals("-") || trimmed.equalsIgnoreCase("none") || trimmed.equalsIgnoreCase("clear")) {
            return "";
        }
        return trimmed;
    }

    private String enabledWord(Player viewer, boolean enabled) {
        return enabledWord(BukkitRefs.toRef(viewer), enabled);
    }

    private String enabledWord(PlayerRef viewer, boolean enabled) {
        return messages.resolve(
                viewer,
                enabled
                        ? CommunicationMessageKey.ANNOUNCE_EDITOR_VALUE_ON
                        : CommunicationMessageKey.ANNOUNCE_EDITOR_VALUE_OFF,
                Map.of());
    }

    private String onOff(Player viewer, boolean on) {
        return enabledWord(viewer, on);
    }

    private String none() {
        return messages.resolve(GUI_ACTOR, CommunicationMessageKey.ANNOUNCE_EDITOR_VALUE_NONE, Map.of());
    }

    private static ListPropertyLayout defaultMessageLayout() {
        return new ListPropertyLayout(
                6,
                List.of(10, 11, 12, 13, 14, 15, 16, 19, 20, 21, 22, 23, 24, 25, 28, 29, 30, 31, 32, 33, 34),
                45,
                49,
                Material.PAPER,
                Material.LIME_DYE,
                Material.FEATHER,
                Material.GRAY_STAINED_GLASS_PANE);
    }

    private static String channels(StoredAnnouncement announcement) {
        return announcement.channels().stream()
                .map(Enum::name)
                .sorted()
                .reduce((a, b) -> a + ", " + b)
                .orElse("");
    }
}
