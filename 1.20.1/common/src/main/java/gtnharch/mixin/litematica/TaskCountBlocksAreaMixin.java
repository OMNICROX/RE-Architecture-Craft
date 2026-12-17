package gtnharch.mixin.litematica;

import fi.dy.masa.litematica.scheduler.tasks.TaskCountBlocksArea;
import gtnharch.client.Schematics;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** the material list of an area of the world */
@Mixin(value = TaskCountBlocksArea.class, remap = false)
public abstract class TaskCountBlocksAreaMixin {
   @Redirect(method = "countAtPosition", at = @At(value = "INVOKE", remap = true,
      target = "Lnet/minecraft/client/multiplayer/ClientLevel;getBlockState(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/block/state/BlockState;"))
   private BlockState gtnharch$count(ClientLevel level, BlockPos pos) {
      return Schematics.count(level, pos);
   }
}
