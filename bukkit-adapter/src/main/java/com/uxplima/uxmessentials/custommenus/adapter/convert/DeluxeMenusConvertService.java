package com.uxplima.uxmessentials.custommenus.adapter.convert;

import java.nio.file.Path;
import java.util.Objects;

import com.uxplima.uxmessentials.shared.application.port.Logger;

public final class DeluxeMenusConvertService extends AbstractMenuConvertService {

    private final DeluxeMenusConverter converter;

    public DeluxeMenusConvertService(Path menusDir, DeluxeMenusConverter converter, Logger log) {
        super(menusDir, log);
        this.converter = Objects.requireNonNull(converter, "converter");
    }

    @Override
    protected ConvertedMenu convertSource(String raw) {
        DeluxeMenusConverter.ConversionResult result = converter.convert(raw);
        return new ConvertedMenu(result.hocon(), result.warnings());
    }
}
