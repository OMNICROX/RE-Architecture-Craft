# RE:Architecture Craft 1.8.2

## Speed

- **More FPS in worlds with a great many shapes.** The list that tells Distant Horizons and Voxy what each shape is made of was read from end to end every two seconds. In a city of 400,000 shapes that took about 5% of the time the game had for drawing. It is kept by chunk now, so only the chunks are looked at. Everything looks the same.
- Shapes that look the same share their description in memory.

## Fixed

- **No more speckled, flickering patches where two shapes overlap in the same block.** Shapes placed by hand never overlap, but converted or pasted builds can have a beam running through a post. Each spot is drawn once now: the bigger piece shows. Builds you already have look right without placing anything again.

# RE:Architecture Craft 1.8.1

## Recipe viewers

- **The Sawbench in JEI, EMI and NEI Rewrite works with every block now, the way AE2 shows its facades.** Look up the uses (U) of any block the Sawbench takes and you get every shape and detail piece made of it; look up the recipe (R) of a shape of any material and you get its page. Before, only oak planks had pages.
- Nothing extra is loaded up front: the pages of other blocks are made when you look one up, so big modpacks don't get tens of thousands of recipes.
- **EMI has its own Sawbench pages** (it used to show only what JEI gave it). EMI can't make pages on demand, so each shape has one page that turns through all the blocks; the shape shown always matches the block shown.
- Every shape is in the item list on the right, searchable with `@gtnh_arch` or by name.

## Looks

- Cornice LH and RH had three corners whose lighting pointed the wrong way. Fixed in the model data; you won't see a difference in most light.
- A Plain Inner Corner Balustrade mirrored with a structure, a schematic or a copy-paste tool came out as a different corner. It mirrors right now.

## Shader packs

- **Glowing shapes and detail blocks cast their lamp's colour of light now, like the full lamp next to them.** With a shader pack that colours light (Complementary, Euphoria Patches and others), a red lamp cut into a shape or put into a detail block gave off plain warm light, because Iris only saw "a shape". Iris now gets the lamp's own block for the faces that glow, and the shape's plain material for everything else. 1.20.1 Forge already did this with Oculus; it works on every version with Iris now, including the older Iris 1.8.8 on Fabric 1.21.1.
- **Lamps the shader pack doesn't know cast their colour too.** Packs only know the lamps on their own list. A full-block lamp that is missing from it now counts as the listed lamp of the same mod with the closest colour, and a lamp inside a shape takes the closest listed lamp of any mod. It is the closest colour the pack has, not always the exact one.
- **Options: `config/gtnh_arch-client.toml`.** Turn the coloured light of shapes off, choose how unknown lamps are matched, or leave a mod's lamps alone. Until now only 1.20.1 Forge had this file; it is the same one. Changes count after reloading the shader pack.
- The report from `/rearch` names these options.

## Performance

- Very big builds with more than 8,000 different finished shapes redraw faster: the mod forgets the shapes it hasn't needed lately instead of all of them at once.
- With Distant Horizons or Voxy, the game kept a note of every shape you had seen after you teleported, flew or threw an ender pearl far away, until you left the world. Those notes are let go now.

# RE:Architecture Craft 1.8.0 (Minecraft 1.21.1)

Smooth curves with shader packs, a help menu, and a lot of fixes. Worlds and builds from 1.7.1 load as before.
**If you run a server, please update:** this version closes ways to copy items.

## New
- **A help menu: type `/rearch`.** It counts the shapes around you and says when something is wrong with one. It can draw
  every shape again, and copy a report (versions, loader, shaders, the shape you look at) to paste into a bug report.
- Shapes show up on maps, in the colour of their material.

## Shader packs
- **Round shapes are smooth with shader packs now.** With Iris or Oculus, columns, spheres and arches used to show every little strip they are made of. Big balls and columns built from several blocks have no line at the block borders anymore either.
- **Slopes and curves are no longer darker than the full blocks next to them.** The shape was shaded, and then the shader
  pack shaded it again. Packs that ask for Minecraft's old lighting keep the shape's own shading.
- The shading is right after switching or reloading a pack, without breaking blocks.

## Looks
- **Parts that stick out of their block are no longer black next to a full block,** like the top of a tall newel post in a railing.
- A roof ridge or valley next to a roof shape that stands another way up closes its end instead of leaving it open.
- The bars of the Triglyph Corner have their texture the same way round as the straight Triglyph.
- Fabric: round shapes look round as items too, not like three flat patches.
- **Parts that hang outside their block** (ridges, gable ends, cornices) had the last line of pixels stretched over them, so
  brick and grass-like textures turned into stripes. They show the whole texture now.
- The same for the narrow sides of several roof, window and arch shapes, and for roof tiles placed sideways or upside down.
- Overhangs, cornices and railings no longer lose faces next to a full block.

