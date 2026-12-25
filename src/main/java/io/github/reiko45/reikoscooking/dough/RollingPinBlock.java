package io.github.reiko45.reikoscooking.dough;

import com.mojang.serialization.MapCodec;
import io.github.reiko45.reikoscooking.cooking.CookingTool;
import io.github.reiko45.reikoscooking.cooking.VesselBlockEntity;
import io.github.reiko45.reikoscooking.handtool.HandToolBlock;
import io.github.reiko45.reikoscooking.handtool.HandToolBlockEntity;
import io.github.reiko45.reikoscooking.registry.ModTags;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/** A rolling pin on its mat, set down in the world. Dough is kneaded, rolled out and cut on it. */
public class RollingPinBlock extends HandToolBlock {
    public static final MapCodec<RollingPinBlock> CODEC = simpleCodec(RollingPinBlock::new);

    public RollingPinBlock(Properties properties) {
        super(CookingTool.ROLLER, properties);
    }

    @Override
    protected MapCodec<RollingPinBlock> codec() {
        return CODEC;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new RollingPinBlockEntity(pos, state);
    }

    @Override
    protected Component describe(VesselBlockEntity vessel) {
        if (!(vessel instanceof RollingPinBlockEntity mat) || !mat.holdsDough()) {
            return super.describe(vessel);
        }
        return switch (mat.step()) {
            case KNEAD -> Component.translatable("reikoscooking.dough.knead");
            case ROLL -> Component.translatable("reikoscooking.dough.roll");
            case CUT -> mat.cutInto().<Component>map(pasta -> Component.translatable(
                            "reikoscooking.dough." + (mat.isJustRolled() ? "rolled" : "cut"), pasta.getHoverName()))
                    .orElseGet(() -> Component.translatable("reikoscooking.dough.use.rolled"));
        };
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        if (stack.is(ModTags.KNIVES) && level.getBlockEntity(pos) instanceof RollingPinBlockEntity mat && mat.holdsDough()) {
            if (level instanceof ServerLevel serverLevel) {
                if (mat.step() != RollingPinBlockEntity.Step.CUT) {
                    player.displayClientMessage(describe(mat), true);
                } else if (mat.cut()) {
                    stack.hurtAndBreak(1, player, LivingEntity.getSlotForHand(hand));
                    level.playSound(null, pos, SoundEvents.PUMPKIN_CARVE, SoundSource.BLOCKS, 0.4F, mat.isFinished() ? 1.2F : 1.6F);
                    scatter(serverLevel, pos, mat.items().getFirst(), 2.0);
                }
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide());
        }
        return super.useItemOn(stack, state, level, pos, player, hand, hit);
    }

    @Override
    protected void workDough(HandToolBlockEntity tool, ServerLevel level, BlockPos pos, Player player) {
        if (!(tool instanceof RollingPinBlockEntity mat)) {
            return;
        }
        if (mat.isJustRolled()) {
            takeDough(mat, level, pos, player);
            return;
        }
        boolean kneading = mat.step() != RollingPinBlockEntity.Step.ROLL;
        if (!mat.canStroke()) {
            return;
        }
        boolean done = mat.work();
        level.playSound(null, pos, kneading ? SoundEvents.SLIME_BLOCK_STEP : SoundEvents.WOOL_STEP, SoundSource.BLOCKS, 0.4F,
                (kneading ? 0.8F : 1.0F) + level.random.nextFloat() * 0.2F);
        if (done) {
            mat.pause();
            player.displayClientMessage(kneading ? Component.translatable("reikoscooking.dough.kneaded") : describe(mat), true);
        }
    }
}
