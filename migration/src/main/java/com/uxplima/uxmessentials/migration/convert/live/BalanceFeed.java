package com.uxplima.uxmessentials.migration.convert.live;

import java.util.stream.Stream;

import com.uxplima.uxmessentials.migration.convert.map.ImportedUser;
import org.jspecify.annotations.NullMarked;

@NullMarked
public interface BalanceFeed {

    boolean available();

    Stream<ImportedUser> users();
}