## Servers and survival
- **Fixed an endless way to copy detail pieces on servers with protected areas.** Detail pieces, face panels, the chisel, the hammer and the glow brush now ask whoever protects the place before they change anything.
- **Shapes in chests and inventories survive the move from a 1.20.1 world.** They used to turn into oak roof tiles that could not be placed. (This has to be installed before such a world is opened for the first time.)
- Broken or made-up data can no longer freeze the game with thousands of detail pieces in one block.
- **Two players at one bench can no longer get a shape for free,** and the bench only offers what it can make right now.

## Sawbench
- A double click gathers shapes, it does not saw.
- Spectators no longer cause an error by clicking a bench.

## Placing and breaking
- Breaking a shape the server protects (claims, spawn protection, out of reach) no longer leaves a stone roof tile on your
  screen.
- Breaking a shape and quickly placing a detail piece there shows the piece.
- Torches, ladders, fences and panes notice when the shape they touch is hammered or changed.
- A detail piece can no longer be placed inside a player, and no longer deletes deep snow.

## Other mods
- Effortless Building on Fabric: broken shapes keep their form and material (this never worked in the released file).
- Building Wands: older versions no longer take shapes as payment either.

## Stability
- **Fixed a crash when reloading resource packs** near connected glass.
- Shapes with broken or old data no longer crash the game or turn to air. A shape made of a block from a mod you removed stays.
- Detail blocks with very many pieces no longer lag when you look at them.
- The mod keeps fewer finished shapes in memory.
- **Fabric:** outlines of shapes are worked out the quick way now, as on the other loaders. The real game used the slow way.

# RE:Architecture Craft 1.7.1 (Minecraft 1.21.1)

Bug fixes, and shapes now behave like the block they are made of. Existing worlds and builds load as before.

## Changed
- **A shape is mined like its material:** the same time, the same tools, and it only drops with a tool that is good enough.
  A wooden roof wants an axe, an obsidian one a diamond pickaxe. Glass shapes still drop without Silk Touch. Shapes that an
  area tool takes along always drop.
- **Brushing the glow off makes a light go dark.** A glowstone shape without its glow used to give no light but still shone.
- **Stone with the Glow Brush looks like stone.** Shapes that are not made of a light block still light up everything
  around them, but no longer look like a lamp themselves, with and without shader packs. Lamps shine as before.

## Recipes and drops
- **The recipes work again.** The Sawbench, Chisel, Hammer, Glow Brush, Sawblade and Large Pulley could not be crafted
  and did not show up in JEI: Minecraft had renamed its data folders and the files were still in the old ones.
- The Sawbench and the Glaxx blocks drop themselves again, and the right tools dig them.
- The six recipes now unlock in the recipe book.

## Looks
- **Round shapes look round.** Spheres, pillars, arches and balusters had patches of light and dark with hard edges, and roofs
  were as bright as floors. They are shaded the way they were in GT: New Horizons.
- Flat sides next to a curve no longer show a fan of light and dark triangles.
- No more single wrong-coloured pixels along the edges of shapes.
- **No more diagonal crease across faces**, easiest to see on glowing cubes and next to light: shapes are now shaded
  like normal blocks.
- **No more wrong block for a moment when placing a shape.** It has its shape and material from the first frame, and it
  goes where the preview shows it.
- Parts of a face no longer go missing where two shapes touch.
- Leaves and other tinted materials have their colour in the hand, in the inventory and in the preview.
- Connected glass no longer joins up through a Face Panel.
- The Sawbench is shaded evenly.
- Switching between Fast and Fancy graphics updates shapes at once.

## Items
- Fixed two ways to get material for free (taking a shape from a Sawbench another player had just emptied, and chiselling
  a detail block made of two materials) and one to lose it (shift-clicking shapes into an almost full inventory).
- The Sawbench window closes when the bench is broken.
- A detail block with one piece left drops that piece, not a lookalike that does not stack.
- Detail blocks with very many pieces no longer crash the game.

## Copying buildings
- **Shapes turn and mirror with their building**: structure blocks, schematics, WorldEdit and Create contraptions. They used to keep
  their old direction.

## Other mods
- **Construction Wands Revived and Construction Sticks** (NeoForge) copy the shape you click, turned the same way and
  with its panels and glow, or place the shape in your other hand. They take exactly those shapes from your inventory,
  and undo gives them back.
- **Litematica and Forgematica:** the preview shows shapes with their real form, material and turn. Pick block and easy
  place ask for the exact shape, and the material list counts each kind of shape by itself. Pasting with commands needs
  the mod's NBT restore option.
