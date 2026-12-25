package io.github.reiko45.reikoscooking.cooking;

import io.github.reiko45.reikoscooking.registry.ModTags;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/** What pans cook over. */
public final class Heat {
    private Heat() {
    }

    /** Whether something hot is right below {@code pos}. */
    public static boolean isUnder(Level level, BlockPos pos) {
        BlockState below = level.getBlockState(pos.below());
        return below.is(ModTags.HEAT_SOURCES) && below.getOptionalValue(BlockStateProperties.LIT).orElse(true);
    }
}
