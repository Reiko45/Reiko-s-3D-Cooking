package io.github.reiko45.reikoscooking.cooking;

import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import com.mojang.serialization.Codec;
import com.mojang.serialization.JsonOps;
import io.github.reiko45.reikoscooking.ReikosCooking;
import java.io.IOException;
import java.io.Reader;
import java.util.function.Consumer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;

/** Reads files that say something about many dishes at once. Data packs can have the same file, to add to it. */
final class DishFiles {
    private DishFiles() {
    }

    /** Gives {@code reader} what each pack's {@code file} says. What the last one says goes first. */
    static <T> void read(ResourceManager resources, ResourceLocation file, Codec<T> codec, Consumer<T> reader) {
        for (Resource resource : resources.getResourceStack(file)) {
            try (Reader text = resource.openAsReader()) {
                reader.accept(codec.parse(JsonOps.INSTANCE, JsonParser.parseReader(text)).getOrThrow(JsonParseException::new));
            } catch (IOException | JsonParseException e) {
                ReikosCooking.LOGGER.error("Couldn't read {} from {}", file, resource.sourcePackId(), e);
            }
        }
    }
}
