package io.github.reiko45.reikoscooking.custom;

import io.github.reiko45.reikoscooking.registry.ModRegistries;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.StringUtil;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/** What happens on the server when a player has written a name on a recipe card. */
public final class CardWriting {
    private CardWriting() {
    }

    /** Saves the dish in the tool at {@code tool}, or in the player's other hand, under {@code name}, if the player still has it and a blank card. */
    public static void write(Player player, String name, Optional<BlockPos> tool) {
        MinecraftServer server = player.getServer();
        String clean = StringUtil.filterText(name).strip();
        if (server == null || clean.isEmpty() || clean.length() > CustomDish.MAX_NAME_LENGTH
                || tool.isPresent() && !player.canInteractWithBlock(tool.get(), 1.0)) {
            return;
        }
        for (InteractionHand hand : InteractionHand.values()) {
            ItemStack card = player.getItemInHand(hand);
            if (RecipeCardItem.isBlank(card)) {
                RecipeCardItem.dish(player, hand, tool).ifPresent(dish -> write(player, server, card, dish, clean));
                return;
            }
        }
    }

    private static void write(Player player, MinecraftServer server, ItemStack card, CustomDish dish, String name) {
        Optional<CustomDish> saved = SavedDishes.of(server).save(server, dish, name, player.getGameProfile().getName());
        if (saved.isEmpty()) {
            player.displayClientMessage(Component.translatable("item.reikoscooking.recipe_card.taken"), true);
            return;
        }
        ItemStack written = card.copyWithCount(1);
        written.set(ModRegistries.CUSTOM_DISH, saved.get());
        card.consume(1, player);
        player.getInventory().placeItemBackInInventory(written);
        player.level().playSound(null, player.blockPosition(), SoundEvents.VILLAGER_WORK_CARTOGRAPHER, SoundSource.PLAYERS, 0.8F, 1.0F);
        player.displayClientMessage(Component.translatable("item.reikoscooking.recipe_card.saved", name), true);
    }
}
