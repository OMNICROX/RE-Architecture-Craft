package gtnharch.mixin.litematica;

import fi.dy.masa.litematica.materials.MaterialCache;
import gtnharch.client.Schematics;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** the item for a block: kept by block state, so never for a shape */
@Mixin(MaterialCache.class)
public abstract class MaterialCacheMixin {
   @Inject(method = "getItemForStateFromWorld(Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Z)Lnet/minecraft/world/item/ItemStack;", at = @At("HEAD"), cancellable = true)
   private void gtnharch$shape(BlockState state, Level level, BlockPos pos, boolean build, CallbackInfoReturnable<ItemStack> cir) {
      ItemStack item = Schematics.item(level, pos, state, Minecraft.getInstance().player);
      if (item != null) {
         cir.setReturnValue(item);
      }
   }
}
