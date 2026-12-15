package com.uxplima.uxmessentials.npc.adapter.inbound.gui;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.function.BiConsumer;
import java.util.function.Supplier;

import org.bukkit.Material;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;

import com.uxplima.uxmessentials.npc.adapter.NpcServices;
import com.uxplima.uxmessentials.npc.adapter.inbound.command.NpcSkinByName;
import com.uxplima.uxmessentials.npc.application.SetNpcState;
import com.uxplima.uxmessentials.npc.application.port.NpcRepository;
import com.uxplima.uxmessentials.npc.domain.Npc;
import com.uxplima.uxmessentials.npc.domain.NpcMessageKey;
import com.uxplima.uxmessentials.npc.domain.NpcName;
import com.uxplima.uxmessentials.npc.domain.NpcSkin;
import com.uxplima.uxmessentials.shared.adapter.inbound.gui.DescribedSetting;
import com.uxplima.uxmessentials.shared.adapter.inbound.gui.GuiText;
import com.uxplima.uxmessentials.shared.adapter.outbound.BukkitRefs;
import com.uxplima.uxmessentials.shared.application.port.Messages;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.Position;
import com.uxplima.uxmessentials.shared.domain.action.ClickAction;
import com.uxplima.uxmessentials.shared.domain.message.MessageKey;
import com.uxplima.uxmessentials.shared.domain.message.SharedMessageKey;
import com.uxplima.uxmlib.gui.input.TextInput;
import com.uxplima.uxmlib.menu.EntityEditorLayout;
import com.uxplima.uxmlib.menu.EntityEditorView;
import com.uxplima.uxmlib.menu.Menus;
import com.uxplima.uxmlib.menu.property.EditableProperty;
import com.uxplima.uxmlib.menu.property.EnumProperty;
import com.uxplima.uxmlib.menu.property.ListProperty;
import com.uxplima.uxmlib.menu.property.ListPropertyText;
import com.uxplima.uxmlib.menu.property.NumberProperty;
import com.uxplima.uxmlib.menu.property.TextProperty;
import com.uxplima.uxmlib.menu.property.ToggleProperty;
import com.uxplima.uxmlib.menu.property.colour.ColourPickerLayout;
import com.uxplima.uxmlib.menu.property.colour.ColourPickerText;
import com.uxplima.uxmlib.menu.property.colour.ColourProperty;
import com.uxplima.uxmlib.scheduler.Scheduler;
import com.uxplima.uxmlib.text.style.Theme;

public final class NpcEditorView {

    private static final long SCALE_FACTOR = 100L;

    private final GuiText guiText;

    private final Supplier<Theme> theme;

    private final Scheduler scheduler;
    private final NpcRepository repository;
    private final NpcServices services;
    private final NpcSkinByName skinByName;
    private final TextInput textInput;
    private final Messages messages;
    private final NpcEditorSubLayouts sub;
    private final ColourPickerLayout colourPicker;
    private final ColourPickerText colourPickerText;
    private final EntityEditorView<Npc> view;

    public NpcEditorView(
            Menus menus,
            GuiText guiText,
            Supplier<Theme> theme,
            Scheduler scheduler,
            NpcRepository repository,
            NpcServices services,
            NpcSkinByName skinByName,
            TextInput textInput,
            Messages messages,
            EntityEditorLayout layout,
            NpcEditorSubLayouts sub,
            ColourPickerLayout colourPicker,
            BiConsumer<Player, PlayerRef> onBack) {
        Objects.requireNonNull(menus, "menus");
        this.guiText = Objects.requireNonNull(guiText, "guiText");
        this.theme = Objects.requireNonNull(theme, "theme");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.repository = Objects.requireNonNull(repository, "repository");
        this.services = Objects.requireNonNull(services, "services");
        this.skinByName = Objects.requireNonNull(skinByName, "skinByName");
        this.textInput = Objects.requireNonNull(textInput, "textInput");
        this.messages = Objects.requireNonNull(messages, "messages");
        this.sub = Objects.requireNonNull(sub, "sub");
        this.colourPicker = Objects.requireNonNull(colourPicker, "colourPicker");
        this.colourPickerText = ColourPickerText.shared();
        Objects.requireNonNull(layout, "layout");
        Objects.requireNonNull(onBack, "onBack");
        this.view = EntityEditorView.<Npc>builder()
                .menus(menus)
                .guiText(guiText)
                .layout(layout)
                .title(this::title)
                .valueLore("")
                .backName(NpcMessageKey.NPC_GUI_EDITOR_BACK.key())
                .properties(npc -> DescribedSetting.all(guiText, properties(npc)))
                .onBack(player -> onBack.accept(player, BukkitRefs.toRef(player)))
                .onDelete(
                        NpcMessageKey.NPC_GUI_EDITOR_DELETE.key(),
                        NpcMessageKey.NPC_GUI_EDITOR_DELETE_CONFIRM.key(),
                        (player, npc) -> services.delete().delete(ref(player), npc.name()))
                .deleteLore(NpcMessageKey.NPC_GUI_EDITOR_DELETE_LORE.key())
                .build();
    }

