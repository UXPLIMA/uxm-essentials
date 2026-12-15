package com.uxplima.uxmessentials.migration.convert;

import java.nio.file.Path;

import com.uxplima.uxmessentials.migration.ImportOptions;
import com.uxplima.uxmessentials.migration.ImportPlan;
import org.jspecify.annotations.NullMarked;

@NullMarked
public interface Convert {

    SourceId id();

    SourceDescriptor describe();

    boolean detect(Path sourcePath);

    ImportPlan plan(ImportOptions options);
}
