package gtnharch.fabric.mixin;

/** Litematica */
public final class LitematicaMixins extends ModMixins {
   private static final String[][] NEEDED = {
      {"litematica.render.schematic.BlockModelRendererSchematic", "renderModel", ""}, {"litematica.materials.MaterialCache", "getItemForStateFromWorld", ""},
      {"litematica.util.EntityUtils", "getUsedHandForItem", ""}, {"malilib.util.ItemType", "checkNBT", ""}, {"malilib.util.ItemType", "equals", "checkNBT"},
      {"litematica.materials.MaterialListHudRenderer", "renderLookedAtBlockInInventory",
         "Lfi/dy/masa/litematica/world/WorldSchematic;getBlockState(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/block/state/BlockState;|Lfi/dy/masa/litematica/world/WorldSchematic;method_8320("},
      {"litematica.materials.MaterialListUtils", "createMaterialListFor",
         "Lfi/dy/masa/litematica/schematic/container/LitematicaBlockStateContainer;get("},
      {"litematica.render.schematic.ChunkRendererSchematicVbo", "renderBlocksAndOverlay",
         "Lnet/minecraft/client/renderer/ItemBlockRenderTypes;getChunkRenderType(Lnet/minecraft/world/level/block/state/BlockState;)Lnet/minecraft/client/renderer/RenderType;|Lnet/minecraft/class_4696;method_23679("},
      {"litematica.render.schematic.ChunkRendererSchematicVbo", "renderOverlay",
         "Lfi/dy/masa/litematica/render/schematic/WorldRendererSchematic;getModelForState("},
      {"litematica.scheduler.tasks.TaskCountBlocksArea", "countAtPosition",
         "Lnet/minecraft/client/multiplayer/ClientLevel;getBlockState(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/block/state/BlockState;|Lnet/minecraft/class_638;method_8320("},
      {"litematica.scheduler.tasks.TaskCountBlocksPlacement", "countAtPosition",
         "Lfi/dy/masa/litematica/world/WorldSchematic;getBlockState(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/block/state/BlockState;|Lfi/dy/masa/litematica/world/WorldSchematic;method_8320("},
      {"litematica.scheduler.tasks.TaskCountBlocksPlacement", "countAtPosition",
         "Lnet/minecraft/client/multiplayer/ClientLevel;getBlockState(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/block/state/BlockState;|Lnet/minecraft/class_638;method_8320("},
      {"litematica.util.WorldUtils", "doEasyPlaceAction",
         "Lnet/minecraft/client/multiplayer/MultiPlayerGameMode;useItemOn(Lnet/minecraft/client/player/LocalPlayer;Lnet/minecraft/world/InteractionHand;Lnet/minecraft/world/phys/BlockHitResult;)Lnet/minecraft/world/InteractionResult;|Lnet/minecraft/class_636;method_2896("},
      {"litematica.util.WorldUtils", "doEasyPlaceAction",
         "Lnet/minecraft/world/level/Level;getBlockState(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/block/state/BlockState;|Lnet/minecraft/class_1937;method_8320("},
      {"litematica.util.WorldUtils", "placementRestrictionInEffect",
         "Lnet/minecraft/world/level/Level;getBlockState(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/block/state/BlockState;|Lnet/minecraft/class_1937;method_8320("}
   };

   public LitematicaMixins() {
      super("litematica", "fi.dy.masa.", NEEDED);
   }
}
