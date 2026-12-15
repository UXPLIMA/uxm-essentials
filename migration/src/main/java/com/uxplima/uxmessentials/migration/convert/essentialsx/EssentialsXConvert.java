package com.uxplima.uxmessentials.migration.convert.essentialsx;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Objects;

import com.uxplima.uxmessentials.migration.ImportOptions;
import com.uxplima.uxmessentials.migration.ImportPlan;
import com.uxplima.uxmessentials.migration.convert.Convert;
import com.uxplima.uxmessentials.migration.convert.SourceDescriptor;
import com.uxplima.uxmessentials.migration.convert.SourceId;
import com.uxplima.uxmessentials.migration.convert.essentialsx.map.JailMuteMapper;
import com.uxplima.uxmessentials.migration.convert.essentialsx.map.KitMapper;
import com.uxplima.uxmessentials.migration.convert.essentialsx.map.UserdataMapper;
import com.uxplima.uxmessentials.migration.convert.essentialsx.map.WarpMapper;
import com.uxplima.uxmessentials.migration.convert.essentialsx.map.WorldNameResolver;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class EssentialsXConvert implements Convert {

    private static final SourceId ID = SourceId.of("essentialsx");

    private final UserdataMapper userMapper;
    private final WarpMapper warpMapper;
    private final KitMapper kitMapper;
    private final JailMuteMapper jailMuteMapper;
    private final Logger log;

    public EssentialsXConvert(WorldNameResolver worlds, Logger log) {
        Objects.requireNonNull(worlds, "worlds");
        this.log = Objects.requireNonNull(log, "log");
        this.userMapper = new UserdataMapper(worlds);
        this.warpMapper = new WarpMapper(worlds);
        this.kitMapper = new KitMapper(log);
        this.jailMuteMapper = new JailMuteMapper();
    }

    @Override
    public SourceId id() {
        return ID;
    }

    @Override
    public SourceDescriptor describe() {
        return new SourceDescriptor(
                ID,
                "EssentialsX",
                "plugins/Essentials with userdata/, warps/, kits.yml",
                List.of("homes", "balance", "mail", "warps", "kits", "moderation"));
    }

    @Override
    public boolean detect(Path sourcePath) {
        Objects.requireNonNull(sourcePath, "sourcePath");
        return Files.isDirectory(sourcePath.resolve("userdata"))
                || Files.isDirectory(sourcePath.resolve("warps"))
                || Files.isRegularFile(sourcePath.resolve("kits.yml"));
    }

    @Override
    public ImportPlan plan(ImportOptions options) {
        Objects.requireNonNull(options, "options");
        return new EssentialsXPlan(options.sourcePath(), userMapper, warpMapper, kitMapper, jailMuteMapper, log);
    }
}
