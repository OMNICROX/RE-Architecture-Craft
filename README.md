# RE:Architecture Craft

[![Discord](https://img.shields.io/badge/Discord-Nation%20of%20Awesome-5865F2?logo=discord&logoColor=white)](https://discord.gg/a8VRt3jmuT)

ArchitectureCraft, rebuilt for modern Minecraft. The full shape set from GT: New Horizons (roof tiles, slopes, curves, windows, pillars and more), rendered just like it looks in 1.7.10, on Forge, NeoForge and Fabric, from Minecraft 1.20.1 up to 26.4.1.

Formerly **GTNH ArchitectureCraft Shapes**: same mod id (`gtnh_arch`), so worlds and builds carry over.

## Features
- **The full GTNH shape set:** roofs, slope tiles, double roofs, curves, spheres, arches, windows, pillars, cornices, railings
- **Sawbench** with the original shape menu, plus Hammer, Chisel and Glow Brush
- **Any block as material:** shapes take the look of the block you cut them from, can be waterlogged, and can glow
- **Face Panels:** thin covers that give one side of a shape a different material. Up to six per shape, one for each side, so you can re-skin a whole block. Panels made from light blocks glow
- **Outlines and collision that match the shape:** every shape is selected and collided with as you see it, in 1/16-block steps, and slopes are smooth to walk up
- **Connected glass and borderless glass** in all 16 colours
- **Recipe viewers:** look up any block in JEI, EMI or NEI Rewrite to see every shape the Sawbench cuts from it, or look up a shape to see how it is made (from 1.8.1)
- **Help menu:** `/rearch` counts the shapes around you, checks them, draws them again and copies a report for bug reports
- **Fast:** shapes are baked into chunks, and the work per shape is cached, so big builds stay smooth
- **Far-distance renderers:** in Distant Horizons (and Voxy on Fabric 26.1 to 26.3) a shape far away shows as a block of its material instead of grey stone
- **Building Gadgets 2** (Forge 1.20.1, NeoForge 1.21.1 and 26.1): copying, pasting, building and exchanging keep the form and material of shapes
- **Sounds follow the material:** a wooden roof sounds like wood, a stone one like stone, on every loader

## Versions and loaders

| Minecraft | Forge | NeoForge | Fabric | Java |
| --- | --- | --- | --- | --- |
| 1.20.1 | ✓ (`forge` file, also runs on NeoForge 47.1) | via the `forge` file | ✓ | 17 |
| 1.21.1 | | ✓ | ✓ | 21 |
| 26.1.2 | | ✓ | ✓ | 25 |
| 26.2 | | ✓ | ✓ | 25 |
| 26.3 | | ✓ | ✓ | 25 |
| 26.4 and 26.4.1 | | ✓ | ✓ | 25 |

Install on both client and server. Fabric needs Fabric API.

**Sodium:** works on every version. On 1.20.1 Fabric, also install Indium; on 1.21.1 and newer nothing extra is needed. On 1.20.1 Forge, Embeddium works the same way.

## Shader packs
Works with and without shaders everywhere, and round shapes are smooth with them on every version (Iris 1.7.0 or newer on 1.20.1 and 1.8.0 or newer after that, Oculus 1.7.0 or newer). With a shader pack that colours light, on every version and loader:
- A lamp cut into a shape or put into a detail block casts the colour of its lamp, like the full lamp next to it (from 1.8.1)
- Lamps a shader pack does not know are matched to the closest-coloured lamp it does know, so they cast coloured light too (from 1.8.1; 1.20.1 Forge had this for full blocks before)

Only on **1.20.1 Forge / NeoForge with Embeddium + Oculus**: light blocks from other mods get emission maps generated for them, so shader packs that read LabPBR light them in their own colour, as full blocks and as shapes. The placement preview is see-through there too.

Tested with Complementary Unbound + Euphoria Patches, Solas, AstraLex and Sildur's Vibrant. Everything shader-related can be tuned or switched off in `config/gtnh_arch-client.toml`.

## Credits
I ported this, but the ideas and the shapes come from people who did an amazing job long before me. Huge thanks to all of them.

- **Greg Ewing (gcewing)** made the original [ArchitectureCraft](https://www.csse.canterbury.ac.nz/greg.ewing/minecraft/mods/ArchitectureCraft), which started out as Greg's Blocks. The Sawbench, the tools and the whole idea of cutting any block into a shape are his. He also released it under the MIT license, which is the only reason a port like this can exist.
- **darkevilmac and TridentMC** picked the mod up, brought it to 1.12 and kept it alive. If you play that version, go use [theirs](https://www.curseforge.com/minecraft/mc-mods/architecturecraft-tridev).
- **The GT: New Horizons team** kept the 1.7.10 version going and made it what I fell in love with. This port is based on [their version](https://github.com/GTNewHorizons/ArchitectureCraft).
  - **Sampsa** added the long slopes
  - **Superfrogman98** made the Glow Brush, the double slope and more roof shapes
  - **Imgood** added the glow shapes
  - **Jimbno** reworked older shapes
  - **Chi**, **David Lindström** and **Benflex1** worked on the lighting and shader support
  - **Dream-Master**, **Jason Mitchell**, **Eldrinn-Elantey**, **Wilhelm Schuster** and everyone else who fixed bugs and kept it running

If you like this mod, go check out their work too. This is an unofficial port and none of them are involved in it, so please send bugs to me and not to them.

Original source code: https://github.com/TridentMC/ArchitectureCraft. ArchitectureCraft is MIT licensed, Copyright (c) 2016 gcewing.

## Building
Each Minecraft version is its own Gradle project in its own folder: `1.20.1/`, `1.21.1/`, `26.1/`, `26.2/`, `26.3/`, `26.4/`.
Run `./gradlew build` inside a folder (Java 17 for 1.20.1, 21 for 1.21.1, 25 for 26.x). The jars land in
`<loader>/build/libs/`, named `gtnh_arch-<loader>-<minecraft>-<version>.jar`.

Inside every folder:
- `common/`: everything that is the same on every loader, compiled against plain Minecraft (Mojang names).
- `forge/` or `neoforge/`, and `fabric/`: the loader layers (ModDevGradle and Loom).
- `devtest/`: a small test mod for the dev client only (`GTNH_ARCH_DEVTEST=1 ./gradlew :fabric:runClient`): it
  checks rendering, the sawbench screen and the creative tab, and times the per-shape work.

## Changes
`main.update.bugfix`: 1.8.0 is an update with something new, 1.8.1 would be bug fixes only. Each folder has its own
`CHANGELOG.md`; every version is also a [release](../../releases) with its jars.

## License
MIT, see [LICENSE](LICENSE).

## Community
Questions, bug reports, suggestions and the Apex Ascension server all live on the Discord: [join here](https://discord.gg/a8VRt3jmuT).
Bug reports are also welcome as GitHub issues: please say which Minecraft version and loader.

## The Apex mods

| Mod | Job |
| --- | --- |
| [Apex Lib](https://github.com/OMNICROX/ApexLib) | Shared code for the mods below. Does nothing on its own. |
| [GregTech Apex Additions](https://github.com/OMNICROX/GregTech-Apex-Additions) | GregTech content: machines, materials, GTNH-style multiblocks. |
| [Apex Core](https://github.com/OMNICROX/ApexCore) | The pack's own recipe changes and integrations, moved out of KubeJS. |
| [Apex Guide](https://github.com/OMNICROX/ApexGuide) | The in-game guidebook. |
| [RE:Architecture Craft](https://github.com/OMNICROX/RE-Architecture-Craft) | ArchitectureCraft, rebuilt: Sawbench shapes for building (Forge, NeoForge, Fabric; 1.20.1 to 26.4). |
