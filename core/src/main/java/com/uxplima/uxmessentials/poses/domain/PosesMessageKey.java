package com.uxplima.uxmessentials.poses.domain;

import com.uxplima.uxmessentials.shared.domain.message.MessageKey;

public enum PosesMessageKey implements MessageKey {
    POSES_SITTING("poses.sitting"),
    POSES_STOOD_UP("poses.stood-up"),

    POSES_CANNOT_HERE("poses.cannot-here"),

    POSES_SIT_DISABLED("poses.sit-disabled"),
    POSES_ALREADY_POSING("poses.already-posing"),
    POSES_SEAT_OCCUPIED("poses.seat-occupied"),

    POSES_NOW_LAYING("poses.now-laying"),
    POSES_NOW_BELLYFLOPPING("poses.now-bellyflopping"),
    POSES_NOW_SPINNING("poses.now-spinning"),
    POSES_POSE_DISABLED("poses.pose-disabled"),

    POSES_NOW_CRAWLING("poses.now-crawling"),
    POSES_CRAWL_STOPPED("poses.crawl-stopped"),
    POSES_CRAWL_DISABLED("poses.crawl-disabled"),

    POSES_PLAYERSIT_TARGET_REFUSES("poses.playersit-target-refuses"),
    POSES_CANNOT_SIT_ON_SELF("poses.cannot-sit-on-self"),
    POSES_PLAYERSIT_NOW_ALLOWED("poses.playersit-now-allowed"),
    POSES_PLAYERSIT_NOW_REFUSED("poses.playersit-now-refused"),

    POSES_USAGE("poses.usage"),

    POSES_REVEALED("poses.reveal.done"),
    POSES_REVEAL_NOTHING("poses.reveal.nothing"),

    POSES_GUI_TITLE("poses.gui.title"),
    POSES_GUI_VALUE_ON("poses.gui.value-on"),
    POSES_GUI_VALUE_OFF("poses.gui.value-off"),
    POSES_GUI_STATUS("poses.gui.status"),
    POSES_GUI_STATUS_LORE("poses.gui.status-lore"),
    POSES_GUI_PLAYERSIT("poses.gui.playersit"),
    POSES_GUI_PLAYERSIT_LORE("poses.gui.playersit-lore");

    private final String key;

    PosesMessageKey(String key) {
        this.key = key;
    }

    @Override
    public String key() {
        return key;
    }
}
