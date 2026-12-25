package io.github.reiko45.reikoscooking.board;

import com.mojang.serialization.MapCodec;
import io.github.reiko45.reikoscooking.cooking.CookingTool;
import io.github.reiko45.reikoscooking.cooking.SlicingRecipe;
import io.github.reiko45.reikoscooking.cooking.VesselBlock;
import io.github.reiko45.reikoscooking.cooking.VesselBlockEntity;
import io.github.reiko45.reikoscooking.prep.Step;
import io.github.reiko45.reikoscooking.registry.ModTags;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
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
 * A cutting board set down in the world. Right-click with a knife to slice or chop what's on it. Dishes on a sliced bun
 * are stacked instead: once every layer is on, right-click with an empty hand to put the top on.
 */
public class CuttingBoardBlock extends VesselBlock {
    public static final MapCodec<CuttingBoardBlock> CODEC = simpleCodec(CuttingBoardBlock::new);
    private static final VoxelShape NORTH_SOUTH = Block.box(1.0, 0.0, 3.0, 15.0, 1.0, 13.0);
    private static final VoxelShape EAST_WEST = Block.box(3.0, 0.0, 1.0, 13.0, 1.0, 15.0);

    public CuttingBoardBlock(Properties properties) {
        super(CookingTool.CUTTING_BOARD, properties);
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
        if (level.getBlockEntity(pos) instanceof CuttingBoardBlockEntity board && !board.items().isEmpty() && !board.isFinished()) {
            if (stack.is(ModTags.PEELERS)) {
                if (level instanceof ServerLevel serverLevel) {
                    peel(serverLevel, pos, player, hand, stack, board);
                }
                return ItemInteractionResult.sidedSuccess(level.isClientSide());
            }
            Optional<SlicingRecipe> slicing = board.slicing().filter(recipe -> recipe.tool().test(stack));
            if (slicing.isPresent() || stack.is(ModTags.KNIVES)) {
                if (level instanceof ServerLevel serverLevel) {
                    cut(serverLevel, pos, player, hand, stack, board, slicing);
                }
                return ItemInteractionResult.sidedSuccess(level.isClientSide());
            }
        }
        return super.useItemOn(stack, state, level, pos, player, hand, hit);
    }

    private static void cut(ServerLevel level, BlockPos pos, Player player, InteractionHand hand, ItemStack knife, CuttingBoardBlockEntity board,
            Optional<SlicingRecipe> slicing) {
        if (!board.isRested()) {
            return;
        }
        ItemStack under = board.items().get(board.cuts() % board.items().size());
        Step step = board.nextStep().orElse(null);
        boolean done;
        if (slicing.isPresent()) {
            done = board.slice(slicing.get());
        } else if (step == Step.PEEL) {
            player.displayClientMessage(describe(board, step), true);
            return;
        } else if (step == Step.CUT) {
            done = board.prep(step);
            if (done) {
                player.displayClientMessage(ready(board), true);
            }
        } else if (board.recipe().isPresent()) {
            done = board.chop(board.recipe().get());
        } else if (board.isPrepped()) {
            player.displayClientMessage(ready(board), true);
            return;
        } else {
            startOwn(board, player);
            return;
        }
        knife.hurtAndBreak(1, player, LivingEntity.getSlotForHand(hand));
        level.playSound(null, pos, SoundEvents.PUMPKIN_CARVE, SoundSource.BLOCKS, 0.5F, done ? 1.1F : 1.5F);
        scatter(level, pos, under, 4.0);
    }

    private static void peel(ServerLevel level, BlockPos pos, Player player, InteractionHand hand, ItemStack peeler, CuttingBoardBlockEntity board) {
        if (!board.isRested()) {
            return;
        }
        if (board.nextStep().filter(Step.PEEL::equals).isEmpty()) {
            tell(player, "block.reikoscooking.cutting_board.nothing_to_peel");
            return;
        }
        ItemStack under = board.items().getFirst();
        boolean done = board.prep(Step.PEEL);
        if (done) {
            player.displayClientMessage(board.nextStep().map(next -> describe(board, next)).orElseGet(() -> ready(board)), true);
        }
        peeler.hurtAndBreak(1, player, LivingEntity.getSlotForHand(hand));
        level.playSound(null, pos, SoundEvents.AXE_STRIP, SoundSource.BLOCKS, 0.4F, done ? 1.5F : 1.8F);
        scatter(level, pos, under, 4.0);
    }

    /** What to do to the food on the board next. */
    private static Component describe(CuttingBoardBlockEntity board, Step step) {
        return Component.translatable("block.reikoscooking.cutting_board." + (step == Step.PEEL ? "peel" : "cut"), board.items().getFirst().getHoverName());
    }

    private static Component ready(CuttingBoardBlockEntity board) {
        return Component.translatable("block.reikoscooking.cutting_board.ready", board.items().getFirst().getHoverName());
    }

    @Override
    protected Component describe(VesselBlockEntity vessel) {
        return vessel instanceof CuttingBoardBlockEntity board && board.slicing().isEmpty() && board.nextStep().isPresent()
                ? describe(board, board.nextStep().get()) : super.describe(vessel);
    }

    /** With an empty hand, prepped food is picked up, and food that isn't yet can still become part of a dish with more. */
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level.getBlockEntity(pos) instanceof CuttingBoardBlockEntity board && !player.isSecondaryUseActive()) {
            if (board.isPrepped()) {
                if (!level.isClientSide()) {
                    takeAll(board, level, pos, player);
                }
                return InteractionResult.sidedSuccess(level.isClientSide());
            }
            if (board.nextStep().isPresent() && !isComplete(board)) {
                if (!level.isClientSide()) {
                    player.displayClientMessage(board.hint(), true);
                }
                return InteractionResult.sidedSuccess(level.isClientSide());
            }
        }
        return super.useWithoutItem(state, level, pos, player, hit);
    }

    /** Stacks and things to slice count too, besides dishes to chop. */
    @Override
    protected boolean isComplete(VesselBlockEntity vessel) {
        return super.isComplete(vessel) || vessel instanceof CuttingBoardBlockEntity board
                && (board.slicing().isPresent() || board.stacked().isPresent());
    }

    @Override
    protected void work(BlockState state, ServerLevel level, BlockPos pos, Player player) {
        if (level.getBlockEntity(pos) instanceof CuttingBoardBlockEntity board) {
            board.stacked().ifPresentOrElse(burger -> {
                board.close(burger);
                level.playSound(null, pos, SoundEvents.WOOL_PLACE, SoundSource.BLOCKS, 0.8F, 0.9F);
            }, () -> tell(player, "block.reikoscooking.cutting_board.use_knife"));
        }
    }
}
