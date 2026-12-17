package gtnharch.mixin.iris;

import gtnharch.client.CurveNormals;
import org.joml.Vector3f;
import org.joml.Vector4f;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Gives the corners of round shapes their own directions back, see {@link CurveNormals}. */
@Pseudo
@Mixin(targets = "net.irisshaders.iris.vertices.sodium.terrain.XHFPTerrainVertex", remap = false)
public abstract class IrisTerrainMixin {
   @Shadow @Final
   private Vector3f normal;
   @Shadow @Final
   private Vector4f tangent;
   @Shadow @Final
   private int normalOffset;
   @Shadow @Final
   private int stride;

   @Inject(method = "write", at = @At("RETURN"), remap = false, require = 0)
   private void gtnh_arch$corners(CallbackInfoReturnable<Long> cir) {
      CurveNormals.written(cir.getReturnValueJ(), this.stride, this.normalOffset, this.normal, this.tangent, this.getClass());
   }
}
