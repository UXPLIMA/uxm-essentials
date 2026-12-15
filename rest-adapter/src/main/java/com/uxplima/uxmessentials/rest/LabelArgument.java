package com.uxplima.uxmessentials.rest;

import io.papermc.paper.command.brigadier.argument.CustomArgumentType;

import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import org.jspecify.annotations.NullMarked;

@NullMarked
final class LabelArgument implements CustomArgumentType<String, String> {

    static final LabelArgument INSTANCE = new LabelArgument();

    private LabelArgument() {}

    @Override
    public String parse(StringReader reader) {
        int start = reader.getCursor();
        while (reader.canRead() && reader.peek() != ' ') {
            reader.skip();
        }
        return reader.getString().substring(start, reader.getCursor());
    }

    @Override
    public ArgumentType<String> getNativeType() {
        return StringArgumentType.word();
    }
}
