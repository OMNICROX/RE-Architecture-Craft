package gtnharch.fabric.mixin.glow;

import gtnharch.client.SoftGlow;
import net.fabricmc.fabric.api.renderer.v1.mesh.MutableQuadView;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Holds the light on a shape of plain material with its glow brushed on to what {@link SoftGlow} allows. */
@Pseudo
@Mixin(targets = {"net.fabricmc.fabric.impl.client.indigo.renderer.render.AbstractBlockRenderContext", "link.infra.indium.renderer.render.AbstractBlockRenderContext"}, remap = false)
public abstract class QuadLightMixin {
   @Inject(method = "shadeQuad", at = @At("TAIL"), remap = false)
   private void gtnh_arch$light(@Coerce Object quad, boolean a, boolean b, boolean c, CallbackInfo ci) {
      int limit = SoftGlow.current();
      if (limit < SoftGlow.NONE && quad instanceof MutableQuadView q) {
         for (int i = 0; i < 4; i++) {
            q.lightmap(i, SoftGlow.apply(q.lightmap(i), limit));
         }
      }
   }
}
