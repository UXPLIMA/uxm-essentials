package com.uxplima.uxmessentials.persistence.skin;

import static com.uxplima.uxmessentials.persistence.jooq.tables.PlayerSkins.PLAYER_SKINS;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import com.uxplima.uxmessentials.persistence.jooq.tables.records.PlayerSkinsRecord;
import com.uxplima.uxmessentials.persistence.runtime.JooqRepository;
import com.uxplima.uxmessentials.skin.application.port.SkinRepository;
import com.uxplima.uxmessentials.skin.domain.PlayerSkin;
import org.jooq.DSLContext;

public final class JooqSkinRepository extends JooqRepository implements SkinRepository {

    public JooqSkinRepository(DSLContext dsl) {
        super(dsl);
    }

    @Override
    public Optional<PlayerSkin> find(UUID player) {
        Objects.requireNonNull(player, "player");
        return read(dsl -> dsl.selectFrom(PLAYER_SKINS)
                .where(PLAYER_SKINS.PLAYER_UUID.eq(player.toString()))
                .fetchOptional()
                .map(SkinRows::toSkin));
    }

    @Override
    public void save(PlayerSkin skin) {
        Objects.requireNonNull(skin, "skin");
        write(dsl -> {
            dsl.deleteFrom(PLAYER_SKINS)
                    .where(PLAYER_SKINS.PLAYER_UUID.eq(skin.owner().uuid().toString()))
                    .execute();
            PlayerSkinsRecord record = dsl.newRecord(PLAYER_SKINS);
            SkinRows.apply(record, skin);
            dsl.insertInto(PLAYER_SKINS).set(record).execute();
            return null;
        });
    }

    @Override
    public void delete(UUID player) {
        Objects.requireNonNull(player, "player");
        write(dsl -> dsl.deleteFrom(PLAYER_SKINS)
                .where(PLAYER_SKINS.PLAYER_UUID.eq(player.toString()))
                .execute());
    }
}
