package io.github.reiko45.reikoscooking.cooking;

import io.github.reiko45.reikoscooking.custom.CustomCooking;
import io.github.reiko45.reikoscooking.custom.DishKind;
import io.github.reiko45.reikoscooking.dough.Dough;
import io.github.reiko45.reikoscooking.prep.Prepping;
import io.github.reiko45.reikoscooking.registry.ModRegistries;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The ingredients in or on a cooking tool, and the dish they turn into. A finished dish keeps its ingredients until
 * it's taken, so that the tool can still show them.
 */
public abstract class VesselBlockEntity extends PlacedToolBlockEntity {
    private final List<ItemStack> items = new ArrayList<>();
    /** The finished dish, or empty while there is none. */
    private ItemStack dish = ItemStack.EMPTY;

    /** Whether a player wants a dish of these ingredients though no recipe has them. */
    private boolean own;

    /** What {@link #items} can make, as of the {@link DishBook#edition} next to it. */
    private List<DishRecipe> recipes = List.of();
    private int recipesEdition = -1;
    /** Which of {@link #recipes} it's going to be. */
    private int choice;
    /** How many hints have been given. */
    private int hints;

    /** Something that {@code items} could still become. */
    public record Unfinished(ItemStack result, List<Ingredient> missing) {
    }

    protected VesselBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    public CookingTool kind() {
        return ((VesselBlock) getBlockState().getBlock()).kind();
    }

    /** The ingredients, in the order they were put in. Don't change the stacks. */
    public List<ItemStack> items() {
        return Collections.unmodifiableList(items);
    }

    /** The finished dish, or empty while there is none. Don't change the stack. */
    public ItemStack dish() {
        return dish;
    }

    public final boolean isFinished() {
        return !dish().isEmpty();
    }

    private List<DishRecipe> recipes() {
        if (level == null || items.isEmpty()) {
            return List.of();
        }
        if (recipesEdition != DishBook.edition()) {
            recipesEdition = DishBook.edition();
            recipes = DishBook.find(level, kind(), items);
            if (recipes.isEmpty() && own) {
                recipes = CustomCooking.recipe(level, ownKind(), items).stream().toList();
            }
        }
        return recipes;
    }

    /** What kind of dish a player makes of the ingredients if no recipe has them. */
    protected DishKind ownKind() {
        return DishKind.of(kind());
    }

    /** The dish that a player could make of the ingredients, if they don't make anything else. */
    protected Optional<DishRecipe> ownRecipe() {
        return level == null || isFinished() || recipe().isPresent() ? Optional.empty() : CustomCooking.recipe(level, ownKind(), items);
    }

    /** Makes the ingredients into a dish of the player's own from here on. Returns that dish, or nothing if they can't be one. */
    public Optional<DishRecipe> startOwn() {
        Optional<DishRecipe> recipe = ownRecipe();
        if (recipe.isPresent()) {
            own = true;
            recipesEdition = -1;
            changed();
        }
        return recipe;
    }

    /** The dish that a player made up and that's in here, finished or not. */
    public Optional<ItemStack> ownDish() {
        return (isFinished() ? Optional.of(dish()) : recipe().or(this::ownRecipe).map(DishRecipe::result))
                .filter(dish -> dish.has(ModRegistries.CUSTOM_DISH));
    }

    /** The dish that the ingredients make, if they make one. */
    public final Optional<DishRecipe> recipe() {
        List<DishRecipe> recipes = recipes();
        return recipes.isEmpty() ? Optional.empty() : Optional.of(recipes.get(Math.min(choice, recipes.size() - 1)));
    }

    /** Which of the dishes that the ingredients make it's going to be: 0 for the first. */
    public int choice() {
        return choice;
    }

    protected void setChoice(int choice) {
        this.choice = choice;
        changed();
    }

    /** Goes on to the next dish that the same ingredients make. Returns whether there was one. */
    public boolean chooseNext() {
        if (choice + 1 >= recipes().size()) {
            return false;
        }
        setChoice(choice + 1);
        return true;
    }

    /** Names the dish that the ingredients make, and the next one that they could make instead. */
    public Optional<Component> describeRecipe() {
        return recipe().map(recipe -> {
            Component name = recipe.result().getHoverName();
            return choice + 1 < recipes().size()
                    ? Component.translatable("reikoscooking.vessel.makes_either", name, recipes().get(choice + 1).result().getHoverName())
                    : Component.translatable("reikoscooking.vessel.makes", name);
        });
    }

    /** The finished dish and the buckets and bottles its ingredients came in, or else the ingredients. */
    @Override
    public List<ItemStack> contents() {
        if (!isFinished()) {
            return items();
        }
        List<ItemStack> all = new ArrayList<>();
        all.add(dish().copy()); // it may be the one in the recipe
        items.stream().map(VesselBlockEntity::container).filter(container -> !container.isEmpty()).forEach(all::add);
        return all;
    }

