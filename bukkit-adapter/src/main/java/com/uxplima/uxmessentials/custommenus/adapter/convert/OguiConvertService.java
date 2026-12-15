package com.uxplima.uxmessentials.custommenus.adapter.convert;

import java.nio.file.Path;
import java.util.Objects;

import com.uxplima.uxmessentials.shared.application.port.Logger;

public final class OguiConvertService extends AbstractMenuConvertService {

    private final OguiConverter converter;

    public OguiConvertService(Path menusDir, OguiConverter converter, Logger log) {
        super(menusDir, log);
        this.converter = Objects.requireNonNull(converter, "converter");
    }

    @Override
    protected ConvertedMenu convertSource(String raw) {
        OguiConverter.ConversionResult result = converter.convert(raw);
        return new ConvertedMenu(result.hocon(), result.warnings());
    }
}
