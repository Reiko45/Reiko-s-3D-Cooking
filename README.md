# Reiko's 3D Cooking

Hands-on, realistic cooking for **Minecraft 1.21.1** on **NeoForge**. It cooks the crops and dishes of
[Reiko's Farming](https://github.com/Reiko45/Reiko-s-farming-mod) and
[Pam's HarvestCraft 2](https://modrinth.com/user/matrexsvigil), and needs both.

Every HarvestCraft dish that's made with a cooking tool is cooked by hand, with that tool, set down in the world.

| | |
|---|---|
| Mod ID | `reikoscooking` |
| Minecraft | 1.21.1 |
| NeoForge | 21.1.268 (works with 21.1.0 and later) |
| Java | 21 |
| Requires | Reiko's Farming, and Pam's HarvestCraft 2: Food Core, Crops, Trees and Food Extended |

Reiko's Farming itself needs Reiko's Car Mod, Reiko's Economy Mod and BuildCraft Reborn, so a game with
this mod needs those three as well.

## Cooking

There are no menus. Set one of HarvestCraft's cooking tools down like a block, then right-click it:

- **with an ingredient** to add it. A tool only takes things that some dish has together.
- **with an empty hand** to cook. While something is missing, that says what is still needed, and each click names
  another dish.
- **with an empty hand** once more to take the finished dish.
- **with an empty hand while sneaking** to take the last ingredient back. If the ingredients make more than one
  dish, that first switches between those.

| Tool | What to do once everything is in |
|---|---|
| Cutting Board | Chop with a **Kitchen Knife** (an iron ingot over a stick), or any other mod's knife |
| Skillet | Set it on something hot and flip the food with an empty hand, so that both sides cook. Take it out before it burns |
| Pot, Saucepan | Set it on something hot and stir with an empty hand. If it isn't stirred for 12 seconds, it burns, and it smokes before it does |
| Bakeware | Pick the filled dish up with an empty hand and right-click the front of a lit stove with it. A bell rings after 25 seconds. Right-click the oven door to take it out: it burns after 50 |
| Mixing Bowl, Juicer, Grinder, Roller | Stir, squeeze, grind or roll with an empty hand, 4 to 6 times |

The **Kitchen Stove** is made from a furnace with iron ingots on both sides and above, and one under each side. Fill
it with any furnace fuel and right-click it with an empty hand to light it. Pans also cook over a lit campfire and
over everything that Reiko's Farming's Griddle works on, but only the stove has an oven.

With [Just Enough Items](https://modrinth.com/mod/jei) installed, each tool has a page with everything it makes.

### Burgers

Burgers and sandwiches with ground meat are put together by hand:

1. Lay any bread on the Cutting Board and cut it three times to get a Sliced Bun. It can stay on the board.
2. Lay ground meat in a hot Skillet. Each side is done after 10 seconds, starts to smoke after about 17, and burns
   after 25. Raw pork and beef fry the same way, for burgers with bacon or steak.
3. Put the patty and everything else on the Sliced Bun, in any order. Right-click with an empty hand to close the
   burger, and once more to pick it up.

### 3D food

Every item in HarvestCraft has an original 3D model in place of its flat picture: the food and cooking tools, the crops,
fruit and nuts, the seeds (paper packets with a picture of the crop on the front) and the saplings.

Plants in the world are 3D too. Crops grow through four looks, from a sprout to a ripe plant; fruit on the trees starts as
a blossom, then hangs small and green until it is ripe. Planted saplings and the wild gardens have models as well.

### For data packs

HarvestCraft's crafting recipes with a cooking tool, and those of Reiko's Farming, are turned into recipes of the type
`reikoscooking:dish` when the world loads. Data packs can add more of those, and of `reikoscooking:slicing`,
`reikoscooking:frying` and `reikoscooking:stacking`. The files in `src/main/resources/data/reikoscooking/recipe/` are
examples of the last three. A dish looks like this:

```json
{
  "type": "reikoscooking:dish",
  "tool": "pot",
  "ingredients": [{ "tag": "c:crops/carrot" }, { "item": "minecraft:potato" }],
  "result": { "id": "minecraft:rabbit_stew" }
}
```

The tools are `cutting_board`, `skillet`, `saucepan`, `pot`, `bakeware`, `mixing_bowl`, `juicer`, `grinder` and `roller`.

## The crafting grid

Dishes that are cooked by hand can't be made in the crafting grid. To put them back there as well, set
`craftingGridCooking = true` in `config/reikoscooking-common.toml` or in the mod's Config screen, then reopen the
world or run `/reload`.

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