    public void open(Player player, PlayerRef viewer, Npc npc) {
        view.open(player, npc);
    }

    EntityEditorView<Npc> grid() {
        return view;
    }

    private Component title(Player viewer, Npc npc) {
        return guiText.text(
                viewer,
                NpcMessageKey.NPC_GUI_EDITOR_TITLE.key(),
                Map.of("name", npc.name().value()));
    }

    private List<EditableProperty> properties(Npc npc) {
        NpcName name = npc.name();
        List<EditableProperty> props = new ArrayList<>();
        props.add(nameProperty(name));
        props.add(skinProperty(name));
        props.add(typeProperty(name));
        props.add(equipmentProperty(name));
        props.add(poseProperty(name));
        props.add(lookProperty(name));
        props.add(collidableProperty(name));
        props.add(glowProperty(name));
        props.add(glowColorProperty(name));
        props.add(displayNameProperty(name));
        props.add(mirrorProperty(name));
        props.add(scaleProperty(name));
        props.add(stateProperty(
                name, SetNpcState.Flag.ON_FIRE, NpcMessageKey.NPC_GUI_PROP_ON_FIRE, Material.FLINT_AND_STEEL));
        props.add(
                stateProperty(name, SetNpcState.Flag.INVISIBLE, NpcMessageKey.NPC_GUI_PROP_INVISIBLE, Material.GLASS));
        props.add(stateProperty(name, SetNpcState.Flag.SILENT, NpcMessageKey.NPC_GUI_PROP_SILENT, Material.WHITE_WOOL));
        props.add(showInTabProperty(name));
        props.add(actionsProperty(name));
        props.add(moveProperty(name));
        props.add(teleportProperty(name));
        return props;
    }

    private EditableProperty nameProperty(NpcName name) {
        return new TextProperty(
                "editor.text-field",
                NpcMessageKey.NPC_GUI_PROP_NAME.key(),
                NpcMessageKey.NPC_GUI_PROP_NAME_PROMPT.key(),
                Material.NAME_TAG,
                name::value,
                raw -> raw.isBlank() ? Optional.empty() : Optional.of(raw.trim()),
                value -> rename(name, NpcName.of(value)),
                textInput::prompt,
                scheduler);
    }

    private void rename(NpcName from, NpcName to) {
        if (from.equals(to)) {
            return;
        }
        Optional<Npc> existing = repository.find(from);
        if (existing.isEmpty()) {
            return;
        }
        Position at = existing.get().location();
        if (services.copy().copy(GUI_ACTOR, from, to, at).isOk()) {
            services.delete().delete(GUI_ACTOR, from);
        }
    }

    private EditableProperty skinProperty(NpcName name) {
        return new TextProperty(
                "editor.text-field",
                NpcMessageKey.NPC_GUI_PROP_SKIN.key(),
                NpcMessageKey.NPC_GUI_PROP_SKIN_PROMPT.key(),
                Material.PLAYER_HEAD,
                () -> skinSummary(name),
                raw -> raw.isBlank() ? Optional.empty() : Optional.of(raw.trim()),
                value -> applySkin(name, value),
                textInput::prompt,
                scheduler);
    }

    private void applySkin(NpcName name, String raw) {
        String trimmed = raw.strip();
        if (trimmed.equals("-") || trimmed.equalsIgnoreCase("none") || trimmed.equalsIgnoreCase("clear")) {
            services.skin().clearSkin(GUI_ACTOR, name);
            return;
        }
        skinByName.apply(GUI_ACTOR, name, trimmed);
    }

