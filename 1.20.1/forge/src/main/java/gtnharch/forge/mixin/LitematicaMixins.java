package gtnharch.forge.mixin;

/** Forgematica, the Forge port of Litematica */
public final class LitematicaMixins extends OptionalMixins {
   private static final String[][] NEEDED = {
      {"litematica.render.schematic.BlockModelRendererSchematic", "renderModel", ""}, {"litematica.materials.MaterialCache", "getItemForStateFromWorld", ""},
      {"litematica.util.EntityUtils", "getUsedHandForItem", ""}, {"malilib.util.ItemType", "checkNBT", ""}, {"malilib.util.ItemType", "equals", "checkNBT"},
      {"litematica.materials.MaterialListHudRenderer", "renderLookedAtBlockInInventory",
         "Lfi/dy/masa/litematica/world/WorldSchematic;getBlockState(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/block/state/BlockState;|Lfi/dy/masa/litematica/world/WorldSchematic;m_8055_("},
      {"litematica.materials.MaterialListUtils", "createMaterialListFor",
         "Lfi/dy/masa/litematica/schematic/container/LitematicaBlockStateContainer;get("},
      {"litematica.render.schematic.ChunkRendererSchematicVbo", "renderBlocksAndOverlay",
         "Lnet/minecraft/client/renderer/ItemBlockRenderTypes;getChunkRenderType(Lnet/minecraft/world/level/block/state/BlockState;)Lnet/minecraft/client/renderer/RenderType;|Lnet/minecraft/client/renderer/ItemBlockRenderTypes;m_109282_("},
      {"litematica.render.schematic.ChunkRendererSchematicVbo", "renderOverlay",
         "Lfi/dy/masa/litematica/render/schematic/WorldRendererSchematic;getModelForState("},
      {"litematica.scheduler.tasks.TaskCountBlocksArea", "countAtPosition",
         "Lnet/minecraft/client/multiplayer/ClientLevel;getBlockState(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/block/state/BlockState;|Lnet/minecraft/client/multiplayer/ClientLevel;m_8055_("},
      {"litematica.scheduler.tasks.TaskCountBlocksPlacement", "countAtPosition",
         "Lfi/dy/masa/litematica/world/WorldSchematic;getBlockState(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/block/state/BlockState;|Lfi/dy/masa/litematica/world/WorldSchematic;m_8055_("},
      {"litematica.scheduler.tasks.TaskCountBlocksPlacement", "countAtPosition",
         "Lnet/minecraft/client/multiplayer/ClientLevel;getBlockState(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/block/state/BlockState;|Lnet/minecraft/client/multiplayer/ClientLevel;m_8055_("},
      {"litematica.util.WorldUtils", "doEasyPlaceAction",
         "Lnet/minecraft/client/multiplayer/MultiPlayerGameMode;useItemOn(Lnet/minecraft/client/player/LocalPlayer;Lnet/minecraft/world/InteractionHand;Lnet/minecraft/world/phys/BlockHitResult;)Lnet/minecraft/world/InteractionResult;|Lnet/minecraft/client/multiplayer/MultiPlayerGameMode;m_233732_("},
      {"litematica.util.WorldUtils", "doEasyPlaceAction",
         "Lnet/minecraft/world/level/Level;getBlockState(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/block/state/BlockState;|Lnet/minecraft/world/level/Level;m_8055_("},
      {"litematica.util.WorldUtils", "placementRestrictionInEffect",
         "Lnet/minecraft/world/level/Level;getBlockState(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/block/state/BlockState;|Lnet/minecraft/world/level/Level;m_8055_("}
   };

   public LitematicaMixins() {
      super("forgematica", "fi.dy.masa.", NEEDED);
   }
}
