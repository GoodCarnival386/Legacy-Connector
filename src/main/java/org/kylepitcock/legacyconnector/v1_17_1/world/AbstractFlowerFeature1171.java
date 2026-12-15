package org.kylepitcock.legacyconnector.v1_17_1.world;

import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration;
import org.kylepitcock.legacyconnector.v1_18_2.migrate.Random1182;

import java.util.Random;

/** 1.17's {@code AbstractFlowerFeature}: a mod's flower feature names the flower, how many and where; placing them is 1.17's loop. Stand-in of stage A2. */
public abstract class AbstractFlowerFeature1171<U extends FeatureConfiguration> extends Feature<U> {
    public AbstractFlowerFeature1171(Codec<U> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<U> context) {
        Random random = Random1182.random(context.random());
        BlockPos origin = context.origin();
        WorldGenLevel level = context.level();
        U config = context.config();
        BlockState state = getRandomFlower(random, origin, config);
        int placed = 0;
        for (int i = 0; i < getCount(config); i++) {
            BlockPos pos = getPos(random, origin, config);
            if (level.isEmptyBlock(pos) && state.canSurvive(level, pos) && isValid(level, pos, config)) {
                level.setBlock(pos, state, 2);
                placed++;
            }
        }
        return placed > 0;
    }

    public abstract boolean isValid(LevelAccessor level, BlockPos pos, U config);

    public abstract int getCount(U config);

    public abstract BlockPos getPos(Random random, BlockPos pos, U config);

    public abstract BlockState getRandomFlower(Random random, BlockPos pos, U config);
}