    private EditableProperty typeProperty(NpcName name) {
        return new EnumProperty<>(
                NpcMessageKey.NPC_GUI_PROP_TYPE.key(),
                NpcMessageKey.NPC_GUI_SELECT_TYPE.key(),
                Material.VILLAGER_SPAWN_EGG,
                guiText,
                renderableTypes(),
                () -> currentType(name),
                (viewer, value) ->
                        value.name().toLowerCase(java.util.Locale.ROOT).replace('_', ' '),
                value -> services.type().setEntityType(GUI_ACTOR, name, value.name()),
                sub.selectorOptionIcon(),
                NpcTypeIcon::iconFor,
                sub.selectorFiller(),
                sub.selectorSlots(),
                sub.selectorRows(),
                scheduler);
    }

    private EditableProperty poseProperty(NpcName name) {
        return new EnumProperty<>(
                NpcMessageKey.NPC_GUI_PROP_POSE.key(),
                NpcMessageKey.NPC_GUI_SELECT_POSE.key(),
                Material.ARMOR_STAND,
                guiText,
                POSES,
                () -> currentPose(name),
                (viewer, value) -> value.toLowerCase(java.util.Locale.ROOT).replace('_', ' '),
                value -> services.pose().setPose(GUI_ACTOR, name, value),
                sub.selectorOptionIcon(),
                sub.selectorFiller(),
                sub.selectorSlots(),
                sub.selectorRows(),
                scheduler);
    }

    private EditableProperty glowColorProperty(NpcName name) {
        return new ColourProperty(
                NpcMessageKey.NPC_GUI_PROP_GLOW_COLOR.key(),
                Material.GLOWSTONE,
                () -> glowArgb(name),
                argb -> setGlowColor(
                        name,
                        NamedTextColor.nearestTo(TextColor.color(argb & RGB_MASK))
                                .toString()),
                () -> setGlowColor(name, ""),
                NO_GLOW_OVERRIDE,
                this::defaultWord,
                guiText,
                colourPickerText,
                colourPicker,
                textInput::prompt,
                scheduler);
    }

    private int glowArgb(NpcName name) {
        String raw = currentGlowColorRaw(name);
        if (raw.isBlank()) {
            return NO_GLOW_OVERRIDE;
        }
        NamedTextColor colour = NamedTextColor.NAMES.value(raw.toLowerCase(Locale.ROOT));
        return colour == null ? NO_GLOW_OVERRIDE : (OPAQUE_ALPHA | colour.value());
    }

    private EditableProperty lookProperty(NpcName name) {
        return ToggleProperty.ofBoolean(
                NpcMessageKey.NPC_GUI_PROP_LOOK.key(),
                Material.ENDER_EYE,
                () -> current(name).map(Npc::lookAtPlayer).orElse(true),
                this::onOff,
                on -> services.look().setLookAtPlayer(GUI_ACTOR, name, on),
                scheduler);
    }

    private EditableProperty collidableProperty(NpcName name) {
        return ToggleProperty.ofBoolean(
                NpcMessageKey.NPC_GUI_PROP_COLLIDABLE.key(),
                Material.SHIELD,
                () -> current(name).map(Npc::collidable).orElse(false),
                this::onOff,
                on -> services.collidable().setCollidable(GUI_ACTOR, name, on),
                scheduler);
    }

    private EditableProperty glowProperty(NpcName name) {
        return ToggleProperty.ofBoolean(
                NpcMessageKey.NPC_GUI_PROP_GLOW.key(),
                Material.GLOWSTONE_DUST,
                () -> current(name).map(Npc::glowing).orElse(false),
                this::onOff,
                on -> services.glow().setGlowing(GUI_ACTOR, name, on, currentGlowColorRaw(name)),
                scheduler);
    }

    private EditableProperty mirrorProperty(NpcName name) {
        return ToggleProperty.ofBoolean(
                NpcMessageKey.NPC_GUI_PROP_MIRROR.key(),
                Material.GLASS_PANE,
                () -> current(name).map(Npc::mirrorSkin).orElse(false),
                this::onOff,
                on -> services.mirror().setMirror(GUI_ACTOR, name, on),
                scheduler);
    }

    private EditableProperty stateProperty(NpcName name, SetNpcState.Flag flag, MessageKey label, Material icon) {
        return ToggleProperty.ofBoolean(
                label.key(),
                icon,
                () -> stateValue(name, flag),
                this::onOff,
                on -> services.state().setState(GUI_ACTOR, name, flag, on),
                scheduler);
    }

