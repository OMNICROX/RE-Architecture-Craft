package gtnharch.neoforge.mixin;

/** Effortless Building */
public final class EffortlessMixins extends OptionalMixins {
   private static final String[][] NEEDED = {
      {"utilities.UndoManager", "recordOperation", ""}, {"buildpipeline.BuildPipeline", "isBuildTriggerItem(Lnet/minecraft/world/item/ItemStack;)", ""},
      {"network.PacketHandler", "handleBreakBuildMode",
         "Lnet/minecraft/world/level/block/Block;getDrops(Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/entity/BlockEntity;Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/item/ItemStack;)Ljava/util/List;"},
      {"network.PacketHandler", "handlePlaceBuildMode",
         "Lnet/minecraft/world/level/block/Block;getDrops(Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/entity/BlockEntity;Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/item/ItemStack;)Ljava/util/List;"}
   };

   public EffortlessMixins() {
      super("effortlessbuilding", "neoforge.nl.requios.effortlessbuilding.", NEEDED);
   }
}
