package com.uxplima.uxmessentials.rest;

import io.papermc.paper.plugin.loader.PluginClasspathBuilder;
import io.papermc.paper.plugin.loader.PluginLoader;
import io.papermc.paper.plugin.loader.library.impl.MavenLibraryResolver;

import org.eclipse.aether.artifact.DefaultArtifact;
import org.eclipse.aether.graph.Dependency;
import org.eclipse.aether.repository.RemoteRepository;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class UxmRestLoader implements PluginLoader {

    public static final String GSON = "com.google.code.gson:gson:2.11.0";

    public static final String CONFIGURATE_HOCON = "org.spongepowered:configurate-hocon:4.1.2";

    @Override
    public void classloader(PluginClasspathBuilder classpath) {
        MavenLibraryResolver resolver = new MavenLibraryResolver();
        resolver.addRepository(new RemoteRepository.Builder(
                        "paper-central", "default", MavenLibraryResolver.MAVEN_CENTRAL_DEFAULT_MIRROR)
                .build());
        resolver.addDependency(new Dependency(new DefaultArtifact(GSON), null));
        resolver.addDependency(new Dependency(new DefaultArtifact(CONFIGURATE_HOCON), null));
        classpath.addLibrary(resolver);
    }
}
