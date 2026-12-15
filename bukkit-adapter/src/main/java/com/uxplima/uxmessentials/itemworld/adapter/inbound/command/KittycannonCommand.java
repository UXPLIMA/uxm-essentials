package com.uxplima.uxmessentials.itemworld.adapter.inbound.command;

import org.bukkit.Location;
import org.bukkit.entity.Cat;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;

import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.tree.LiteralCommandNode;
import com.uxplima.uxmessentials.itemworld.adapter.ItemworldServices;
import com.uxplima.uxmessentials.itemworld.domain.ItemworldMessageKey;
import com.uxplima.uxmessentials.itemworld.domain.SubFeatureGroup;
import com.uxplima.uxmessentials.shared.adapter.inbound.command.CommandRegistration;
import com.uxplima.uxmessentials.shared.application.permission.ItemworldPermissions;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmlib.command.Gate;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class KittycannonCommand extends ItemworldCommandSupport implements CommandRegistration {

    private static final String PERMISSION = ItemworldPermissions.KITTYCANNON_USE;
    private static final double SPEED = 1.5F;
    private static final float COSMETIC_YIELD = 0.0F;

    public KittycannonCommand(ItemworldServices services) {
        super(services, "kittycannon", SubFeatureGroup.ADMIN_FUN, "Launch an exploding cat.");
    }

    @Override
    public LiteralCommandNode<CommandSourceStack> build() {
        return Commands.literal(literal())
                .requires(Gate.permission(PERMISSION))
                .executes(this::run)
                .build();
    }

    @Override
    public String description() {
        return describe();
    }

    private int run(CommandContext<CommandSourceStack> ctx) {
        if (!enabled(ctx)) {
            return Command.SINGLE_SUCCESS;
        }
        Player player = player(ctx);
        if (player == null) {
            return Command.SINGLE_SUCCESS;
        }
        PlayerRef actor = ref(player);
        services.kernel().scheduler().onEntity(actor, () -> {
            Location eye = player.getEyeLocation();
            if (player.getWorld().spawnEntity(eye, EntityType.CAT) instanceof Cat cat) {
                cat.setVelocity(eye.getDirection().multiply(SPEED));
            }
            player.getWorld().createExplosion(eye, COSMETIC_YIELD, false, false);
            reply(ctx, ItemworldMessageKey.KITTYCANNON_FIRED);
            services.audit().firedKittycannon(actor);
        });
        return Command.SINGLE_SUCCESS;
    }
}