    /** The bucket, bottle or bowl that {@code ingredient} came in, or empty. */
    private static ItemStack container(ItemStack ingredient) {
        ItemStack container = ingredient.getCraftingRemainingItem();
        FoodProperties food = ingredient.get(DataComponents.FOOD);
        return container.isEmpty() && food != null ? food.usingConvertsTo().map(ItemStack::copy).orElse(ItemStack.EMPTY) : container;
    }

    /**
     * Whether {@code stack} goes with what's already there: some dish has all of it, or it can be part of a dish of the
     * player's own. It may still have to be prepped first.
     */
    public boolean suits(ItemStack stack) {
        return level != null && !stack.isEmpty() && !isFinished() && items.size() < DishRecipe.MAX_INGREDIENTS
                && (DishBook.canStart(level, kind(), with(stack)) || CustomCooking.canAdd(level, items, stack));
    }

    /** The first food that has to be peeled or cut before {@code stack} can go in: either that or something that's in here already. */
    protected Optional<ItemStack> unprepped(ItemStack stack) {
        return kind().isHeated() && Prepping.isRequired() ? with(stack).stream().filter(food -> Prepping.next(food).isPresent()).findFirst()
                : Optional.empty();
    }

    /** Why {@code stack} can't go in yet, though it {@link #suits}. Empty if it can. */
    public Optional<Component> refusal(ItemStack stack) {
        return unprepped(stack).map(Prepping::instructions).or(() -> Dough.refusal(kind(), stack));
    }

    /** The ingredients with {@code stack} as another one. */
    protected final List<ItemStack> with(ItemStack stack) {
        List<ItemStack> with = new ArrayList<>(items);
        with.add(stack);
        return with;
    }

    /** Puts one of {@code stack} in. Check {@link #suits} and {@link #refusal} first. */
    public void add(ItemStack stack) {
        items.add(stack.copyWithCount(1));
        itemsChanged();
    }

    /** Whether the last ingredient can still come out as it went in. */
    public boolean canTakeBack() {
        return !items.isEmpty() && !isFinished();
    }

    /** Takes the last ingredient back out. Check {@link #canTakeBack} first. */
    public ItemStack takeBack() {
        ItemStack taken = items.removeLast();
        itemsChanged();
        return taken;
    }

    /** Takes everything out. */
    public List<ItemStack> takeAll() {
        List<ItemStack> all = List.copyOf(contents());
        setItems(List.of());
        return all;
    }

    /** Replaces everything that's there with {@code stacks}. */
    protected void setItems(List<ItemStack> stacks) {
        items.clear();
        items.addAll(stacks);
        dish = ItemStack.EMPTY;
        itemsChanged();
    }

    /** The ingredients have become {@code dish}. */
    protected void finish(ItemStack dish) {
        this.dish = dish.copy();
        changed();
    }

    /** Called when ingredients went in or out, so any work on them starts over. */
    protected void itemsChanged() {
        recipesEdition = -1;
        choice = 0;
        own = false;
        hints = 0;
        changed();
    }

    /** What the ingredients could still become with more of them. */
    protected List<Unfinished> unfinished() {
        if (level == null || isFinished()) {
            return List.of();
        }
        List<Unfinished> dishes = new ArrayList<>();
        for (DishRecipe dish : DishBook.startingWith(level, kind(), items)) {
            Ingredients.missing(dish.ingredients(), items).filter(missing -> !missing.isEmpty())
                    .ifPresent(missing -> dishes.add(new Unfinished(dish.result(), missing)));
        }
        return dishes;
    }

    /**
     * Names something the ingredients could become, and what it still needs. Each call names the next one. If there's
     * nothing, it names the dish that a player could make of them.
     */
    public Component hint() {
        List<Unfinished> dishes = unfinished().stream().sorted(Comparator.comparingInt(dish -> dish.missing().size())).toList();
        if (dishes.isEmpty()) {
            return ownRecipe().map(recipe -> Component.translatable("reikoscooking.vessel.can_be_own", recipe.result().getHoverName()))
                    .orElseGet(() -> Component.translatable("reikoscooking.vessel.no_dish"));
        }
        int page = hints++ % dishes.size();
        Unfinished dish = dishes.get(page);
        Component needs = Component.translatable("reikoscooking.vessel.needs", dish.result().getHoverName(), Ingredients.names(dish.missing()));
        return dishes.size() == 1 ? needs : Component.translatable("reikoscooking.vessel.page", needs, page + 1, dishes.size());
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        ListTag list = new ListTag();
        items.forEach(stack -> list.add(stack.save(registries)));
        tag.put("items", list);
        tag.put("dish", dish.saveOptional(registries));
        tag.putInt("choice", choice);
        tag.putBoolean("own", own);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        items.clear();
        for (Tag item : tag.getList("items", Tag.TAG_COMPOUND)) {
            ItemStack.parse(registries, item).ifPresent(items::add);
        }
        dish = ItemStack.parseOptional(registries, tag.getCompound("dish"));
        choice = tag.getInt("choice");
        own = tag.getBoolean("own");
        recipesEdition = -1;
    }
}
