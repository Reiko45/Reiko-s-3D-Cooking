# Reiko's 3D Cooking

Hands-on, realistic cooking for **Minecraft 1.21.1** on **NeoForge**. It cooks the crops and dishes of
[Reiko's Farming](https://github.com/Reiko45/Reiko-s-farming-mod) and
[Pam's HarvestCraft 2](https://modrinth.com/user/matrexsvigil), and needs both.

Every HarvestCraft dish that's made with a cooking tool is cooked by hand, with a tool of this mod's own, set down in
the world.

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

There are no menus. Set a cooking tool down like a block, then right-click it:

- **with an ingredient** to add it. That says what the food in it can become, and what is still needed for that.
- **with an empty hand** to cook. If no recipe has these ingredients, they become [a dish of your own](#dishes-of-your-own).
- **with an empty hand** once more to take the finished dish.
- **with an empty hand while sneaking** to take the last ingredient back. If the ingredients make more than one
  dish, that first switches between those.

| Tool | What to do once everything is in |
|---|---|
| Cutting Board | Chop with a **Kitchen Knife** (an iron ingot over a stick), or any other mod's knife |
| Skillet | Set it on something hot and flip the food with an empty hand, so that both sides cook. Take it out before it burns |
| Pot, Saucepan | Set it on something hot and stir with an empty hand. If it isn't stirred for 12 seconds, it burns, and it smokes before it does |
| Baking Dish and the [baking tins](#baking) | Pick it up with an empty hand and put it in [the oven](#the-oven). Take it out when the bell rings, or it burns |
| Mixing Bowl, Juicer, Mortar and Pestle, Rolling Pin | Whisk, squeeze, grind or roll with an empty hand, 4 to 6 times |

### Prepping food

Vegetables, fruit, mushrooms, meat and fish have to be prepped before they go in a Skillet, Saucepan, Pot, Baking Dish or
baking tin. If something isn't ready, the pan says what to do with it.

1. Lay it on the Cutting Board. Up to eight of the same go at once.
2. If it has a skin, like a potato, a carrot or an onion, peel it with a **Vegetable Peeler** (two iron nuggets side by
   side, with a stick under the left one). Corn only has to lose its husk.
3. Cut it with a knife. Three strokes do, or one for each if there are more than three.
4. Pick it up with an empty hand.

Every food is cut the way that suits it: sliced carrots, diced potatoes, chicken strips, broccoli florets, minced garlic,
fish fillets. You can see the pieces in the pan.

Small things such as berries and peas go in as they are, and so does ground meat. A steak or a fillet that you fry by
itself stays whole. The other tools, and burgers, take food either way.

To cook whole food again, set `requirePrep = false` in `config/reikoscooking-common.toml` or in the mod's Config screen.

### Making dough

Dough is made by hand, and what it's for decides what you do with it.

1. **Mix** flour, water and salt in the Mixing Bowl. That makes rough dough.
2. **Knead** it: lay it on the Rolling Pin's mat and right-click with an empty hand until it's smooth. Up to eight go at once.
3. Then do one of these:
   - **Roll it out** for pies, tarts, pizzas, cookies and pastries: go on clicking on the mat.
   - **Let it rise** for bread and buns: sneak and right-click to take it off the mat, and leave it in an empty Mixing Bowl. It
     takes two minutes, or one next to a lit stove, furnace or campfire. A Proofing Basket from Reiko's Farming works too.
   - **Use it as it is** in a pot, a skillet or a Baking Dish.

Rolled out dough can also be cut with a knife on the mat, which makes pasta. If you change your mind, lay it on the mat
again to gather it up into a ball.

Dough that's left for more than about six minutes after it has risen sags. Knead it and let it rise again. The dough's tooltip says
what it's ready for.

To use dough as soon as it's mixed, set `doughByHand = false` in `config/reikoscooking-common.toml` or in the mod's Config screen.

### Baking

Everything is baked in what it would be baked in at home, and shaped by hand first. Each step is a few right-clicks with
an empty hand.

| Tin | For | By hand |
|---|---|---|
| Pie Dish | Pies and tarts | Put rolled out dough in first and press it down. Add the filling, then lay the lattice on top |
| Pizza Pan | Pizzas | Put rolled out dough on first and stretch it. Then add the toppings |
| Cake Tin | Cakes and cheesecakes | Put everything in, then smooth it out |
| Muffin Tin | Muffins, cupcakes and small tarts | Put everything in, then spoon it into the six cups |
| Loaf Tin | Bread, meatloaf and loaf cakes | Put everything in, with dough that has risen, then shape the loaf |
| Baking Sheet | Cookies, buns, pastries, chips and roasted vegetables | Put everything on, then lay it out |
| Baking Dish | Casseroles, lasagna, cobblers and roasts | Nothing: it's ready as soon as everything is in |

When it's ready for the oven, one more click picks it up. If you fill the wrong tin, it says which one the dish needs.

### The stove

The **Kitchen Stove** is made from a furnace with iron ingots on both sides and above, and one under each side. Fill
it with any furnace fuel and right-click it with an empty hand to light it. Pans also cook over a lit campfire and
over everything that Reiko's Farming's Griddle works on, but only the stove has an oven.

### The oven

1. **Set the heat.** Right-click the right knob on the front of the stove to turn it up, or sneak and right-click to turn it
   down. After the hottest setting comes the coolest again.
2. **Let it heat up.** That takes 12 to 19 seconds. The thermometer in the middle shows how hot it is, and right-clicking it says so
   in words. The oven stays warm for a while once the fire is out.
3. **Put the food in.** Right-click the oven door with a filled tin. It goes on the rack you point at. There are two, so two things can
   bake at once.
4. **Watch it** rise and turn brown through the door. Sneak and right-click the door with an empty hand to see how long it
   still takes.
5. **Take it out** with an empty hand when the bell rings.

| Setting | For example |
|---|---|
| 300 °F (150 °C) | Fruitcake, cheesecake, meringues, raisins, ribs |
| 350 °F (175 °C) | Cakes, cookies, casseroles, lasagna, cream pies |
| 400 °F (205 °C) | Fruit pies, bread, muffins, roast chicken and vegetables |
| 450 °F (230 °C) | Pizza, soft pretzels, chips, Yorkshire pudding |

Every dish has its own heat and time: about a second for each minute that it would take at home, from 5 seconds for s'mores to 80
for ribs. The tin's tooltip and Just Enough Items show both.

- **At the right heat,** food burns after twice its time. Dark smoke is the last warning.
- **One setting too hot,** it's done a little sooner, but burns not long after that. **Two settings too hot,** it burns outside while
  it's still raw inside.
- **Too cool,** it takes longer and stays pale.

To bake without all that, set `ovenTemperatures = false` in `config/reikoscooking-common.toml` or in the mod's Config screen. Then
everything bakes as it should in any stove that's lit.

### The tools

They're modelled on real ones. All but the six baking tins take the place of HarvestCraft's, which can't be made any more:

| Tool | Looks like | Made from |
|---|---|---|
| Cutting Board | Strips of maple, cherry and walnut, with a groove for the juice | `PPS`: planks (P) and a stick (S) |
| Skillet | Black cast iron | `II` over `IN`: iron ingots (I) and an iron nugget (N) |
| Saucepan | Stainless steel with a riveted handle | `NII` over an iron ingot in the middle |
| Pot | Red enamelled iron, cream inside | `I I` over `IDI`: iron ingots and red dye (D) |
| Baking Dish | Blue glazed stoneware | `BDB` over `BBB`: bricks (B) and blue dye (D) |
| Pie Dish | White fluted porcelain | `BWB` over `BBB`: bricks (B) and white dye (W) |
| Cake Tin | A steel springform with a clasp, dark inside | `N N` over `III`: iron nuggets (N) and iron ingots (I) |
| Muffin Tin | Dark steel with six cups | `NNN` over `III` |
| Loaf Tin | Dark steel | `I I` over `NNN` |
| Baking Sheet | Aluminium, lined with parchment | `PPP` over `III`: paper (P) and iron ingots |
| Pizza Pan | Aluminium, full of holes | An iron ingot with a nugget on each of its four sides |
| Mixing Bowl | Stainless steel, with a balloon whisk | `NSN` over an iron ingot in the middle |
| Juicer | Pressed glass | A glass block over a row of three |
| Mortar and Pestle | Speckled granite | A stick in the top left corner, `A A` below it, then an andesite (A) in the middle |
| Rolling Pin | Beech, on a silicone baking mat | A log between two sticks, from top left to bottom right |

HarvestCraft's own tools that are already in a world still work. Set one down and it becomes this mod's.

With [Just Enough Items](https://modrinth.com/mod/jei) installed, each tool has a page with everything it makes.

### Burgers

Burgers and sandwiches with ground meat are put together by hand:

1. Lay any bread on the Cutting Board and cut it three times to get a Sliced Bun. It can stay on the board.
2. Lay ground meat in a hot Skillet. Each side is done after 10 seconds, starts to smoke after about 17, and burns
   after 25. Raw pork and beef fry the same way, for burgers with bacon or steak.
3. Put the patty and everything else on the Sliced Bun, in any order. Right-click with an empty hand to close the
   burger, and once more to pick it up.

### Dishes of your own

Any mix of food can be cooked, up to eight things at a time. When no recipe has them, the first click with an empty hand
says what you are making, such as a Beef, Potato and Carrot Stew, and from then on it cooks like anything else.

- **The tool decides the kind of dish:** the Cutting Board makes salads, and burgers if you start with a Sliced Bun; the
  Skillet stir-fries, the Saucepan soups, the Pot stews, the Baking Dish bakes, the Mixing Bowl mixes, the Juicer
  juices, the Mortar and Pestle spreads and the Rolling Pin rolls. The tins make pies, pizzas, cakes, muffins and
  loaves. The Baking Sheet makes cookies if there is dough, batter or flour in it, and otherwise roasts.
- **Pies and pizzas need dough,** and cakes and muffins need dough, batter or flour.
- **The ingredients decide the rest:** the dish is named after them and has their colours. It feeds as much as they do,
  cooked if it was on the heat, plus a tenth for each different one, shared out over a few portions. Effects are shared
  out too.
- **Dishes can go into other dishes,** as long as there are no more than 24 basic ingredients in all.
- **Recipes always win.** If HarvestCraft or another mod has a dish with exactly these ingredients, that is what you get.

To save a dish, make **Recipe Cards** (paper and coal or charcoal make four). Right-click the tool with one while your
dish is in it, or hold the card in one hand and the dish in the other, and write down a name. From then on everyone
in the world can cook it under that name. It shows up in the hints and in Just Enough Items like any other recipe.
Only the player who saved a dish can rename it, by writing another card.

`/reikoscooking dishes` lists the saved dishes, and operators can delete one with `/reikoscooking forget <name>`. To play
without dishes of your own, set `customDishes = false` in `config/reikoscooking-common.toml` or in the mod's Config screen.
Dishes that were saved before can still be cooked.

### 3D food

Every item in HarvestCraft has an original 3D model in place of its flat picture: the food, the crops,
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

Which tin a dish is baked in is in `data/reikoscooking/baking_tins.json`. A data pack can have that file too, with only the
dishes it adds or moves. The tins are `pie_dish`, `cake_tin`, `muffin_tin`, `loaf_tin`, `baking_sheet` and `pizza_pan`, and
`bakeware` is the Baking Dish, which every other dish is made in:

```json
{ "muffin_tin": ["pamhc2foodcore:applemuffinitem"], "bakeware": ["pamhc2foodextended:lasagnaitem"] }
```

How hot and how long dishes are baked is in `data/reikoscooking/baking_times.json`: under each of the settings `low`,
`moderate`, `hot` and `very_hot`, the dishes by how many seconds they take. A data pack can have that file as well:

```json
{ "hot": { "45": ["pamhc2foodcore:applepieitem"] }, "low": { "75": ["pamhc2foodextended:fruitcakeitem"] } }
```

A recipe of its own can say it too, with `"baking": { "heat": "hot", "seconds": 45 }`. Whatever has no time is baked as is
usual for its tin.

How a food is prepped is in the data map `data/reikoscooking/data_maps/item/prep.json`. Another data pack's file with that
name adds to it. `peel` is `round`, `long`, `banana` or `cob`; `cut` is `slices`, `cubes`, `strips`, `wedges`, `halves`,
`shreds`, `florets`, `mince`, `mushroom` or `fillet`; both can be left out, and so can the colours:

```json
{ "values": { "minecraft:carrot": { "peel": "long", "cut": "slices", "skin": "#D9701E", "flesh": "#F28C2C", "core": "#F9B65A" } } }
```

Recipes ask for the food itself, not for the prepped kind.

Three item tags in `reikoscooking` shape the dishes that players make up: `seasonings` don't show up in their names,
dishes of nothing but `sweets` are named like desserts, and `not_ingredients` can't be cooked with.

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
