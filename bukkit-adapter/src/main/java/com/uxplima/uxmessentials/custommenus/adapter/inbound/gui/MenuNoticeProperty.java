package com.uxplima.uxmessentials.custommenus.adapter.inbound.gui;

import java.util.Objects;
import java.util.function.Consumer;

import org.bukkit.Material;
import org.bukkit.entity.Player;

import com.uxplima.uxmlib.menu.property.EditableProperty;
import com.uxplima.uxmlib.menu.property.PropertyClick;
import org.jspecify.annotations.NullMarked;

@NullMarked
final class MenuNoticeProperty implements EditableProperty {

    private final EditableProperty delegate;
    private final Consumer<Player> notice;

    MenuNoticeProperty(EditableProperty delegate, Consumer<Player> notice) {
        this.delegate = Objects.requireNonNull(delegate, "delegate");
        this.notice = Objects.requireNonNull(notice, "notice");
    }

    @Override
    public String label() {
        return delegate.label();
    }

    @Override
    public Material icon() {
        return delegate.icon();
    }

    @Override
    public String valueLore(Player viewer) {
        Objects.requireNonNull(viewer, "viewer");
        return delegate.valueLore(viewer);
    }

    @Override
    public void onClick(PropertyClick click) {
        Objects.requireNonNull(click, "click");
        Runnable reopen = click.reopen();
        delegate.onClick(new PropertyClick(
                click.viewer(),
                click.rightClick(),
                click.shiftClick(),
                () -> {
                    notice.accept(click.viewer());
                    reopen.run();
                },
                click.opener(),
                click.confirmOpener()));
    }
}
