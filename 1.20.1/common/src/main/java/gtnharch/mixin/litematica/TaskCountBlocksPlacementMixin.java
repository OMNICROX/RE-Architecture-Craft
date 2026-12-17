package gtnharch.mixin.litematica;

import fi.dy.masa.litematica.scheduler.tasks.TaskCountBlocksPlacement;
import fi.dy.masa.litematica.world.WorldSchematic;
import gtnharch.client.Schematics;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** the material list of a placed schematic: a shape that is already built only counts when it is the right one */
@Mixin(value = TaskCountBlocksPlacement.class, remap = false)
public abstract class TaskCountBlocksPlacementMixin {
   @Redirect(method = "countAtPosition", at = @At(value = "INVOKE", remap = true,
      target = "Lfi/dy/masa/litematica/world/WorldSchematic;getBlockState(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/block/state/BlockState;"))
   private BlockState gtnharch$wanted(WorldSchematic level, BlockPos pos) {
      return Schematics.count(level, pos);
   }

   @Redirect(method = "countAtPosition", at = @At(value = "INVOKE", remap = true,
      target = "Lnet/minecraft/client/multiplayer/ClientLevel;getBlockState(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/block/state/BlockState;"))
   private BlockState gtnharch$built(ClientLevel level, BlockPos pos) {
      return Schematics.count(level, pos);
   }
}
