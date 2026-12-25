package io.github.reiko45.reikoscooking.board;

import com.mojang.serialization.MapCodec;
import io.github.reiko45.reikoscooking.cooking.PlacedToolBlock;
import io.github.reiko45.reikoscooking.cooking.SlicingRecipe;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentUtils;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A cutting board set down in the world, for slicing things and stacking dishes.
 *
 * <ul>
 *   <li>Right-click with something to lay it on the board.</li>
 *   <li>Right-click with a knife to slice what's there.</li>
 *   <li>Right-click with more ingredients to stack a dish, and with an empty hand to finish it, then to pick it up.</li>
 *   <li>Sneak and right-click with an empty hand to take the top layer back.</li>
 * </ul>
 */
public class CuttingBoardBlock extends PlacedToolBlock {
    public static final MapCodec<CuttingBoardBlock> CODEC = simpleCodec(CuttingBoardBlock::new);
    private static final VoxelShape NORTH_SOUTH = Block.box(1.0, 0.0, 3.0, 15.0, 1.0, 13.0);
    private static final VoxelShape EAST_WEST = Block.box(3.0, 0.0, 1.0, 13.0, 1.0, 15.0);

    public CuttingBoardBlock(Properties properties) {
        super(properties);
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
        return new CuttingBoardBlockEntity(pos, state);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        if (stack.isEmpty() || !(level.getBlockEntity(pos) instanceof CuttingBoardBlockEntity board)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION; // see useWithoutItem
        }
        Optional<SlicingRecipe> slicing = board.slicing().filter(recipe -> recipe.tool().test(stack));
        if (slicing.isPresent()) {
            if (level instanceof ServerLevel serverLevel) {
                ItemStack sliced = board.items().getFirst().copy();
                boolean done = board.cut(slicing.get());
                stack.hurtAndBreak(1, player, LivingEntity.getSlotForHand(hand));
                level.playSound(null, pos, SoundEvents.PUMPKIN_CARVE, SoundSource.BLOCKS, 0.5F, done ? 1.1F : 1.5F);
                serverLevel.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, sliced),
                        pos.getX() + 0.5, pos.getY() + 0.25, pos.getZ() + 0.5, 4, 0.12, 0.03, 0.12, 0.02);
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide());
        }
        if (!board.accepts(stack)) {
            return ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION; // the item does what it normally does
        }
        if (!level.isClientSide()) {
            ItemStack container = stack.getCraftingRemainingItem();
            board.add(stack);
            stack.consume(1, player);
            if (!container.isEmpty() && !player.hasInfiniteMaterials()) {
                player.getInventory().placeItemBackInInventory(container);
            }
            level.playSound(null, pos, SoundEvents.WOOL_PLACE, SoundSource.BLOCKS, 0.6F, 1.3F);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide());
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof CuttingBoardBlockEntity board)) {
            return InteractionResult.PASS;
        }
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        boolean sneaking = player.isSecondaryUseActive();
        if (!sneaking && board.finish()) {
            level.playSound(null, pos, SoundEvents.WOOL_PLACE, SoundSource.BLOCKS, 0.8F, 0.9F);
        } else if (!sneaking && board.items().size() > 1 && !board.isFinished()) {
            board.missing().ifPresent(missing -> player.displayClientMessage(
                    Component.translatable("block.reikoscooking.cutting_board.missing", names(missing)), true));
        } else {
            ItemStack taken = board.take();
            if (taken.isEmpty()) {
                player.displayClientMessage(Component.translatable("block.reikoscooking.cutting_board.empty"), true);
            } else {
                player.getInventory().placeItemBackInInventory(taken);
                level.playSound(null, pos, SoundEvents.ITEM_PICKUP, SoundSource.BLOCKS, 0.4F, 1.2F);
            }
        }
        return InteractionResult.CONSUME;
    }

    private static Component names(List<Ingredient> ingredients) {
        return ComponentUtils.formatList(ingredients.stream().filter(ingredient -> !ingredient.hasNoItems()).toList(),
                ingredient -> ingredient.getItems()[0].getHoverName());
    }
}
