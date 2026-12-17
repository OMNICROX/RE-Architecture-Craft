package gtnharch.neoforge.mixin.effortless;

import gtnharch.ShapeItem;
import gtnharch.ShapeItems;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** a blank shape (its randomizer tool only keeps "a shape") is nothing to build with */
@Pseudo
@Mixin(targets = "neoforge.nl.requios.effortlessbuilding.buildpipeline.BuildPipeline", remap = false)
public abstract class BuildPipelineMixin {
   @Inject(method = "isBuildTriggerItem", at = @At("HEAD"), cancellable = true)
   private static void gtnharch$noBlankShapes(ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
      if (stack.getItem() instanceof ShapeItem && ShapeItems.dataOf(stack) == null) {
         cir.setReturnValue(false);
      }
   }
}
