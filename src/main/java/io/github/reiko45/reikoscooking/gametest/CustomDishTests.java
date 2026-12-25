package io.github.reiko45.reikoscooking.gametest;

import static io.github.reiko45.reikoscooking.gametest.Kitchen.BASE;
import static io.github.reiko45.reikoscooking.gametest.Kitchen.TOP;
import static io.github.reiko45.reikoscooking.gametest.Kitchen.click;
import static io.github.reiko45.reikoscooking.gametest.Kitchen.onCounter;
import static io.github.reiko45.reikoscooking.gametest.Kitchen.onStove;

import io.github.reiko45.reikoscooking.ReikosCooking;
import io.github.reiko45.reikoscooking.bakeware.PanContents;
import io.github.reiko45.reikoscooking.board.CuttingBoardBlockEntity;
import io.github.reiko45.reikoscooking.cooking.CookingTool;
import io.github.reiko45.reikoscooking.cooking.DishRecipe;
import io.github.reiko45.reikoscooking.cooking.OvenHeat;
import io.github.reiko45.reikoscooking.custom.CardWriting;
import io.github.reiko45.reikoscooking.custom.CustomCooking;
import io.github.reiko45.reikoscooking.custom.CustomDish;
import io.github.reiko45.reikoscooking.custom.DishKind;
import io.github.reiko45.reikoscooking.custom.RecipeCardItem;
import io.github.reiko45.reikoscooking.custom.SavedDishes;
import io.github.reiko45.reikoscooking.handtool.HandToolBlockEntity;
import io.github.reiko45.reikoscooking.network.SavedDishPayload;
import io.github.reiko45.reikoscooking.prep.Prepping;
import io.github.reiko45.reikoscooking.registry.ModRegistries;
import io.github.reiko45.reikoscooking.simmer.SimmerBlock;
import io.github.reiko45.reikoscooking.simmer.SimmerBlockEntity;
import io.github.reiko45.reikoscooking.skillet.SkilletBlockEntity;
import io.netty.buffer.Unpooled;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.network.connection.ConnectionType;

/** Cooks things that no recipe has, and writes them down. */
@GameTestHolder(ReikosCooking.MOD_ID)
@PrefixGameTestTemplate(false)
public final class CustomDishTests {
    private static final ItemStack NOTHING = ItemStack.EMPTY;

    private CustomDishTests() {
    }

