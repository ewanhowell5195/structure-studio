<p align="center"><img src="logo.png" width="600" alt="Structure Studio"></p>

<p align="center">
  <a href="https://modrinth.com/mod/structure-studio"><img src="https://img.shields.io/modrinth/dt/structure-studio?logo=modrinth&label=Modrinth&color=00AF5C" alt="Modrinth"></a>
  <a href="https://www.curseforge.com/minecraft/mc-mods/structure-studio"><img src="https://img.shields.io/curseforge/dt/1916804?logo=curseforge&label=CurseForge&color=F16436" alt="CurseForge"></a>
</p>

# Structure Studio

A full structure editor for Minecraft! View every structure in one world, and edit their blocks, loot and entities.

It adds a world type with every structure laid out in it, each with its own structure block. You can resize them, change their loot tables, and edit and move their entities, then [save them](#saving) straight into your datapack or mod.

## Requirements

| Minecraft | Loaders | Java |
|---|---|---|
| 26.4.1 | Fabric, NeoForge | 25 |
| 26.4 | Fabric | 25 |
| 26.1 to 26.3 | Fabric, NeoForge | 25 |
| 1.21 to 1.21.11 | Fabric, NeoForge | 21 |

Put the jar for your Minecraft version and loader in your `mods` folder. Fabric also needs Fabric API.

## Making a world

On the create world screen, hold Alt while clicking World Type to get Structure Studio after Debug Mode.

Click Customize to pick the datapack or mod to [save into](#saving), or to [filter](#filtering) which structures are in the world.

The world is always Creative with commands enabled. Structures from data packs show up too.

## Filtering

Filter a new world down to the structures you want, with a list of what matches as you type:

| Filter | |
|---|---|
| Name | The structure's name or folder, eg `village/plains/` |
| Block | The blocks in the structure. Tags and block states work too, eg `#beds` or `oak_stairs[half=top]` |
| Entity | The entities in the structure. Tags work too, eg `#zombies` |
| Loot Table | The loot tables its containers use |
| Loot Item | The items that can drop from its loot tables |
| Size | How many blocks its longest side is |
| Starter Piece | The pieces a structure starts generating from |

Typing part of a name matches everything that includes it. Picking from the list matches only that one.

Click any AND or OR to swap it.

Change the filter of a world you already have with `/structurestudio filter`.

## The world

- Structures are grouped by namespace and folder, with a label above each group.
- Each structure block shows its structure's name above it, which turns red when it has unsaved changes.
- Open a structure block to save the structure, or discard your changes.
- Entities, fluids and blocks are frozen, so nothing moves, flows or falls while you edit.

## In other worlds

These work in any world:

- [Resizing](#resizing) structures by dragging the corners of their outline, instead of typing in the size.
- Structure voids now work like barriers. They are invisible and you can click straight through them, until you hold a structure void.
- The markers that show while holding a barrier or light block no longer flicker, and show up straight away.

Everything else only works in a Structure Studio world.

## Saving

Structures save to the world, and only change that world, until you pick a save folder. Set it with Customize when making a world, or with `/structurestudio folder` in a world you already have.

Pick one of these, and saving writes straight into it:

| | Folder to pick | Structures save to |
|---|---|---|
| Datapack | The one with the `pack.mcmeta` | `data/<namespace>/structure` |
| Mod | Your project folder | `src/main/resources/data/<namespace>/structure` |

The structures already in the folder show up in the world too, even if the mod is not installed.

If the world has saved structures when you change the folder, you can copy them over.

## Resizing

Look at a corner of a Save mode structure block's outline from within 5 blocks, and hover the cube that shows to expand it into arrows. Hold left or right click on an arrow and look or fly to move that side. Escape cancels.

In a Structure Studio world, a structure that grows into its neighbours is moved to a free space, and you are taken with it.

## Containers

Chests, barrels and other loot containers, plus chest minecarts and chest boats, get two tabs:

| Tab | |
|---|---|
| Container | The normal inventory |
| Loot Table | The loot table and seed, with a preview of the loot. Re-roll previews another random seed |

The selected tab is what gets saved.

## Entity editor

Right click an entity with an empty hand to edit it. Chest minecarts and chest boats need sneak right click, since right click opens them. Changes apply straight away.

| Tab | |
|---|---|
| General | Name, tags, and flags like Silent, No AI and Persistent |
| Equipment | Armour, hands and body slots with drop chances, plus villager and horse inventories |
| Properties | Variants, villager data, and any other true or false values the entity has |
| NBT | The raw data, editable as text |

## Moving entities

Entities get the same kind of handle as structure blocks, at their feet. Hover it to expand it into arrows and a ring, then hold left or right click on one and look or fly:

| Handle | |
|---|---|
| Arrows | Move in steps of 1/16 of a block, snapping to the ground |
| Ring | Rotate in steps of 5 degrees |

Hold sneak to move without snapping.

## Commands

| Command | Op | |
|---|---|---|
| `/structurestudio tp group <name>` | | Teleport to a group, eg `village` |
| `/structurestudio tp structure <name>` | | Teleport to a structure, including ones you placed. If more than one has the name, you pick which. A folder, eg `village/plains`, goes to the first structure in it |
| `/structurestudio unsaved` | | List structures with unsaved changes |
| `/structurestudio saveall` | 2 | Save every structure with unsaved changes |
| `/structurestudio folder` | Host | Pick the save folder. On a server, use `structurestudio folder <path>` from the console, or `folder world` to save to the world |
| `/structurestudio filter` | Host | Change the [filter](#filtering), which regenerates the world like [cleanup](#cleanup) |
| `/structurestudio cleanup` | 4 | Regenerate the world |
| `/locate structure <structure or template>` | 2 | A template works like `tp structure`. A structure, eg `village_plains`, lets you pick from the templates it starts with |

## Cleanup

Cleanup resets the world, laying every structure out again from its file. Anything not saved is lost, so it lists unsaved structures first, with Save All.

In singleplayer the world closes and reopens. On a server, the server stops and has to be started again to finish.
