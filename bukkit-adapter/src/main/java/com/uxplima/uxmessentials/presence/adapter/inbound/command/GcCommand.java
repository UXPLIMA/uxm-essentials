package com.uxplima.uxmessentials.presence.adapter.inbound.command;

import java.lang.management.ManagementFactory;
import java.util.List;
import java.util.Map;

import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.command.CommandSender;

import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.tree.LiteralCommandNode;
import com.uxplima.uxmessentials.presence.adapter.PresenceServices;
import com.uxplima.uxmessentials.presence.domain.PresenceMessageKey;
import com.uxplima.uxmessentials.shared.adapter.inbound.command.CommandRegistration;
import com.uxplima.uxmessentials.shared.application.permission.SocialPermissions;
import com.uxplima.uxmessentials.shared.application.port.Messages;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmlib.command.Gate;
import com.uxplima.uxmlib.command.Sender;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class GcCommand extends PresenceCommandSupport implements CommandRegistration {

    private static final String PERMISSION = SocialPermissions.GC_USE;
    private static final long BYTES_PER_MIB = 1024L * 1024L;
    private static final double MAX_TPS = 20.0;

    public GcCommand(PresenceServices services, Messages messages, Scheduler scheduler) {
        super(services, messages, scheduler);
    }

    @Override
    public LiteralCommandNode<CommandSourceStack> build() {
        return Commands.literal("gc")
                .requires(Gate.permission(PERMISSION))
                .executes(this::show)
                .build();
    }

    @Override
    public List<String> aliases() {
        return List.of("lag", "tps", "mem");
    }

    @Override
    public String description() {
        return "Show server health: TPS, uptime and memory.";
    }

    private int show(CommandContext<CommandSourceStack> ctx) {
        CommandSender sender = Sender.audience(ctx.getSource());
        scheduler.onGlobal(() -> {
            Map<String, String> health = health();
            replyOnSenderThread(sender, () -> feedback.send(sender, PresenceMessageKey.GC_RESULT, health));
        });
        return Command.SINGLE_SUCCESS;
    }

    private static Map<String, String> health() {
        Runtime runtime = Runtime.getRuntime();
        long maxMib = runtime.maxMemory() / BYTES_PER_MIB;
        long usedMib = (runtime.totalMemory() - runtime.freeMemory()) / BYTES_PER_MIB;
        long freeMib = maxMib - usedMib;
        long uptimeSeconds = ManagementFactory.getRuntimeMXBean().getUptime() / 1000L;
        WorldTotals totals = worldTotals();
        return Map.ofEntries(
                Map.entry("tps1m", oneDecimal(Math.min(Bukkit.getServer().getTPS()[0], MAX_TPS))),
                Map.entry("memUsed", String.valueOf(usedMib)),
                Map.entry("memFree", String.valueOf(freeMib)),
                Map.entry("memMax", String.valueOf(maxMib)),
                Map.entry("chunks", String.valueOf(totals.chunks())),
                Map.entry("entities", String.valueOf(totals.entities())),
                Map.entry("hours", String.valueOf(uptimeSeconds / 3600L)),
                Map.entry("minutes", String.valueOf((uptimeSeconds % 3600L) / 60L)),
                Map.entry("seconds", String.valueOf(uptimeSeconds % 60L)));
    }

    private static String oneDecimal(double value) {
        long tenths = Math.round(value * 10.0);
        return (tenths / 10L) + "." + (tenths % 10L);
    }

    private static WorldTotals worldTotals() {
        long chunks = 0L;
        long entities = 0L;
        for (World world : Bukkit.getWorlds()) {
            chunks += world.getLoadedChunks().length;
            entities += world.getEntities().size();
        }
        return new WorldTotals(chunks, entities);
    }

    private record WorldTotals(long chunks, long entities) {}
}
