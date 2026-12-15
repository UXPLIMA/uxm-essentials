package com.uxplima.uxmessentials.migration.convert.live;

import java.nio.file.Path;
import java.util.List;
import java.util.Objects;
import java.util.stream.Stream;

import com.uxplima.uxmessentials.migration.ImportOptions;
import com.uxplima.uxmessentials.migration.ImportPlan;
import com.uxplima.uxmessentials.migration.ImportRecord;
import com.uxplima.uxmessentials.migration.convert.Convert;
import com.uxplima.uxmessentials.migration.convert.SourceDescriptor;
import com.uxplima.uxmessentials.migration.convert.SourceId;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class LiveBalanceConvert implements Convert {

    private static final List<String> SURFACES = List.of("balance");

    private final SourceId id;
    private final String displayName;
    private final String layout;
    private final BalanceFeed feed;

    public LiveBalanceConvert(SourceId id, String displayName, String layout, BalanceFeed feed) {
        this.id = Objects.requireNonNull(id, "id");
        this.displayName = Objects.requireNonNull(displayName, "displayName");
        this.layout = Objects.requireNonNull(layout, "layout");
        this.feed = Objects.requireNonNull(feed, "feed");
    }

    @Override
    public SourceId id() {
        return id;
    }

    @Override
    public SourceDescriptor describe() {
        return new SourceDescriptor(id, displayName, layout, SURFACES);
    }

    @Override
    public boolean detect(Path sourcePath) {
        Objects.requireNonNull(sourcePath, "sourcePath");
        return feed.available();
    }

    @Override
    public ImportPlan plan(ImportOptions options) {
        Objects.requireNonNull(options, "options");
        return new LiveBalancePlan(feed);
    }

    private static final class LiveBalancePlan implements ImportPlan {

        private final BalanceFeed feed;

        private LiveBalancePlan(BalanceFeed feed) {
            this.feed = feed;
        }

        @Override
        public Stream<ImportRecord> records() {
            return feed.users().map(ImportRecord.UserRecord::new);
        }

        @Override
        public void close() {}
    }
}
