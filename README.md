# Reiko's 3D Cooking

Hands-on, realistic cooking for **Minecraft 1.21.1** on **NeoForge**. It cooks the crops and dishes of
[Reiko's Farming](https://github.com/Reiko45/Reiko-s-farming-mod) and
[Pam's HarvestCraft 2](https://modrinth.com/user/matrexsvigil), and needs both.

The mod is at an early stage: the setup is done, and there are no kitchen stations to cook at yet.

| | |
|---|---|
| Mod ID | `reikoscooking` |
| Minecraft | 1.21.1 |
| NeoForge | 21.1.268 (works with 21.1.0 and later) |
| Java | 21 |
| Requires | Reiko's Farming, and Pam's HarvestCraft 2: Food Core, Crops, Trees and Food Extended |

Reiko's Farming itself needs Reiko's Car Mod, Reiko's Economy Mod and BuildCraft Reborn, so a game with
this mod needs those three as well.

## Cooking by hand

Nearly every HarvestCraft dish is a crafting recipe that names one cooking tool, such as a skillet or a
pot. As each tool gets a station in this mod, its dishes leave the crafting grid and are cooked at the
station instead. Dishes whose tool has no station yet stay in the grid, so everything can always be made.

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

To move to a newer Reiko's Farming, publish a release of it and set `reikosfarming_release` to the
release's tag in `gradle.properties`. If that release needs newer versions of the car, economy or
BuildCraft mods, change those versions there too.

## Licence

All Rights Reserved. HarvestCraft 2 is All Rights Reserved as well, so none of its textures, models or
code may be copied into this mod.
