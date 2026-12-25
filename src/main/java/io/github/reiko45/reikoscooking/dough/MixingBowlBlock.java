package io.github.reiko45.reikoscooking.dough;

import com.mojang.serialization.MapCodec;
import io.github.reiko45.reikoscooking.cooking.CookingTool;
import io.github.reiko45.reikoscooking.cooking.VesselBlockEntity;
import io.github.reiko45.reikoscooking.handtool.HandToolBlock;
import io.github.reiko45.reikoscooking.handtool.HandToolBlockEntity;
import io.github.reiko45.reikoscooking.registry.ModRegistries;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/** A mixing bowl set down in the world, to whisk things in and to let kneaded dough rise in. */
public class MixingBowlBlock extends HandToolBlock {
    public static final MapCodec<MixingBowlBlock> CODEC = simpleCodec(MixingBowlBlock::new);

    public MixingBowlBlock(Properties properties) {
        super(CookingTool.MIXING_BOWL, properties);
    }

    @Override
    protected MapCodec<MixingBowlBlock> codec() {
        return CODEC;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new MixingBowlBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? super.getTicker(level, state, type)
                : createTickerHelper(type, ModRegistries.HAND_TOOL_BLOCK_ENTITY.get(), MixingBowlBlockEntity::serverTick);
    }

    @Override
    protected Component describe(VesselBlockEntity vessel) {
        if (!(vessel instanceof MixingBowlBlockEntity bowl) || !bowl.holdsDough()) {
            return super.describe(vessel);
        }
        ItemStack dough = bowl.items().getFirst();
        if (!bowl.holdsRisingDough()) {
            return Dough.isRisen(dough) ? Component.translatable("reikoscooking.dough.risen") : Component.translatable("reikoscooking.dough.first.knead");
        }
        if (bowl.rising().proof() != null) {
            return Component.translatable("reikoscooking.dough." + (Dough.isRisen(bowl.contents().getFirst()) ? "risen" : "first.sagged"));
        }
        Level level = bowl.getLevel();
        String how = level != null && Rising.isWarm(level, bowl.getBlockPos()) ? "warm" : level != null && Rising.isCold(level, bowl.getBlockPos()) ? "cold" : "";
        return Component.translatable("reikoscooking.dough.rising" + (how.isEmpty() ? "" : "." + how), Math.round(100.0F * bowl.rising().progress()));
    }

    /** Dough is left alone while it rises. */
    @Override
    protected void workDough(HandToolBlockEntity tool, ServerLevel level, BlockPos pos, Player player) {
        player.displayClientMessage(describe(tool), true);
        if (!(tool instanceof MixingBowlBlockEntity bowl) || !bowl.holdsRisingDough() || bowl.rising().proof() != null) {
            takeDough(tool, level, pos, player);
        }
    }
}