    private EditableProperty showInTabProperty(NpcName name) {
        return ToggleProperty.ofBoolean(
                NpcMessageKey.NPC_GUI_PROP_SHOW_IN_TAB.key(),
                Material.PAPER,
                () -> current(name).map(Npc::showInTab).orElse(false),
                this::onOff,
                on -> services.showInTab().setShowInTab(GUI_ACTOR, name, on),
                scheduler);
    }

    private EditableProperty scaleProperty(NpcName name) {
        return new NumberProperty(
                NpcMessageKey.NPC_GUI_PROP_SCALE.key(),
                Material.CLOCK,
                () -> Math.round(current(name).map(Npc::scale).orElse(Npc.DEFAULT_SCALE) * SCALE_FACTOR),
                10,
                10,
                Math.round(0.0625 * SCALE_FACTOR),
                Math.round(16.0 * SCALE_FACTOR),
                value -> services.scale().setScale(GUI_ACTOR, name, value / (double) SCALE_FACTOR),
                scheduler);
    }

    private EditableProperty displayNameProperty(NpcName name) {
        return new TextProperty(
                "editor.text-field",
                NpcMessageKey.NPC_GUI_PROP_DISPLAY_NAME.key(),
                NpcMessageKey.NPC_GUI_PROP_DISPLAY_NAME_PROMPT.key(),
                Material.OAK_SIGN,
                () -> current(name)
                        .map(Npc::displayName)
                        .filter(s -> !s.isBlank())
                        .orElseGet(this::none),
                raw -> raw.isBlank() ? Optional.empty() : Optional.of(raw.trim()),
                value -> applyDisplayName(name, value),
                textInput::prompt,
                scheduler);
    }

    private EditableProperty equipmentProperty(NpcName name) {
        return new NpcEquipmentProperty(
                guiText,
                messages,
                sub.equipment(),
                () -> current(name).map(Npc::equipment).orElse(Map.of()),
                (slot, token) -> services.equip().setEquipment(GUI_ACTOR, name, slot, token),
                slot -> {
                    services.equip().setEquipment(GUI_ACTOR, name, slot, "");
                    return null;
                },
                scheduler);
    }

    private EditableProperty actionsProperty(NpcName name) {
        return new ListProperty(
                "editor.list-entry",
                NpcMessageKey.NPC_GUI_PROP_ACTIONS.key(),
                Material.COMMAND_BLOCK,
                guiText,
                theme,
                () -> currentActionLines(name),
                lines -> applyActions(name, lines),
                new ListPropertyText(
                        NpcMessageKey.NPC_GUI_ACTIONS_TITLE.key(),
                        NpcMessageKey.NPC_GUI_ACTIONS_ENTRY_NAME.key(),
                        NpcMessageKey.NPC_GUI_ACTIONS_ENTRY_HINTS.key(),
                        NpcMessageKey.NPC_GUI_ACTIONS_ADD.key(),
                        NpcMessageKey.NPC_GUI_ACTIONS_ADD_PROMPT.key(),
                        NpcMessageKey.NPC_GUI_ACTIONS_EDIT_PROMPT.key(),
                        NpcMessageKey.NPC_GUI_ACTIONS_REMOVE_CONFIRM.key(),
                        NpcMessageKey.NPC_GUI_ACTIONS_BACK.key(),
                        SharedMessageKey.EDITOR_VALUE_NONE.key(),
                        ""),
                sub.actions(),
                textInput::prompt,
                scheduler);
    }

    private EditableProperty moveProperty(NpcName name) {
        String hint = current(name).map(npc -> locationHint(npc.location())).orElse("");
        return new NpcActionButton(
                NpcMessageKey.NPC_GUI_PROP_MOVE,
                Material.COMPASS,
                hint,
                (player, reopen) -> {
                    Position at = BukkitRefs.toPosition(Objects.requireNonNull(player.getLocation(), "location"));
                    scheduler.async(() -> {
                        services.move().move(ref(player), name, at);
                        scheduler.entity(player, reopen);
                    });
                },
                scheduler);
    }

    private EditableProperty teleportProperty(NpcName name) {
        String hint = current(name).map(npc -> locationHint(npc.location())).orElse("");
        return new NpcActionButton(
                NpcMessageKey.NPC_GUI_PROP_TELEPORT,
                Material.ENDER_PEARL,
                hint,
                (player, reopen) -> {
                    player.closeInventory();
                    scheduler.async(() -> services.teleport().teleport(ref(player), name));
                },
                scheduler);
    }

