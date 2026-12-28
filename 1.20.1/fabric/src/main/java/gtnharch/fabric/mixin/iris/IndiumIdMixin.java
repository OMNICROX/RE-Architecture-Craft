package gtnharch.fabric.mixin.iris;

import gtnharch.fabric.client.IrisIndiumIds;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Gives Iris the material of each face of a shape that Indium writes, see {@link IrisIndiumIds}. */
@Pseudo
@Mixin(targets = "link.infra.indium.renderer.render.TerrainRenderContext", remap = false)
public abstract class IndiumIdMixin {
   @Inject(method = "bufferQuad", at = @At("HEAD"), remap = false, require = 0)
   private void gtnh_arch$material(@Coerce Object quad, @Coerce Object material, CallbackInfo ci) {
      IrisIndiumIds.before(this, quad);
   }

   @Inject(method = "bufferQuad", at = @At("RETURN"), remap = false, require = 0)
   private void gtnh_arch$back(@Coerce Object quad, @Coerce Object material, CallbackInfo ci) {
      IrisIndiumIds.after(this);
   }
}
