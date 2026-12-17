package gtnharch.neoforge.mixin;

/** Forgematica, the NeoForge port of Litematica */
public final class LitematicaMixins extends OptionalMixins {
   private static final String[][] NEEDED = {
      {"litematica.materials.MaterialCache", "getItemForStateFromWorld", ""}, {"litematica.util.EntityUtils", "getUsedHandForItem", ""},
      {"malilib.util.data.ItemType", "checkNBT", ""}, {"malilib.util.data.ItemType", "equals", "checkNBT"},
      {"litematica.materials.MaterialListHudRenderer", "renderLookedAtBlockInInventory",
         "Lfi/dy/masa/litematica/world/WorldSchematic;getBlockState(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/block/state/BlockState;"},
      {"litematica.materials.MaterialListUtils", "createMaterialListFor",
         "Lfi/dy/masa/litematica/schematic/container/LitematicaBlockStateContainer;get(III)Lnet/minecraft/world/level/block/state/BlockState;"},
      {"litematica.render.schematic.ChunkRendererSchematicVbo", "renderOverlay",
         "Lfi/dy/masa/litematica/render/IWorldSchematicRenderer;getModelParts(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/util/RandomSource;)Ljava/util/List;"},
      {"litematica.render.schematic.WorldRendererSchematic", "renderBlock",
         "Lfi/dy/masa/litematica/render/schematic/WorldRendererSchematic;getModelForState(Lnet/minecraft/world/level/block/state/BlockState;)Lnet/minecraft/client/renderer/block/dispatch/BlockStateModel;"},
      {"litematica.scheduler.tasks.TaskCountBlocksArea", "countAtPosition",
         "Lnet/minecraft/client/multiplayer/ClientLevel;getBlockState(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/block/state/BlockState;"},
      {"litematica.scheduler.tasks.TaskCountBlocksPlacement", "countAtPosition",
         "Lfi/dy/masa/litematica/world/WorldSchematic;getBlockState(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/block/state/BlockState;"},
      {"litematica.scheduler.tasks.TaskCountBlocksPlacement", "countAtPosition",
         "Lnet/minecraft/client/multiplayer/ClientLevel;getBlockState(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/block/state/BlockState;"},
      {"litematica.util.EasyPlaceUtils", "handleEasyPlace",
         "Lnet/minecraft/client/multiplayer/MultiPlayerGameMode;useItemOn(Lnet/minecraft/client/player/LocalPlayer;Lnet/minecraft/world/InteractionHand;Lnet/minecraft/world/phys/BlockHitResult;)Lnet/minecraft/world/InteractionResult;"},
      {"litematica.util.WorldUtils", "doEasyPlaceAction",
         "Lnet/minecraft/client/multiplayer/MultiPlayerGameMode;useItemOn(Lnet/minecraft/client/player/LocalPlayer;Lnet/minecraft/world/InteractionHand;Lnet/minecraft/world/phys/BlockHitResult;)Lnet/minecraft/world/InteractionResult;"}
   };

   public LitematicaMixins() {
      super("forgematica", "fi.dy.masa.", NEEDED);
   }
}
