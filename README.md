# Reiko's 3D Cooking

Hands-on, realistic cooking for **Minecraft 1.21.1** on **NeoForge**. It cooks the crops and dishes of
[Reiko's Farming](https://github.com/Reiko45/Reiko-s-farming-mod) and
[Pam's HarvestCraft 2](https://modrinth.com/user/matrexsvigil), and needs both.

The mod is at an early stage. One dish, HarvestCraft's Basic Hamburger, can be cooked from start to finish.

| | |
|---|---|
| Mod ID | `reikoscooking` |
| Minecraft | 1.21.1 |
| NeoForge | 21.1.268 (works with 21.1.0 and later) |
| Java | 21 |
| Requires | Reiko's Farming, and Pam's HarvestCraft 2: Food Core, Crops, Trees and Food Extended |

Reiko's Farming itself needs Reiko's Car Mod, Reiko's Economy Mod and BuildCraft Reborn, so a game with
this mod needs those three as well.

## Cooking a hamburger

There are no menus: everything happens in the world, with right-clicks.

1. Set HarvestCraft's **Cutting Board** down on a counter. Lay any bread on it and cut it three times with a
   **Kitchen Knife** (an iron ingot over a stick) to get a Sliced Bun. It can stay on the board.
2. Place a **Kitchen Stove** (a furnace with iron ingots on both sides and above, and one under each side), fill it with any furnace
   fuel, and right-click it with an empty hand to light it.
3. Set HarvestCraft's **Skillet** down on the stove and lay Ground Beef in it. Only the side on the metal cooks.
   Right-click with an empty hand to flip it. Each side is done after 10 seconds, starts to smoke after about
   17, and burns after 25.
4. Once both sides are done, right-click to take the Burger Patty out. If either side burnt, it's Burnt Food.
5. Put the patty and any condiment on the Sliced Bun, in either order. Right-click with an empty hand to close
   the burger, and once more to pick it up.

Sneak and right-click with an empty hand to take the top layer off a board, or raw food out of a skillet. The
skillet also cooks over a lit campfire and over everything that Reiko's Farming's Griddle works on.

What can be cooked is set by three recipe types that data packs can add to: `reikoscooking:slicing`,
`reikoscooking:frying` and `reikoscooking:stacking`. The files in `src/main/resources/data/reikoscooking/recipe/`
are examples.

## The crafting grid

A HarvestCraft dish leaves the crafting grid once this mod has a recipe that makes it by hand. All other dishes
stay in the grid, so everything can always be made.

To put every dish back in the crafting grid, set `craftingGridCooking = true` in
`config/reikoscooking-common.toml` or in the mod's Config screen, then reopen the world or run `/reload`.

## Building

You need a Java 21 JDK. Everything else is downloaded by Gradle the first time you build, including the
required mods.

```sh
./gradlew build              # builds the mod jar into build/libs/
./gradlew runClient          # starts Minecraft with the mod and every required mod loaded
./gradlew runServer          # starts a dedicated server
./gradlew runGameTestServer  # runs the in-game tests on a headless server, then exits
```

On Windows use `gradlew.bat` instead of `./gradlew`. In IntelliJ IDEA, open the folder as a Gradle
project and the run configurations above appear automatically.

To move to a newer Reiko's Farming, publish a release of it. Then, in `gradle.properties` here, set
`reikosfarming_release` to the release's tag and `reikosfarming_version` to its `mod_version`. Raise
`reikosfarming_version_range` too if this mod needs something new from it. If the release needs newer versions of
the car, economy or BuildCraft mods, change those versions as well.

## Licence

All Rights Reserved. HarvestCraft 2 is All Rights Reserved as well, so none of its textures, models or
code may be copied into this mod.