    /** Nothing cooks until the player says it's what they want, and what comes out is worth its ingredients. */
    @GameTest(template = "empty", timeoutTicks = 600)
    public static void anythingMakesAStew(GameTestHelper helper) {
        SimmerBlockEntity pot = onStove(helper, ModRegistries.POT.get(), true);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        click(helper, player, TOP, Prepping.finished(new ItemStack(Items.BEEF)));
        click(helper, player, TOP, Prepping.finished(new ItemStack(Items.BEEF)));
        fill(helper, player, Items.SWEET_BERRIES, Items.COOKIE);
        helper.assertValueEqual(pot.items().size(), 4, "ingredients in the pot");
        helper.runAtTickTime(20, () -> {
            helper.assertBlockProperty(TOP, SimmerBlock.COOKING, false);
            click(helper, player, TOP, NOTHING);
        });
        helper.runAtTickTime(200, () -> {
            helper.assertBlockProperty(TOP, SimmerBlock.COOKING, true);
            click(helper, player, TOP, NOTHING);
        });
        helper.runAtTickTime(440, () -> {
            click(helper, player, TOP, NOTHING);
            ItemStack stew = made(helper, player, DishKind.STEW);
            helper.assertValueEqual(stew.getHoverName().getString(), "Beef, Cookie and Sweet Berry Stew", "name");
            // Two steaks, berries and a cookie are 20 hunger, and three different things add a fifth: 24, in three portions.
            helper.assertValueEqual(stew.getCount(), 3, "portions");
            helper.assertValueEqual(food(stew).nutrition(), 8, "hunger");
            helper.assertTrue(food(stew).effects().isEmpty(), "it should be safe to eat");
            helper.assertTrue(pot.items().isEmpty(), "the pot should be empty");
            helper.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void theOrderDoesntMatter(GameTestHelper helper) {
        ItemStack one = dish(helper, DishKind.SALAD, Items.CARROT, Items.COOKIE, Items.CARROT, Items.CHICKEN);
        ItemStack other = dish(helper, DishKind.SALAD, Items.CHICKEN, Items.CARROT, Items.CARROT, Items.COOKIE);
        helper.assertTrue(one.get(ModRegistries.CUSTOM_DISH).equals(other.get(ModRegistries.CUSTOM_DISH)), "the salads should be the same");
        helper.assertTrue(ItemStack.isSameItemSameComponents(dish(helper, DishKind.STEW, Items.CARROT, Items.COOKIE),
                dish(helper, DishKind.STEW, Items.COOKIE, Items.CARROT)), "the stews should stack");
        helper.succeed();
    }

    /** Raw chicken stays bad for you until it has been on the heat, and what's good for you is shared out. */
    @GameTest(template = "empty")
    public static void effectsGoIntoTheDish(GameTestHelper helper) {
        helper.assertTrue(food(dish(helper, DishKind.SALAD, Items.CHICKEN, Items.COOKIE)).effects().stream()
                .anyMatch(effect -> effect.effect().is(MobEffects.HUNGER)), "raw chicken should be bad for you");
        helper.assertTrue(food(dish(helper, DishKind.STEW, Items.CHICKEN, Items.COOKIE)).effects().isEmpty(), "cooked chicken should be fine");
        ItemStack stew = dish(helper, DishKind.STEW, Items.GOLDEN_APPLE, Items.BEEF, Items.BEEF);
        helper.assertValueEqual(stew.getCount(), 3, "portions");
        int absorption = food(stew).effects().stream().filter(effect -> effect.effect().is(MobEffects.ABSORPTION)).findFirst().orElseThrow()
                .effect().getDuration();
        helper.assertValueEqual(absorption, 2400 / 3, "ticks of absorption in a third of a golden apple");
        helper.succeed();
    }

    /** A dish can go into another one, but not without end. */
    @GameTest(template = "empty")
    public static void dishesGoIntoDishes(GameTestHelper helper) {
        HandToolBlockEntity bowl = onCounter(helper, ModRegistries.MIXING_BOWL.get());
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack mix = dish(helper, DishKind.MIX, Items.COOKIE, Items.SWEET_BERRIES);
        helper.assertValueEqual(dish(helper, DishKind.BAKE, mix).getHoverName().getString(), "Cookie and Sweet Berry Cobbler", "name of the baked mix");
        ItemStack big = mix;
        for (int i = 0; i < 3; i++) {
            big = dish(helper, DishKind.MIX, big, big);
        }
        helper.assertValueEqual(big.get(ModRegistries.CUSTOM_DISH).size(), 16, "ingredients in the big mix");
        click(helper, player, TOP, big.copyWithCount(1));
        click(helper, player, TOP, big.copyWithCount(1));
        helper.assertValueEqual(bowl.items().size(), 1, "big mixes in the bowl");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void aBurgerOfAnything(GameTestHelper helper) {
        CuttingBoardBlockEntity board = onCounter(helper, ModRegistries.CUTTING_BOARD.get());
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        fill(helper, player, ModRegistries.SLICED_BUN.get(), ModRegistries.BURGER_PATTY.get(), ModRegistries.BURGER_PATTY.get(), Items.COOKIE);
        helper.assertValueEqual(board.items().size(), 4, "layers");
        click(helper, player, TOP, NOTHING);
        helper.assertFalse(board.isFinished(), "the first click should only ask");
        click(helper, player, TOP, NOTHING);
        helper.assertTrue(board.isFinished(), "the top should be on");
        click(helper, player, TOP, NOTHING);
        helper.assertValueEqual(made(helper, player, DishKind.BURGER).getHoverName().getString(), "Beef and Cookie Burger", "name");
        helper.succeed();
    }

    /** With a knife, and a recipe still wins if there is one: bread alone is sliced, not chopped. */
    @GameTest(template = "empty")
    public static void aSaladOfAnything(GameTestHelper helper) {
        CuttingBoardBlockEntity board = onCounter(helper, ModRegistries.CUTTING_BOARD.get());
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack knife = new ItemStack(ModRegistries.KITCHEN_KNIFE.get());
        fill(helper, player, Items.COOKIE, Items.SWEET_BERRIES);
        click(helper, player, TOP, knife);
        helper.assertValueEqual(board.cuts(), 0, "cuts by the first click");
        click(helper, player, TOP, knife);
        click(helper, player, TOP, knife);
        click(helper, player, TOP, NOTHING);
        helper.assertValueEqual(made(helper, player, DishKind.SALAD).getHoverName().getString(), "Cookie and Sweet Berry Fruit Salad", "name");
        fill(helper, player, Items.BREAD);
        for (int cut = 0; cut < 3; cut++) {
            click(helper, player, TOP, knife);
        }
        helper.assertTrue(board.items().getFirst().is(ModRegistries.SLICED_BUN), "the bun should be sliced");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 500)
    public static void aStirFryOfAnything(GameTestHelper helper) {
        SkilletBlockEntity skillet = onStove(helper, ModRegistries.SKILLET.get(), true);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        fill(helper, player, Items.COOKIE, Items.CARROT);
        helper.runAtTickTime(20, () -> {
            helper.assertValueEqual(skillet.cookedBelow(), 0, "cooking before anyone asked for it");
            click(helper, player, TOP, NOTHING);
        });
        helper.runAtTickTime(180, () -> click(helper, player, TOP, NOTHING));
        helper.runAtTickTime(340, () -> {
            click(helper, player, TOP, NOTHING);
            made(helper, player, DishKind.STIR_FRY);
            helper.succeed();
        });
    }

    /** Anything in a baking dish bakes: putting it in the oven is asking for it. */
    @GameTest(template = "empty", timeoutTicks = 900)
    public static void aBakeOfAnything(GameTestHelper helper) {
        Kitchen.hotOven(helper, OvenHeat.MODERATE);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        click(helper, player, BASE, new ItemStack(CookingTool.BAKEWARE.item()));
        fill(helper, player, Items.COOKIE);
        click(helper, player, TOP, Prepping.finished(new ItemStack(Items.BEEF)));
        click(helper, player, TOP, NOTHING);
        click(helper, player, TOP, NOTHING);
        ItemStack filled = player.getMainHandItem();
        player.getCooldowns().removeCooldown(filled.getItem());
        click(helper, player, BASE, Direction.NORTH, filled);
        helper.runAtTickTime(830, () -> {
            click(helper, player, BASE, Direction.NORTH, NOTHING);
            ItemStack bake = player.getMainHandItem().getOrDefault(ModRegistries.PAN_CONTENTS, PanContents.EMPTY).dishStack();
            helper.assertValueEqual(bake.getHoverName().getString(), "Beef and Cookie Bake", "name");
            helper.succeed();
        });
    }

    /** One player names a dish, and from then on it's a recipe for everybody. */
    @GameTest(template = "empty")
    public static void aCardSavesTheDish(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        HandToolBlockEntity bowl = onCounter(helper, ModRegistries.MIXING_BOWL.get());
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.moveTo(helper.absolutePos(TOP).getCenter());
        fill(helper, player, Items.COOKIE, Items.PUFFERFISH, Items.ROTTEN_FLESH);
        helper.assertTrue(bowl.recipe().isEmpty(), "nobody should have saved it yet");
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModRegistries.RECIPE_CARD.get(), 2));
        CardWriting.write(player, "   ", Optional.of(helper.absolutePos(TOP)));
        helper.assertTrue(bowl.recipe().isEmpty(), "it shouldn't be saved without a name");
        CardWriting.write(player, " Regret ", Optional.of(helper.absolutePos(TOP)));
        helper.assertValueEqual(player.getMainHandItem().getCount(), 1, "blank cards left");
        ItemStack card = player.getInventory().items.stream().filter(stack -> stack.is(ModRegistries.RECIPE_CARD) && !RecipeCardItem.isBlank(stack))
                .findFirst().orElseThrow();
        helper.assertValueEqual(card.getHoverName().getString(), "Recipe: Regret", "name of the card");
        DishRecipe saved = bowl.recipe().orElseThrow();
        helper.assertValueEqual(saved.result().getHoverName().getString(), "Regret", "name of the dish that's in the bowl");

        CustomDish dish = saved.result().get(ModRegistries.CUSTOM_DISH);
        SavedDishes dishes = SavedDishes.of(server);
        helper.assertTrue(dishes.save(server, dish, "Mine", "somebody else").isEmpty(), "nobody else should be able to rename it");
        helper.assertTrue(dishes.save(server, dish, "Remorse", dish.cook()).isPresent(), "its cook should be able to rename it");
        helper.assertValueEqual(bowl.recipe().orElseThrow().result().getHoverName().getString(), "Remorse", "new name");

        // It survives being written to disk and sent to players.
        SavedDishes loaded = SavedDishes.load(dishes.save(new CompoundTag(), server.registryAccess()), server.registryAccess());
        helper.assertTrue(loaded.all().stream().toList().equals(dishes.all().stream().toList()), "saved dishes should load as they were");
        RegistryFriendlyByteBuf buffer = new RegistryFriendlyByteBuf(Unpooled.buffer(), server.registryAccess(), ConnectionType.NEOFORGE);
        SavedDishPayload.STREAM_CODEC.encode(buffer, new SavedDishPayload(ReikosCooking.id("saved/1"), bowl.recipe()));
        DishRecipe sent = SavedDishPayload.STREAM_CODEC.decode(buffer).recipe().orElseThrow();
        helper.assertTrue(ItemStack.isSameItemSameComponents(sent.result(), bowl.recipe().orElseThrow().result()) || !food(sent.result()).effects().isEmpty(),
                "the dish should arrive as it was sent");

        helper.assertValueEqual(dishes.forget(server, "remorse").size(), 1, "forgotten dishes");
        helper.assertTrue(bowl.recipe().isEmpty(), "it should be forgotten");
        helper.succeed();
    }

    /** The dish can also be in the player's other hand. */
    @GameTest(template = "empty")
    public static void aCardSavesTheDishInHand(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack burger = dish(helper, DishKind.BURGER, ModRegistries.SLICED_BUN.get(), Items.PUFFERFISH, Items.COOKIE);
        player.setItemInHand(InteractionHand.OFF_HAND, burger);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModRegistries.RECIPE_CARD.get()));
        CardWriting.write(player, "Spiky", Optional.empty());
        CuttingBoardBlockEntity board = onCounter(helper, ModRegistries.CUTTING_BOARD.get());
        fill(helper, player, ModRegistries.SLICED_BUN.get(), Items.COOKIE, Items.PUFFERFISH);
        click(helper, player, TOP, NOTHING);
        helper.assertTrue(board.isFinished(), "a saved burger should take one click");
        helper.assertValueEqual(board.dish().getHoverName().getString(), "Spiky", "name");
        SavedDishes.of(server).forget(server, "Spiky");
        helper.succeed();
    }

    // --- Helpers

    private static void fill(GameTestHelper helper, Player player, Item... items) {
        for (Item item : items) {
            click(helper, player, TOP, new ItemStack(item));
        }
    }

    private static ItemStack dish(GameTestHelper helper, DishKind kind, Item... items) {
        return dish(helper, kind, Arrays.stream(items).map(ItemStack::new).toArray(ItemStack[]::new));
    }

    private static ItemStack dish(GameTestHelper helper, DishKind kind, ItemStack... items) {
        return CustomCooking.recipe(helper.getLevel(), kind, List.of(items)).orElseThrow().result();
    }

    private static FoodProperties food(ItemStack stack) {
        return stack.get(DataComponents.FOOD);
    }

    /** The dish of the player's own that they have. */
    private static ItemStack made(GameTestHelper helper, Player player, DishKind kind) {
        return player.getInventory().items.stream().filter(stack -> stack.is(ModRegistries.CUSTOM_DISHES.get(kind)))
                .max(Comparator.comparingInt(ItemStack::getCount)).orElseThrow(() -> new AssertionError("the player should have a " + kind));
    }
}
