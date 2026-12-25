package io.github.reiko45.reikoscooking.skillet;

import com.mojang.serialization.MapCodec;
import io.github.reiko45.reikoscooking.cooking.CookingTool;
import io.github.reiko45.reikoscooking.cooking.Heat;
import io.github.reiko45.reikoscooking.cooking.VesselBlock;
import io.github.reiko45.reikoscooking.cooking.VesselBlockEntity;
import io.github.reiko45.reikoscooking.registry.ModRegistries;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A skillet set down in the world. It cooks on a lit stove, or over anything else hot, once it holds everything a dish
 * needs. Right-click with an empty hand to flip it, and to take it out once both sides are done. Left too long, it burns.
 */
public class SkilletBlock extends VesselBlock {
    public static final MapCodec<SkilletBlock> CODEC = simpleCodec(SkilletBlock::new);
    /** Whether something in it is over heat: it sizzles and steams. */
    public static final BooleanProperty COOKING = BooleanProperty.create("cooking");
    private static final VoxelShape SHAPE = Block.box(2.5, 0.0, 2.5, 13.5, 3.0, 13.5);

    public SkilletBlock(Properties properties) {
        super(CookingTool.SKILLET, properties);
        registerDefaultState(defaultBlockState().setValue(COOKING, false));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(COOKING);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new SkilletBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return createTickerHelper(type, ModRegistries.SKILLET_BLOCK_ENTITY.get(),
                level.isClientSide() ? SkilletBlockEntity::clientTick : SkilletBlockEntity::serverTick);
    }

    @Override
    protected void playAddSound(Level level, BlockPos pos) {
        level.playSound(null, pos, SoundEvents.SLIME_BLOCK_PLACE, SoundSource.BLOCKS, 0.4F, 1.4F);
        if (Heat.isUnder(level, pos)) {
            level.playSound(null, pos, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.25F, 1.7F);
        }
    }

    @Override
    protected boolean isComplete(VesselBlockEntity vessel) {
        return vessel instanceof SkilletBlockEntity skillet && skillet.frying().isPresent();
    }

    @Override
    protected void work(BlockState state, ServerLevel level, BlockPos pos, Player player) {
        if (level.getBlockEntity(pos) instanceof SkilletBlockEntity skillet) {
            skillet.flip();
            skillet.frying().ifPresent(frying ->
                    player.displayClientMessage(Doneness.of(skillet.cookedAbove(), frying).description(), true));
            level.playSound(null, pos, state.getValue(COOKING) ? SoundEvents.FIRE_EXTINGUISH : SoundEvents.SLIME_BLOCK_PLACE,
                    SoundSource.BLOCKS, 0.25F, 1.7F);
        }
    }

    /** Steam and a sizzle while it cooks, and smoke once the side below is getting too dark. */
    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (!state.getValue(COOKING) || !(level.getBlockEntity(pos) instanceof SkilletBlockEntity skillet)) {
            return;
        }
        Frying frying = skillet.frying().orElse(null);
        if (frying == null) {
            return;
        }
        Doneness below = Doneness.of(skillet.cookedBelow(), frying);
        ParticleOptions particle = switch (below) {
            case BURNT -> ParticleTypes.LARGE_SMOKE;
            case DARK -> ParticleTypes.SMOKE;
            default -> ParticleTypes.WHITE_SMOKE;
        };
        for (int i = below == Doneness.BURNT ? 2 : random.nextInt(2); i > 0; i--) {
            level.addParticle(particle, pos.getX() + 0.5 + (random.nextDouble() - 0.5) * 0.45, pos.getY() + 0.2,
                    pos.getZ() + 0.5 + (random.nextDouble() - 0.5) * 0.45, 0.0, 0.02, 0.0);
        }
        if (random.nextInt(8) == 0) {
            level.playLocalSound(pos, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.06F, 1.7F + random.nextFloat() * 0.3F, false);
        }
    }
}
