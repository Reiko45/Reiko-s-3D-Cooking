package io.github.reiko45.reikoscooking.handtool;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.reiko45.reikoscooking.cooking.CookingTool;
import io.github.reiko45.reikoscooking.cooking.VesselBlock;
import io.github.reiko45.reikoscooking.registry.ModRegistries;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A mixing bowl, juicer, mortar or rolling pin set down in the world. With every ingredient in, each right-click with
 * an empty hand is one stroke of the spoon, squeeze, grind or roll, until the dish is done.
 */
public class HandToolBlock extends VesselBlock {
    public static final MapCodec<HandToolBlock> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            CookingTool.CODEC.fieldOf("tool").forGetter(HandToolBlock::kind), propertiesCodec()).apply(instance, HandToolBlock::new));
    private static final VoxelShape MIXING_BOWL = Block.box(2.5, 0.0, 2.5, 13.5, 5.5, 13.5);
    private static final VoxelShape JUICER = Block.box(3.0, 0.0, 3.0, 13.0, 4.0, 13.0);
    private static final VoxelShape GRINDER = Block.box(3.5, 0.0, 3.5, 12.5, 6.0, 12.5);
    private static final VoxelShape ROLLER_NORTH_SOUTH = Block.box(0.5, 0.0, 2.0, 15.5, 1.5, 14.0);
    private static final VoxelShape ROLLER_EAST_WEST = Block.box(2.0, 0.0, 0.5, 14.0, 1.5, 15.5);

    public HandToolBlock(CookingTool kind, Properties properties) {
        super(kind, properties);
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return switch (kind()) {
            case MIXING_BOWL -> MIXING_BOWL;
            case JUICER -> JUICER;
            case GRINDER -> GRINDER;
            default -> state.getValue(FACING).getAxis() == Direction.Axis.Z ? ROLLER_NORTH_SOUTH : ROLLER_EAST_WEST;
        };
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new HandToolBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? createTickerHelper(type, ModRegistries.HAND_TOOL_BLOCK_ENTITY.get(), HandToolBlockEntity::clientTick) : null;
    }

    @Override
    protected void work(BlockState state, ServerLevel level, BlockPos pos, Player player) {
        if (level.getBlockEntity(pos) instanceof HandToolBlockEntity tool && tool.stroke()) {
            level.playSound(null, pos, strokeSound(), SoundSource.BLOCKS, 0.4F, tool.isFinished() ? 1.4F : 1.0F + level.random.nextFloat() * 0.2F);
            scatter(level, pos, tool.items().get(tool.strokes() % tool.items().size()), 5.0);
        }
    }

    private SoundEvent strokeSound() {
        return switch (kind()) {
            case MIXING_BOWL -> SoundEvents.BAMBOO_WOOD_HIT;
            case JUICER -> SoundEvents.SLIME_SQUISH_SMALL;
            case GRINDER -> SoundEvents.GRAVEL_HIT;
            default -> SoundEvents.WOOL_STEP;
        };
    }
}
