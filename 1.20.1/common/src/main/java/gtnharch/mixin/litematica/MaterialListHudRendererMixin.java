package gtnharch.mixin.litematica;

import fi.dy.masa.litematica.materials.MaterialListHudRenderer;
import fi.dy.masa.litematica.world.WorldSchematic;
import gtnharch.client.Schematics;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** the item of the looked at block, marked in an open inventory: kept until the block state changes */
@Mixin(value = MaterialListHudRenderer.class, remap = false)
public abstract class MaterialListHudRendererMixin {
   @Redirect(method = "renderLookedAtBlockInInventory", at = @At(value = "INVOKE", remap = true,
      target = "Lfi/dy/masa/litematica/world/WorldSchematic;getBlockState(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/block/state/BlockState;"))
   private static BlockState gtnharch$lookedAt(WorldSchematic level, BlockPos pos) {
      return Schematics.count(level, pos);
   }
}
