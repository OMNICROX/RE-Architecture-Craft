package gtnharch.fabric.mixin;

/** Effortless Building */
public final class EffortlessMixins extends ModMixins {
   private static final String[][] NEEDED = {
      {"utilities.UndoManager", "recordOperation", ""}, {"buildpipeline.BuildPipeline", "isBuildTriggerItem", ""},
      {"network.PacketHandler", "handleBreakBuildMode",
         "Lnet/minecraft/world/level/block/Block;getDrops(Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/entity/BlockEntity;Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/item/ItemStack;)Ljava/util/List;|Lnet/minecraft/class_2248;method_9609("},
      {"network.PacketHandler", "handlePlaceBuildMode",
         "Lnet/minecraft/world/level/block/Block;getDrops(Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/entity/BlockEntity;Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/item/ItemStack;)Ljava/util/List;|Lnet/minecraft/class_2248;method_9609("}
   };

   public EffortlessMixins() {
      super("effortlessbuilding", "fabric.nl.requios.effortlessbuilding.", NEEDED);
   }
}
