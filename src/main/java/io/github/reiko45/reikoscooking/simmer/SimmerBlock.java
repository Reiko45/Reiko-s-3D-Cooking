package io.github.reiko45.reikoscooking.simmer;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.reiko45.reikoscooking.cooking.CookingTool;
import io.github.reiko45.reikoscooking.cooking.VesselBlock;
import io.github.reiko45.reikoscooking.registry.ModRegistries;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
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
 * A pot or a saucepan set down in the world. Over something hot it simmers, once it holds everything a dish needs.
 * Right-click with an empty hand to stir it. When it smokes, that can't wait any longer.
 */
public class SimmerBlock extends VesselBlock {
    public static final MapCodec<SimmerBlock> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            CookingTool.CODEC.fieldOf("tool").forGetter(SimmerBlock::kind), propertiesCodec()).apply(instance, SimmerBlock::new));
    /** Whether a dish in it is over heat: it bubbles and steams. */
    public static final BooleanProperty COOKING = BooleanProperty.create("cooking");
    private static final VoxelShape POT = Block.box(2.5, 0.0, 2.5, 13.5, 8.0, 13.5);
    private static final VoxelShape SAUCEPAN = Block.box(3.0, 0.0, 3.0, 13.0, 5.5, 13.0);

    public SimmerBlock(CookingTool kind, Properties properties) {
        super(kind, properties);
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
        return kind() == CookingTool.POT ? POT : SAUCEPAN;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new SimmerBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return createTickerHelper(type, ModRegistries.SIMMER_BLOCK_ENTITY.get(),
                level.isClientSide() ? SimmerBlockEntity::clientTick : SimmerBlockEntity::serverTick);
    }

    @Override
    protected void playAddSound(Level level, BlockPos pos) {
        level.playSound(null, pos, SoundEvents.GENERIC_SPLASH, SoundSource.BLOCKS, 0.15F, 1.6F);
    }

    @Override
    protected void work(BlockState state, ServerLevel level, BlockPos pos, Player player) {
        if (!(level.getBlockEntity(pos) instanceof SimmerBlockEntity pot)) {
            return;
        }
        if (!state.getValue(COOKING)) {
            tell(player, "reikoscooking.vessel.needs_heat");
            return;
        }
        float progress = pot.progress();
        tell(player, pot.isCatching() ? "reikoscooking.simmer.caught" : progress < 0.35F ? "reikoscooking.simmer.started"
                : progress < 0.75F ? "reikoscooking.simmer.halfway" : "reikoscooking.simmer.nearly_done");
        pot.stir();
        level.playSound(null, pos, SoundEvents.GENERIC_SWIM, SoundSource.BLOCKS, 0.15F, 1.5F);
    }

    /** Bubbles and steam, and smoke when it needs stirring. */
    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (!(level.getBlockEntity(pos) instanceof SimmerBlockEntity pot) || !state.getValue(COOKING) && !pot.isBurnt()) {
            return;
        }
        double top = getShape(state, level, pos, CollisionContext.empty()).max(Direction.Axis.Y);
        for (int i = pot.isCatching() ? 2 : 1; i > 0; i--) {
            level.addParticle(pot.isBurnt() || pot.isCatching() ? ParticleTypes.SMOKE : ParticleTypes.WHITE_SMOKE,
                    pos.getX() + 0.5 + (random.nextDouble() - 0.5) * 0.4, pos.getY() + top, pos.getZ() + 0.5 + (random.nextDouble() - 0.5) * 0.4,
                    0.0, 0.02, 0.0);
        }
        if (!pot.isBurnt() && random.nextInt(5) == 0) {
            level.playLocalSound(pos, SoundEvents.BUBBLE_COLUMN_UPWARDS_AMBIENT, SoundSource.BLOCKS, 0.25F, 0.9F + random.nextFloat() * 0.3F, false);
        }
    }
}
