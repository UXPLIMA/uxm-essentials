package com.uxplima.uxmessentials.loader;

import java.util.List;

public final class LoaderDependencies {

    public static final String CONFIGURATE_VERSION = "4.1.2";

    private LoaderDependencies() {}

    public static List<Repository> repositories(String centralMirrorUrl) {
        return List.of(
                new Repository("paper-central", centralMirrorUrl),
                new Repository("paper-public", "https://repo.papermc.io/repository/maven-public/"));
    }

    public static String configurateHocon() {
        return "org.spongepowered:configurate-hocon:" + CONFIGURATE_VERSION;
    }

    public record Repository(String id, String url) {}
}
