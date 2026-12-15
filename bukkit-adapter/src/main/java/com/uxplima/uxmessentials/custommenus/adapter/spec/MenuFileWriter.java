package com.uxplima.uxmessentials.custommenus.adapter.spec;

import java.io.BufferedWriter;
import java.io.IOException;
import java.io.InputStream;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Objects;

import com.uxplima.uxmessentials.custommenus.adapter.inbound.command.OpenCommandSpec;
import com.uxplima.uxmessentials.shared.adapter.inbound.command.ArgumentSpec;
import com.uxplima.uxmlib.menu.spec.MenuSpec;
import com.uxplima.uxmlib.menu.spec.MenuSpecException;
import com.uxplima.uxmlib.menu.spec.MenuSpecWriter;
import org.jspecify.annotations.Nullable;
import org.spongepowered.configurate.CommentedConfigurationNode;
import org.spongepowered.configurate.ConfigurateException;
import org.spongepowered.configurate.hocon.HoconConfigurationLoader;
import org.spongepowered.configurate.serialize.SerializationException;

public final class MenuFileWriter {

    private static final String HEADER_RESOURCE = "/menus/header.txt";

    private static final String HEADER = readHeader();

    private final MenuSpecWriter menu = new MenuSpecWriter(HEADER);

    public String write(MenuSpec spec) {
        return write(spec, null);
    }

    public String write(MenuSpec spec, @Nullable OpenCommandSpec command) {
        Objects.requireNonNull(spec, "spec");
        String hocon = menu.write(spec);
        return command == null ? hocon : hocon + renderCommand(command);
    }

    private static String renderCommand(OpenCommandSpec command) {
        CommentedConfigurationNode root = CommentedConfigurationNode.root();
        try {
            CommentedConfigurationNode node = root.node("command");
            node.node("name").set(command.name());
            writeStringsIfAny(node.node("aliases"), command.aliases());
            setIfPresent(node.node("permission"), command.permission().orElse(null));
            setIfPresent(node.node("deny-message"), command.denyMessage().orElse(null));
            setIfTrue(node.node("console"), command.consoleAllowed());
            for (ArgumentSpec argument : command.arguments()) {
                writeArgument(node.node("arguments").appendListNode(), argument);
            }
            setIfPresent(node.node("usage"), command.usage().orElse(null));
        } catch (SerializationException failure) {
            throw new MenuSpecException("failed to build the open-command node", failure);
        }
        return render(root);
    }

    private static void writeArgument(CommentedConfigurationNode node, ArgumentSpec argument)
            throws SerializationException {
        node.node("name").set(argument.name());
        node.node("type").set(argTypeToken(argument.type()));
        setIfTrue(node.node("greedy"), argument.greedy());
    }

    private static String argTypeToken(ArgumentSpec.ArgType type) {
        return switch (type) {
            case STRING -> "string";
            case INT -> "int";
            case DOUBLE -> "double";
            case BOOL -> "bool";
            case MATERIAL -> "material";
            case WORLD -> "world";
            case ONLINE_PLAYER -> "online-player";
            case PLAYER -> "player";
        };
    }

    private static void writeStringsIfAny(CommentedConfigurationNode node, List<String> values)
            throws SerializationException {
        if (!values.isEmpty()) {
            node.setList(String.class, values);
        }
    }

    private static void setIfTrue(CommentedConfigurationNode node, boolean value) throws SerializationException {
        if (value) {
            node.set(true);
        }
    }

    private static void setIfPresent(CommentedConfigurationNode node, @Nullable String value)
            throws SerializationException {
        if (value != null) {
            node.set(value);
        }
    }

    private static String render(CommentedConfigurationNode root) {
        StringWriter writer = new StringWriter();
        HoconConfigurationLoader loader = HoconConfigurationLoader.builder()
                .sink(() -> new BufferedWriter(writer))
                .build();
        try {
            loader.save(root);
        } catch (ConfigurateException failure) {
            throw new MenuSpecException("failed to render the open-command block", failure);
        }
        return writer.toString();
    }

    private static String readHeader() {
        try (InputStream bundled = MenuFileWriter.class.getResourceAsStream(HEADER_RESOURCE)) {
            if (bundled == null) {
                throw new IllegalStateException(HEADER_RESOURCE + " is not in the jar");
            }
            return new String(bundled.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException failure) {
            throw new IllegalStateException("failed to read " + HEADER_RESOURCE, failure);
        }
    }
}
