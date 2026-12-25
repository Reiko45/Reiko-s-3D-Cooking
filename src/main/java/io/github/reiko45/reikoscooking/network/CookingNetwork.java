package io.github.reiko45.reikoscooking.network;

import io.github.reiko45.reikoscooking.custom.CardWriting;
import io.github.reiko45.reikoscooking.custom.SavedDishes;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/** What clients and servers tell each other about the dishes that players make up. */
public final class CookingNetwork {
    private CookingNetwork() {
    }

    public static void register(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar("1");
        registrar.playToServer(WriteCardPayload.TYPE, WriteCardPayload.STREAM_CODEC,
                (payload, context) -> CardWriting.write(context.player(), payload.name(), payload.tool()));
        registrar.playToClient(SavedDishPayload.TYPE, SavedDishPayload.STREAM_CODEC,
                (payload, context) -> {
                    SavedDishes.put(context.player().level().getRecipeManager(), payload.id(), payload.recipe());
                    SavedDishPayload.onClient.accept(payload.id(), payload.recipe());
                });
    }
}
