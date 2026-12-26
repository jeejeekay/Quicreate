package IGoByJake.quicreate.boss.world;

import IGoByJake.quicreate.boss.core.PhasedBoss;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.AABB;

import java.util.List;
import java.util.function.BiFunction;

/** For building and testing: /quicreate arena (name) | phase 1-9. Operators only. */
public final class ArenaCommand {
    private ArenaCommand() {
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        LiteralArgumentBuilder<CommandSourceStack> arena = Commands.literal("arena");
        arena.then(builds("dredge", CrustPlan::build));
        Arenas.all().forEach((id, plan) -> arena.then(builds(id, plan::build)));
        dispatcher.register(Commands.literal("quicreate").requires(s -> s.hasPermission(2)).then(arena)
                .then(Commands.literal("phase").then(Commands.argument("number", IntegerArgumentType.integer(1, 9)).executes(c -> {
                    List<PhasedBoss> all = c.getSource().getLevel().getEntitiesOfClass(PhasedBoss.class, AABB.ofSize(c.getSource().getPosition(), 90, 60, 90));
                    int to = IntegerArgumentType.getInteger(c, "number") - 1;
                    all.forEach(b -> b.setPhase(Math.min(to, b.phases() - 1)));
                    return all.size();
                }))));
    }

    private static LiteralArgumentBuilder<CommandSourceStack> builds(String id, BiFunction<ServerLevel, BlockPos, Integer> build) {
        return Commands.literal(id).executes(c -> build.apply(c.getSource().getLevel(), BlockPos.containing(c.getSource().getPosition())));
    }
}
