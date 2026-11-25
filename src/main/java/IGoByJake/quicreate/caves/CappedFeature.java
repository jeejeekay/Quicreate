package IGoByJake.quicreate.caves;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;

/**
 * {@code quicreate:capped}: runs another feature, but any block it tries to place above {@code max_y} is skipped.
 * Used for Alex's Caves guano piles, which push their columns up through solid rock until they find air; on a
 * planet with caves close under the surface that carried them all the way up onto the ground.
 */
public class CappedFeature extends Feature<CappedFeature.Config> {

    public record Config(Holder<ConfiguredFeature<?, ?>> feature, int maxY) implements FeatureConfiguration {
        public static final Codec<Config> CODEC = RecordCodecBuilder.create(i -> i.group(
                ConfiguredFeature.CODEC.fieldOf("feature").forGetter(Config::feature),
                Codec.intRange(-2048, 2048).fieldOf("max_y").forGetter(Config::maxY)
        ).apply(i, Config::new));
    }

    public CappedFeature(Codec<Config> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<Config> ctx) {
        WorldGenLevel real = ctx.level();
        int maxY = ctx.config().maxY();
        WorldGenLevel capped = (WorldGenLevel) Proxy.newProxyInstance(WorldGenLevel.class.getClassLoader(), new Class<?>[]{WorldGenLevel.class},
                (proxy, method, args) -> {
                    if (isSetBlock(method) && ((BlockPos) args[0]).getY() > maxY) return false;
                    try {
                        return method.invoke(real, args);
                    } catch (InvocationTargetException e) {
                        throw e.getCause();
                    }
                });
        return ctx.config().feature().value().place(capped, ctx.chunkGenerator(), ctx.random(), ctx.origin());
    }

    /** setBlock(pos, state, flags) or setBlock(pos, state, flags, recursion): matched by shape, so names don't matter. */
    private static boolean isSetBlock(Method m) {
        Class<?>[] p = m.getParameterTypes();
        return m.getReturnType() == boolean.class && p.length >= 3 && p.length <= 4
                && p[0] == BlockPos.class && p[1] == BlockState.class && p[2] == int.class && (p.length == 3 || p[3] == int.class);
    }
}
