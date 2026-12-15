package com.uxplima.uxmessentials.migration;

import com.uxplima.uxmessentials.migration.convert.map.ImportedAccount;
import org.jspecify.annotations.NullMarked;

@NullMarked
public interface AccountNames {

    boolean record(ImportedAccount account);

    boolean holds(ImportedAccount account);
}
