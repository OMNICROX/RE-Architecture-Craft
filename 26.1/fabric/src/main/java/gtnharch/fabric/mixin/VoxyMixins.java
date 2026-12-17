package gtnharch.fabric.mixin;

/** Voxy */
public final class VoxyMixins extends ModMixins {
   private static final String[][] NEEDED = {
      {"VoxelIngestService", "enqueueIngest",
         "Lme/cortex/voxy/common/world/service/VoxelIngestService$IngestSection;<init>(IIILme/cortex/voxy/common/world/WorldEngine;Lnet/minecraft/world/level/chunk/LevelChunkSection;Lnet/minecraft/world/level/chunk/DataLayer;Lnet/minecraft/world/level/chunk/DataLayer;)V"}
   };

   public VoxyMixins() {
      super("voxy", "me.cortex.voxy.common.world.service.", NEEDED);
   }
}