    private static String locationHint(Position at) {
        return at.world().name() + " " + at.blockX() + ", " + at.blockY() + ", " + at.blockZ();
    }

    private void applyActions(NpcName name, List<String> lines) {
        services.clearActions().clear(GUI_ACTOR, name);
        for (String line : lines) {
            NpcActionLines.parse(line).ifPresent(action -> services.addAction().add(GUI_ACTOR, name, action));
        }
    }

    private void applyDisplayName(NpcName name, String raw) {
        services.displayName().setDisplayName(GUI_ACTOR, name, raw);
    }

    private void setGlowColor(NpcName name, String color) {
        boolean glowing = current(name).map(Npc::glowing).orElse(false);
        services.glow().setGlowing(GUI_ACTOR, name, glowing, color);
    }

    private Optional<Npc> current(NpcName name) {
        return repository.find(name);
    }

    private EntityType currentType(NpcName name) {
        String type = current(name).map(Npc::entityType).orElse(Npc.DEFAULT_ENTITY_TYPE);
        try {
            return EntityType.valueOf(type.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException unknown) {
            return EntityType.PLAYER;
        }
    }

    private String currentPose(NpcName name) {
        return current(name).map(Npc::pose).orElse(Npc.DEFAULT_POSE);
    }

    private String currentGlowColorRaw(NpcName name) {
        return current(name).map(Npc::glowColor).filter(Objects::nonNull).orElse("");
    }

    private boolean stateValue(NpcName name, SetNpcState.Flag flag) {
        return current(name)
                .map(npc -> switch (flag) {
                    case ON_FIRE -> npc.onFire();
                    case INVISIBLE -> npc.invisible();
                    case SILENT -> npc.silent();
                })
                .orElse(false);
    }

    private List<String> currentActionLines(NpcName name) {
        List<ClickAction> actions = current(name).map(Npc::actions).orElse(List.of());
        return new ArrayList<>(NpcActionLines.render(actions));
    }

    private String skinSummary(NpcName name) {
        Optional<Npc> npc = current(name);
        if (npc.isEmpty() || npc.get().skin() == null) {
            return none();
        }
        NpcSkin skin = Objects.requireNonNull(npc.get().skin());
        return skin.slim() ? "slim" : "classic";
    }

    private String onOff(Player viewer, boolean on) {
        return messages.resolve(
                BukkitRefs.toRef(viewer),
                on ? NpcMessageKey.NPC_GUI_VALUE_ON : NpcMessageKey.NPC_GUI_VALUE_OFF,
                Map.of());
    }

    private String none() {
        return messages.resolve(GUI_ACTOR, NpcMessageKey.NPC_GUI_VALUE_NONE, Map.of());
    }

    private String defaultWord(Player viewer) {
        return messages.resolve(BukkitRefs.toRef(viewer), NpcMessageKey.NPC_GUI_VALUE_DEFAULT, Map.of());
    }

    private static PlayerRef ref(Player player) {
        return BukkitRefs.toRef(player);
    }

    private static List<EntityType> renderableTypes() {
        List<EntityType> types = new ArrayList<>();
        types.add(EntityType.PLAYER);
        for (EntityType type : EntityType.values()) {
            if (type == EntityType.PLAYER) {
                continue;
            }
            if (isRenderable(type)) {
                types.add(type);
            }
        }
        return types;
    }

    private static boolean isRenderable(EntityType type) {
        if (type == EntityType.INTERACTION
                || type == EntityType.BLOCK_DISPLAY
                || type == EntityType.ITEM_DISPLAY
                || type == EntityType.TEXT_DISPLAY) {
            return true;
        }
        Class<?> entityClass = type.getEntityClass();
        return entityClass != null && org.bukkit.entity.LivingEntity.class.isAssignableFrom(entityClass);
    }

    private static final List<String> POSES =
            List.of("STANDING", "SLEEPING", "SWIMMING", "GLIDING", "CROUCHING", "SPIN_ATTACK", "SITTING");

    private static final int NO_GLOW_OVERRIDE = 0;
    private static final int OPAQUE_ALPHA = 0xFF000000;
    private static final int RGB_MASK = 0xFFFFFF;

    private static final PlayerRef GUI_ACTOR = new PlayerRef(new UUID(0L, 0L), "npc-gui");
}
