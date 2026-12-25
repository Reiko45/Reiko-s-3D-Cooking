package io.github.reiko45.reikoscooking.bakeware;

import com.mojang.serialization.MapCodec;
import io.github.reiko45.reikoscooking.cooking.CookingTool;
import io.github.reiko45.reikoscooking.cooking.ToolPlacing;
import io.github.reiko45.reikoscooking.cooking.VesselBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A baking dish set down in the world. Once it holds everything a dish needs, right-clicking with an empty hand picks
 * it up as it is, to put in a stove's oven.
 */
public class BakewareBlock extends VesselBlock {
    public static final MapCodec<BakewareBlock> CODEC = simpleCodec(BakewareBlock::new);
    private static final VoxelShape NORTH_SOUTH = Block.box(1.5, 0.0, 3.5, 14.5, 3.5, 12.5);
    private static final VoxelShape EAST_WEST = Block.box(3.5, 0.0, 1.5, 12.5, 3.5, 14.5);

    public BakewareBlock(Properties properties) {
        super(CookingTool.BAKEWARE, properties);
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(FACING).getAxis() == Direction.Axis.Z ? NORTH_SOUTH : EAST_WEST;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new BakewareBlockEntity(pos, state);
    }

    @Override
    protected void work(BlockState state, ServerLevel level, BlockPos pos, Player player) {
        if (level.getBlockEntity(pos) instanceof BakewareBlockEntity pan && !pan.tool().isEmpty()) {
            ItemStack filled = pan.pickUp();
            level.removeBlock(pos, false);
            ToolPlacing.pickUp(player, filled);
            level.playSound(null, pos, SoundEvents.DECORATED_POT_PLACE, SoundSource.BLOCKS, 0.6F, 1.2F);
            tell(player, "block.reikoscooking.bakeware.to_the_oven");
        }
    }
}
