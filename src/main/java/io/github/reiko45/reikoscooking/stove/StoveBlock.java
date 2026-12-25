package io.github.reiko45.reikoscooking.stove;

import com.mojang.serialization.MapCodec;
import io.github.reiko45.reikoscooking.bakeware.PanContents;
import io.github.reiko45.reikoscooking.cooking.CookingTool;
import io.github.reiko45.reikoscooking.cooking.ToolPlacing;
import io.github.reiko45.reikoscooking.registry.ModRegistries;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringUtil;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;

/**
 * A cast iron stove. Right-click with fuel to fill the firebox and with an empty hand to light it or put it out.
 * Pans set down on top cook while it's lit. A filled baking dish goes in the oven, and comes out again when its door
 * is right-clicked with an empty hand.
 */
public class StoveBlock extends BaseEntityBlock {
    public static final MapCodec<StoveBlock> CODEC = simpleCodec(StoveBlock::new);
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final BooleanProperty LIT = BlockStateProperties.LIT;

    public StoveBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(LIT, false));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, LIT);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new StoveBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? null : createTickerHelper(type, ModRegistries.STOVE_BLOCK_ENTITY.get(), StoveBlockEntity::serverTick);
    }

    static void setLit(Level level, BlockPos pos, BlockState state, boolean lit) {
        level.setBlock(pos, state.setValue(LIT, lit), Block.UPDATE_ALL);
        level.playSound(null, pos, lit ? SoundEvents.FLINTANDSTEEL_USE : SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS,
                lit ? 0.8F : 0.3F, 1.0F);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        if (stack.isEmpty() || !(level.getBlockEntity(pos) instanceof StoveBlockEntity stove)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION; // see useWithoutItem
        }
        PanContents contents = stack.get(ModRegistries.PAN_CONTENTS);
        if (contents != null && hit.getDirection() != Direction.UP && contents.isBakeable(CookingTool.of(stack).orElse(CookingTool.BAKEWARE), level)
                && !player.getCooldowns().isOnCooldown(stack.getItem())) {
            if (!level.isClientSide()) {
                putInOven(stack, state, level, pos, player, stove);
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide());
        }
        if (ToolPlacing.isPlaceable(stack) || stack.getBurnTime(null) <= 0) {
            return ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION; // so pans can be set down on it
        }
        if (!level.isClientSide()) {
            ItemStack container = stack.getCraftingRemainingItem();
            if (stove.addFuel(stack)) {
                stack.consume(1, player);
                if (!container.isEmpty() && !player.hasInfiniteMaterials()) {
                    player.getInventory().placeItemBackInInventory(container);
                }
                level.playSound(null, pos, SoundEvents.WOOD_PLACE, SoundSource.BLOCKS, 0.6F, 0.8F);
                player.displayClientMessage(Component.translatable("block.reikoscooking.kitchen_stove.fuel",
                        StringUtil.formatTickDuration(stove.fuel(), level.tickRateManager().tickrate())), true);
            } else {
                player.displayClientMessage(Component.translatable("block.reikoscooking.kitchen_stove.full"), true);
            }
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide());
    }

    private static void putInOven(ItemStack pan, BlockState state, Level level, BlockPos pos, Player player, StoveBlockEntity stove) {
        if (!stove.pan().isEmpty()) {
            player.displayClientMessage(Component.translatable("block.reikoscooking.kitchen_stove.oven_full"), true);
            return;
        }
        stove.putPan(pan);
        pan.consume(1, player);
        level.playSound(null, pos, SoundEvents.IRON_DOOR_CLOSE, SoundSource.BLOCKS, 0.4F, 1.3F);
        if (!state.getValue(LIT)) {
            player.displayClientMessage(Component.translatable("block.reikoscooking.kitchen_stove.oven_cold"), true);
        }
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level.getBlockEntity(pos) instanceof StoveBlockEntity stove && !level.isClientSide()) {
            if (!stove.pan().isEmpty() && hit.getDirection() == state.getValue(FACING)) {
                if (stove.baked() < PanContents.BAKE_TICKS) {
                    player.displayClientMessage(Component.translatable("block.reikoscooking.kitchen_stove.oven_not_done"), true);
                }
                ToolPlacing.pickUp(player, stove.takePan());
                level.playSound(null, pos, SoundEvents.IRON_DOOR_OPEN, SoundSource.BLOCKS, 0.4F, 1.3F);
            } else if (stove.fuel() > 0) {
                setLit(level, pos, state, !state.getValue(LIT));
            } else {
                player.displayClientMessage(Component.translatable("block.reikoscooking.kitchen_stove.no_fuel"), true);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    /** The baking dish falls out when the stove goes. */
    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof StoveBlockEntity stove) {
            Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), stove.takePan());
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (!state.getValue(LIT)) {
            return;
        }
        if (level.getBlockEntity(pos) instanceof StoveBlockEntity stove && stove.baked() >= PanContents.BAKE_TICKS) {
            // Out of the oven door: steam when the dish is done, black smoke when it's burnt.
            Direction front = state.getValue(FACING);
            level.addParticle(stove.baked() >= PanContents.BURN_TICKS ? ParticleTypes.SMOKE : ParticleTypes.WHITE_SMOKE,
                    pos.getX() + 0.5 + front.getStepX() * 0.55 + front.getStepZ() * (random.nextDouble() - 0.5) * 0.5, pos.getY() + 0.7,
                    pos.getZ() + 0.5 + front.getStepZ() * 0.55 + front.getStepX() * (random.nextDouble() - 0.5) * 0.5, 0.0, 0.03, 0.0);
        }
        if (random.nextInt(10) == 0) {
            level.playLocalSound(pos, SoundEvents.FURNACE_FIRE_CRACKLE, SoundSource.BLOCKS, 0.7F, 1.0F, false);
        }
        if (random.nextInt(4) == 0) {
            Direction front = state.getValue(FACING);
            double along = (random.nextDouble() - 0.5) * 0.4;
            level.addParticle(ParticleTypes.SMALL_FLAME, pos.getX() + 0.5 + front.getStepX() * 0.5 + front.getStepZ() * along,
                    pos.getY() + 0.2 + random.nextDouble() * 0.06, pos.getZ() + 0.5 + front.getStepZ() * 0.5 + front.getStepX() * along,
                    0.0, 0.0, 0.0);
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("block.reikoscooking.kitchen_stove.hint").withStyle(ChatFormatting.GRAY));
    }
}
