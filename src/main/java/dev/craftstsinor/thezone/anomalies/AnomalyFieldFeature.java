package dev.craftstsinor.thezone.anomalies;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.craftstsinor.thezone.config.ZoneConfig;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;

/**
 * World generation: a small field of anomalies of one kind on the surface. Which kinds and how many come from
 * the feature JSON ({@code data/the_zone/worldgen/feature/anomaly_field.json}); how often from the placed feature.
 * Switched off by {@code anomalies.generate} in the config.
 */
public record AnomalyFieldFeature(List<Entry> anomalies, int minCount, int maxCount, int spread) implements Feature {
    public record Entry(Identifier block, int weight) {
        public static final Codec<Entry> CODEC = RecordCodecBuilder.create(i -> i.group(
                Identifier.CODEC.fieldOf("block").forGetter(Entry::block),
                Codec.intRange(1, 1000).optionalFieldOf("weight", 1).forGetter(Entry::weight)).apply(i, Entry::new));
    }

    public static final MapCodec<AnomalyFieldFeature> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            Entry.CODEC.listOf().fieldOf("anomalies").forGetter(AnomalyFieldFeature::anomalies),
            Codec.intRange(1, 16).optionalFieldOf("min_count", 1).forGetter(AnomalyFieldFeature::minCount),
            Codec.intRange(1, 16).optionalFieldOf("max_count", 3).forGetter(AnomalyFieldFeature::maxCount),
            Codec.intRange(0, 12).optionalFieldOf("spread", 5).forGetter(AnomalyFieldFeature::spread)
    ).apply(i, AnomalyFieldFeature::new));

    @Override
    public MapCodec<? extends Feature> codec() {
        return CODEC;
    }

    @Override
    public boolean place(WorldGenLevel level, ChunkGenerator generator, RandomSource random, BlockPos origin) {
        if (!ZoneConfig.ANOMALIES_ENABLED.get() || !ZoneConfig.ANOMALIES_GENERATE.get()) {
            return false;
        }
        Block block = pick(random);
        if (block == null) {
            return false;
        }
        int count = minCount + (maxCount > minCount ? random.nextInt(maxCount - minCount + 1) : 0);
        boolean placed = false;
        for (int n = 0; n < count; n++) {
            int dx = spread > 0 ? random.nextInt(spread * 2 + 1) - spread : 0;
            int dz = spread > 0 ? random.nextInt(spread * 2 + 1) - spread : 0;
            BlockPos column = origin.offset(dx, 0, dz);
            BlockPos pos = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, column);
            if (canPlace(level, pos)) {
                level.setBlock(pos, block.defaultBlockState(), Block.UPDATE_CLIENTS);
                placed = true;
            }
        }
        return placed;
    }

    /** Open air with solid, dry ground below. */
    public static boolean canPlace(WorldGenLevel level, BlockPos pos) {
        BlockState at = level.getBlockState(pos);
        BlockPos below = pos.below();
        BlockState ground = level.getBlockState(below);
        return at.isAir() && at.getFluidState().isEmpty() && ground.isFaceSturdy(level, below, Direction.UP)
                && ground.getFluidState().isEmpty() && !(ground.getBlock() instanceof AnomalyBlock);
    }

    private Block pick(RandomSource random) {
        int total = anomalies.stream().mapToInt(Entry::weight).sum();
        if (total <= 0) {
            return null;
        }
        int roll = random.nextInt(total);
        for (Entry e : anomalies) {
            roll -= e.weight();
            if (roll < 0) {
                return BuiltInRegistries.BLOCK.getOptional(e.block()).filter(b -> b instanceof AnomalyBlock).orElse(null);
            }
        }
        return null;
    }
}
