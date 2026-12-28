package gtnharch.mixin.iris;

import gtnharch.client.CurveNormals;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Remembers the corners of a face of a shape for {@link CurveNormals}, and gives Iris the face's material ({@link gtnharch.client.IrisIds}). */
@Pseudo
@Mixin(targets = "net.caffeinemc.mods.sodium.client.render.chunk.compile.pipeline.BlockRenderer", remap = false)
public abstract class SodiumQuadMixin {
   @Inject(method = "processQuad", at = @At("HEAD"), remap = false, require = 0)
   private void gtnh_arch$hold(@Coerce Object quad, CallbackInfo ci) {
      CurveNormals.hold(this, quad);
      gtnharch.client.IrisIds.before(this, quad);
   }

   @Inject(method = "processQuad", at = @At("RETURN"), remap = false, require = 0)
   private void gtnh_arch$drop(@Coerce Object quad, CallbackInfo ci) {
      CurveNormals.drop();
      gtnharch.client.IrisIds.after(this);
   }
}
