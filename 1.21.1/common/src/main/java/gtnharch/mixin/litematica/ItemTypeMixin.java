package gtnharch.mixin.litematica;

import fi.dy.masa.malilib.util.ItemType;
import gtnharch.ShapeItem;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** an entry of a material list: these leave out an item's data, but that is what tells one shape from another */
@Mixin(value = ItemType.class, remap = false)
public abstract class ItemTypeMixin {
   @Shadow
   private ItemStack stack;

   @Inject(method = "checkNBT", at = @At("HEAD"), cancellable = true)
   private void gtnharch$shape(CallbackInfoReturnable<Boolean> cir) {
      if (this.stack.getItem() instanceof ShapeItem) {
         cir.setReturnValue(true);
      }
   }
}
