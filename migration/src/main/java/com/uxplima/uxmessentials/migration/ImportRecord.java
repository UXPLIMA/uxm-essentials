package com.uxplima.uxmessentials.migration;

import java.util.Objects;

import com.uxplima.uxmessentials.migration.convert.map.ImportedAccount;
import com.uxplima.uxmessentials.migration.convert.map.ImportedHologram;
import com.uxplima.uxmessentials.migration.convert.map.ImportedKit;
import com.uxplima.uxmessentials.migration.convert.map.ImportedModeration;
import com.uxplima.uxmessentials.migration.convert.map.ImportedPlayerWarp;
import com.uxplima.uxmessentials.migration.convert.map.ImportedUser;
import com.uxplima.uxmessentials.migration.convert.map.ImportedWarp;
import com.uxplima.uxmessentials.migration.convert.map.ImportedWorld;
import com.uxplima.uxmessentials.moderation.domain.IpBan;
import com.uxplima.uxmessentials.moderation.domain.TempbanState;
import com.uxplima.uxmessentials.moderation.domain.Warn;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import org.jspecify.annotations.NullMarked;

@NullMarked
public sealed interface ImportRecord {

    String kind();

    record AccountRecord(ImportedAccount account) implements ImportRecord {
        public AccountRecord {
            Objects.requireNonNull(account, "account");
        }

        @Override
        public String kind() {
            return "account";
        }
    }

    record UserRecord(ImportedUser user) implements ImportRecord {
        @Override
        public String kind() {
            return "user";
        }
    }

    record WarpRecord(ImportedWarp warp) implements ImportRecord {
        @Override
        public String kind() {
            return "warp";
        }
    }

    record PlayerWarpRecord(ImportedPlayerWarp warp) implements ImportRecord {
        public PlayerWarpRecord {
            Objects.requireNonNull(warp, "warp");
        }

        @Override
        public String kind() {
            return "player-warp";
        }
    }

    record KitRecord(ImportedKit kit) implements ImportRecord {
        @Override
        public String kind() {
            return "kit";
        }
    }

    record ModerationRecord(ImportedModeration moderation) implements ImportRecord {
        @Override
        public String kind() {
            return "moderation";
        }
    }

    record BanRecord(PlayerRef target, TempbanState ban) implements ImportRecord {
        public BanRecord {
            Objects.requireNonNull(target, "target");
            Objects.requireNonNull(ban, "ban");
        }

        @Override
        public String kind() {
            return "ban";
        }
    }

    record IpBanRecord(IpBan ban) implements ImportRecord {
        public IpBanRecord {
            Objects.requireNonNull(ban, "ban");
        }

        @Override
        public String kind() {
            return "ip-ban";
        }
    }

    record WarnRecord(PlayerRef target, Warn warn) implements ImportRecord {
        public WarnRecord {
            Objects.requireNonNull(target, "target");
            Objects.requireNonNull(warn, "warn");
        }

        @Override
        public String kind() {
            return "warn";
        }
    }

    record WorldRecord(ImportedWorld world) implements ImportRecord {
        public WorldRecord {
            Objects.requireNonNull(world, "world");
        }

        @Override
        public String kind() {
            return "world";
        }
    }

    record HologramRecord(ImportedHologram hologram) implements ImportRecord {
        public HologramRecord {
            Objects.requireNonNull(hologram, "hologram");
        }

        @Override
        public String kind() {
            return "hologram";
        }
    }
}
