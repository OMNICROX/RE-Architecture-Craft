package gtnharch.fabric.mixin.voxy;

import com.llamalad7.mixinextras.sugar.Local;
import gtnharch.compat.VoxyCompat;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** Voxy (optional): hands Voxy chunk sections whose shapes are swapped for their materials, see {@link VoxyCompat}. */
@Pseudo
@Mixin(targets = "me.cortex.voxy.common.world.service.VoxelIngestService", remap = false)
public class VoxyIngestMixin {
   @ModifyArg(
      method = "enqueueIngest",
      at = @At(
         value = "INVOKE",
         target = "Lme/cortex/voxy/common/world/service/VoxelIngestService$IngestSection;<init>(IIILme/cortex/voxy/common/world/WorldEngine;Lnet/minecraft/world/level/chunk/LevelChunkSection;Lnet/minecraft/world/level/chunk/DataLayer;Lnet/minecraft/world/level/chunk/DataLayer;)V"
      ),
      index = 4,
      require = 0
   )
   private LevelChunkSection gtnharch$shapeMaterials(LevelChunkSection section, @Local(argsOnly = true) LevelChunk chunk) {
      return VoxyCompat.withMaterials(chunk, section);
   }
}