- **Carry On:** a carried shape looks like itself in your hands.
- **JEI** lists every shape and shows what the Sawbench cuts. **Jade** shows the tool for a shape's material.
- **FTB Ultimine** takes only shapes of the same material along.
- **Not Enough Wands** (NeoForge) no longer swaps other blocks for blank shapes; its Building Wand copies shapes whole.
- **Building Wands** leaves shapes alone instead of taking and placing the wrong ones.
- **Effortless Building** places the shape you hold, and its undo gives whole shapes back.
- Machines that break blocks without asking for their data (GregTech's Block Breaker) no longer delete shapes.
- Wands and other tools that know only "a shape" no longer put a stone roof tile down and take any shape for it.
- Refined Storage's Constructor and the like place cover and strip pieces where they should instead of near the world's centre.

## Building Gadgets 2 (NeoForge)
- Copy, cut, paste, build and exchange keep the form, the material and the rotation of shapes, the gadget's preview shows
  them, and building takes exactly the shape it places from your inventory.

## Create
- Schematics keep the form and material of shapes, and the Schematicannon takes exactly the shape it places.
- Moving shapes have their own outline instead of a full cube, and turn on lying bearings too.

## Fabric
- Breaking one piece off a detail block no longer turns the rest into a stone roof tile for a moment.
- Claim and protection mods now have their say before a piece is broken off a detail block.
- Reloading resource packs updates shapes.

## Distant Horizons
- Shapes in chunks you have just left keep their material in the far view more often. An unsupported version of Distant
  Horizons no longer stops the game from starting.

# RE:Architecture Craft 1.7.0 (Minecraft 1.21.1)

First version for Minecraft 1.21.1, on NeoForge and Fabric. Everything in the 1.20.1 release below applies, with these differences on 1.21.1 for now:
- No shader extras yet (generated emission maps, light pieces for shader packs, unlisted lamps): those were written for Embeddium + Oculus on 1.20.1.
- No client config file (it only held the shader options).
- Shapes in item form keep their material in the item's data components; worlds from 1.20.1 are not tested.

## Far-distance renderers
- **Distant Horizons:** shapes show their material in LODs (as a full block of that material) instead of grey stone.

## Fabric fixes
- Shapes now sound like their material (walking, placing, mining and breaking) instead of always stone.
- Breaking and mining particles of shapes show their material.

## Performance
- Chunks with many shapes build several times faster: which faces two touching shapes hide from each other is now
  worked out once per pair of shapes and kept, instead of again for every block on every chunk update (about 4x less
  work per shape in our test wall).

## 1.20.1 notes

GTNH ArchitectureCraft Shapes is now **RE:Architecture Craft**: ArchitectureCraft, rebuilt for modern Minecraft.
Same mod, same blocks and items: existing worlds and builds load as before.

## New
- **Fabric.** The mod now runs on Fabric 1.20.1 (needs Fabric API). Shapes, the Sawbench, Face Panels, tools and
  connected glass all work as on Forge. With Sodium, also install **Indium** so shapes are drawn.
- **NeoForge.** The Forge file also runs on NeoForge 1.20.1.

## Fixes
- The game no longer crashes on first start on NeoForge and older Forge 47 versions while making the config file.

## Fabric for now
The shader extras (generated emission maps, light pieces tagged for shader packs, unlisted lamps) and Embeddium's
lighting are Forge-only so far.

# GTNH ArchitectureCraft Shapes 1.6.0

## New
- **Face Panels.** Make them at the Sawbench ("Other" page, 16 per block)
  and use one on a face of a shape to cover that side with the panel's material. Each of the six sides can carry its
  own panel, so six cover a shape completely. Use a different panel on a covered side to swap it; sneak + Chisel
  takes a panel off. Panels turn with the shape and stay on when it is broken and placed again. They go on shapes
  with flat faces (roofs, slopes, slabs, stairs, cornices, plain balustrades...), not on round shapes, window frames,
  detail blocks or carpenter's blocks. A panel made from a light block glows and switches the shape's light on.
- **Outlines and collision follow the real shape.** Every Sawbench shape (spheres, cylinders, pillars, capitals,
  arches, cornices, banisters...) now has a selection outline and collider that match what you see, in 1/16-block
  steps, instead of a few coarse boxes. Slopes and roofs are smooth to walk up.

## Shader packs (Embeddium + Oculus)
- Light pieces of a shape glow under shader packs while the shape's glow is on (Glow Brush); the rest of the shape
  stays unlit, and with glow off the whole shape is an ordinary block to the shader.
- No more flickering or view-dependent light next to shapes that mix light and plain materials.
- The placement preview is see-through under shader packs (it was a solid glowing block).
- Light blocks of other mods that ship no LabPBR emission map get one generated, so packs that read LabPBR light
  their textures in their own colour, on full blocks and on shapes.
- Full-block lamps that a shader pack does not list are passed to it as the closest-coloured listed lamp of the same
  mod, so they cast coloured light too.
- These can be tuned or switched off in `config/gtnh_arch-client.toml`.

## Fixes
- A shape's light goes out when its last light material is removed or swapped.
