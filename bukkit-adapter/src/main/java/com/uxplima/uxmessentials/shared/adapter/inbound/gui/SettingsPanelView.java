package com.uxplima.uxmessentials.shared.adapter.inbound.gui;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Function;

import org.bukkit.entity.Player;

import com.uxplima.uxmessentials.shared.adapter.outbound.BukkitRefs;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.message.GuiMessageKey;
import com.uxplima.uxmessentials.shared.domain.message.MessageKey;
import com.uxplima.uxmlib.menu.EditorSpec;
import com.uxplima.uxmlib.menu.EntityEditorLayout;
import com.uxplima.uxmlib.menu.Menus;
import com.uxplima.uxmlib.menu.property.EditableProperty;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
public final class SettingsPanelView {

    private static final String NO_SHARED_LORE = "";

    private final GuiText guiText;
    private final Menus menus;
    private final EntityEditorLayout layout;
    private final Function<PlayerRef, List<EditableProperty>> properties;
    private final EditorSpec spec;
    private final @Nullable EditorSpec hubSpec;
    private final @Nullable HubTrail trail;
    private final @Nullable String hubEntry;

    private SettingsPanelView(Builder builder) {
        this.guiText = Objects.requireNonNull(builder.guiText, "guiText");
        MessageKey title = Objects.requireNonNull(builder.title, "title");
        this.menus = Objects.requireNonNull(builder.menus, "menus");
        this.layout = Objects.requireNonNull(builder.layout, "layout");
        this.properties = Objects.requireNonNull(builder.properties, "properties");
        this.trail = builder.trail;
        this.hubEntry = builder.hubEntry;
        this.spec = base(title).withoutBack().build();
        HubTrail hub = builder.trail;
        this.hubSpec = hub == null
                ? null
                : base(title)
                        .backName(GuiMessageKey.HUB_BACK.key())
                        .onBack(hub::back)
                        .build();
    }

    private EditorSpec.Builder base(MessageKey title) {
        return EditorSpec.builder()
                .layout(layout)
                .title((viewer, subject) -> guiText.text(BukkitRefs.toRef(viewer), title))
                .valueLore(NO_SHARED_LORE)
                .properties(subject -> settingsFor((PlayerRef) Objects.requireNonNull(subject, "subject")));
    }

    public static Builder builder() {
        return new Builder();
    }

    public void open(Player player, PlayerRef viewer) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(viewer, "viewer");
        menus.openEditor(player, fromHub(player) && hubSpec != null ? hubSpec : spec, viewer);
    }

    private boolean fromHub(Player player) {
        return trail != null && hubEntry != null && trail.cameFrom(player.getUniqueId(), hubEntry);
    }

    public Optional<EditableProperty> settingAt(int slot, PlayerRef viewer) {
        Objects.requireNonNull(viewer, "viewer");
        List<EditableProperty> props = settingsFor(viewer);
        int index = layout.propertySlots().indexOf(slot);
        return index >= 0 && index < props.size() ? Optional.of(props.get(index)) : Optional.empty();
    }

    private List<EditableProperty> settingsFor(PlayerRef viewer) {
        return DescribedSetting.all(guiText, properties.apply(viewer));
    }

    @NullMarked
    public static final class Builder {
        private @Nullable GuiText guiText;
        private @Nullable Menus menus;
        private @Nullable EntityEditorLayout layout;
        private @Nullable MessageKey title;
        private @Nullable Function<PlayerRef, List<EditableProperty>> properties;
        private @Nullable HubTrail trail;
        private @Nullable String hubEntry;

        private Builder() {}

        public Builder guiText(GuiText guiText) {
            this.guiText = Objects.requireNonNull(guiText, "guiText");
            return this;
        }

        public Builder menus(Menus menus) {
            this.menus = Objects.requireNonNull(menus, "menus");
            return this;
        }

        public Builder layout(EntityEditorLayout layout) {
            this.layout = Objects.requireNonNull(layout, "layout");
            return this;
        }

        public Builder title(MessageKey title) {
            this.title = Objects.requireNonNull(title, "title");
            return this;
        }

        public Builder settings(Function<PlayerRef, List<EditableProperty>> settings) {
            this.properties = Objects.requireNonNull(settings, "settings");
            return this;
        }

        public Builder hubEntry(HubTrail trail, String entryId) {
            this.trail = Objects.requireNonNull(trail, "trail");
            this.hubEntry = Objects.requireNonNull(entryId, "entryId");
            return this;
        }

        public SettingsPanelView build() {
            return new SettingsPanelView(this);
        }
    }
}
