# RE:Architecture Craft
OUTDATED

[![Discord](https://img.shields.io/badge/Discord-Nation%20of%20Awesome-5865F2?logo=discord&logoColor=white)](https://discord.gg/a8VRt3jmuT)

ArchitectureCraft, rebuilt for modern Minecraft. The full shape set from GT: New Horizons (roof tiles, slopes, curves, windows, pillars and more), rendered just like it looks in 1.7.10, on Forge, NeoForge and Fabric, from Minecraft 1.20.1 up to 26.3.

Formerly **GTNH ArchitectureCraft Shapes**: same mod id (`gtnh_arch`), so worlds and builds carry over.

## Features
- **The full GTNH shape set:** roofs, slope tiles, double roofs, curves, spheres, arches, windows, pillars, cornices, railings
- **Sawbench** with the original shape menu, plus Hammer, Chisel and Glow Brush
- **Any block as material:** shapes take the look of the block you cut them from, can be waterlogged, and can glow
- **Face Panels:** thin covers that give one side of a shape a different material. Up to six per shape, one for each side, so you can re-skin a whole block. Panels made from light blocks glow
- **Outlines and collision that match the shape:** every shape is selected and collided with as you see it, in 1/16-block steps, and slopes are smooth to walk up
- **Connected glass and borderless glass** in all 16 colours
- **Fast:** shapes are baked into chunks, and the work per shape is cached, so big builds stay smooth
- **Far-distance renderers:** in Distant Horizons (and Voxy on Fabric 26.x) a shape far away shows as a block of its material instead of grey stone
- **Sounds follow the material:** a wooden roof sounds like wood, a stone one like stone, on every loader

## Versions and loaders

| Minecraft | Forge | NeoForge | Fabric | Java |
| --- | --- | --- | --- | --- |
| 1.20.1 | ✓ (`forge` file, also runs on NeoForge 47.1) | via the `forge` file | ✓ | 17 |
| 1.21.1 | | ✓ | ✓ | 21 |
| 26.1.2 | | ✓ | ✓ | 25 |
| 26.2 | | ✓ | ✓ | 25 |
| 26.3 | | ✓ | ✓ | 25 |
| 26.4 | | ✓ | ✓ | 25 |

Install on both client and server. Fabric needs Fabric API.

**Sodium:** works on every version. On 1.20.1 Fabric, also install Indium; on 1.21.1 and newer nothing extra is needed. On 1.20.1 Forge, Embeddium works the same way.

## Shader packs
Works with and without shaders everywhere. On **1.20.1 Forge / NeoForge with Embeddium + Oculus** there is extra shader support:
- Light pieces of a shape glow, the rest of the shape does not, and the Glow Brush turns a shape's light on and off
- Light blocks from other mods get emission maps generated for them, so shader packs that read LabPBR light them in their own colour, as full blocks and as shapes
- Lamps a shader pack does not know are matched to the closest-coloured lamp it does know, so they cast coloured light too
- See-through placement preview

Tested with Complementary Unbound + Euphoria Patches, Solas, AstraLex and Sildur's Vibrant. Everything shader-related can be tuned or switched off in `config/gtnh_arch-client.toml`. The shader extras are not in the other versions yet.

## Credits
Based on ArchitectureCraft by gcewing (MIT), maintained by TridentMC, with shapes from the GTNH contributors.

## Original project
This is an unofficial port of ArchitectureCraft, originally created by gcewing and released under the MIT License.

- Original mod (CurseForge): https://www.curseforge.com/minecraft/mc-mods/architecturecraft-tridev
- Original source code: https://github.com/TridentMC/ArchitectureCraft
- Modrinth: https://modrinth.com/mod/architecture-craft

The shape set is based on the version shipped in GregTech: New Horizons. Not affiliated with or endorsed by the original authors or the GTNH team.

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
`main.update.bugfix`: 1.7.0 is an update with new features, 1.7.1 would be bug fixes only. Each folder has its own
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
