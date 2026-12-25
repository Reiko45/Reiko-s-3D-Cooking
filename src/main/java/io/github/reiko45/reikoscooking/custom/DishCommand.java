package io.github.reiko45.reikoscooking.custom;

import com.mojang.brigadier.arguments.StringArgumentType;
import io.github.reiko45.reikoscooking.ReikosCooking;
import java.util.Collection;
import java.util.List;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

/** {@code /reikoscooking dishes} lists the dishes that players saved, and {@code /reikoscooking forget <name>} deletes one. */
public final class DishCommand {
    private DishCommand() {
    }

    public static void register(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal(ReikosCooking.MOD_ID)
                .then(Commands.literal("dishes").executes(context -> list(context.getSource())))
                .then(Commands.literal("forget").requires(source -> source.hasPermission(Commands.LEVEL_GAMEMASTERS))
                        .then(Commands.argument("name", StringArgumentType.greedyString())
                                .suggests((context, builder) -> SharedSuggestionProvider.suggest(
                                        SavedDishes.of(context.getSource().getServer()).all().stream().map(CustomDish::name), builder))
                                .executes(context -> forget(context.getSource(), StringArgumentType.getString(context, "name"))))));
    }

    private static int list(CommandSourceStack source) {
        Collection<CustomDish> dishes = SavedDishes.of(source.getServer()).all();
        if (dishes.isEmpty()) {
            source.sendSuccess(() -> Component.translatable("commands.reikoscooking.dishes.none"), false);
        }
        for (CustomDish dish : dishes) {
            source.sendSuccess(() -> Component.translatable("commands.reikoscooking.dishes.entry", dish.title(), dish.cook(), dish.contents()), false);
        }
        return dishes.size();
    }

    private static int forget(CommandSourceStack source, String name) {
        List<CustomDish> forgotten = SavedDishes.of(source.getServer()).forget(source.getServer(), name);
        if (forgotten.isEmpty()) {
            source.sendFailure(Component.translatable("commands.reikoscooking.forget.unknown", name));
        } else {
            source.sendSuccess(() -> Component.translatable("commands.reikoscooking.forget.done", forgotten.getFirst().title()), true);
        }
        return forgotten.size();
    }
}
