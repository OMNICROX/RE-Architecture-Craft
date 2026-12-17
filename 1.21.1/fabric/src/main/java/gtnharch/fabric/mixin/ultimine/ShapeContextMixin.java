package gtnharch.fabric.mixin.ultimine;

import gtnharch.ShapeBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** every shape is the same block to it; only shapes of one material are mined together */
@Pseudo
@Mixin(targets = "dev.ftb.mods.ftbultimine.api.shape.ShapeContext", remap = false)
public abstract class ShapeContextMixin {
   @Shadow
   @Final
   private ServerPlayer player;
   @Shadow
   @Final
   private BlockPos origPos;

   @Inject(method = {"check(Lnet/minecraft/core/BlockPos;)Z", "check(Lnet/minecraft/class_2338;)Z"}, at = @At("HEAD"), cancellable = true)
   private void gtnharch$sameMaterial(BlockPos checked, CallbackInfoReturnable<Boolean> cir) {
      if (!ShapeBlock.sameMaterial(this.player.level(), this.origPos, checked)) {
         cir.setReturnValue(false);
      }
   }
}
