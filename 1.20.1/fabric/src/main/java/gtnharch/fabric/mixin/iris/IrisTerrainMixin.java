package gtnharch.fabric.mixin.iris;

import gtnharch.client.CurveNormals;
import org.joml.Vector3f;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Gives the corners of round shapes their own directions back, see {@link CurveNormals}. */
@Pseudo
@Mixin(targets = "net.irisshaders.iris.compat.sodium.impl.vertex_format.terrain_xhfp.XHFPTerrainVertex", remap = false)
public abstract class IrisTerrainMixin {
   @Shadow(remap = false) @Final
   private Vector3f normal;

   /** whether this Iris writes four corners at once; asked here as well, because Mixin goes by the name alone in a dev run */
   @Unique
   private final boolean gtnh_arch$whole = java.util.Arrays.stream(this.getClass().getDeclaredMethods())
      .anyMatch(m -> m.getName().equals("write") && !m.isBridge() && m.getParameterCount() == 4 && m.getParameterTypes()[2].isArray());

   @Unique
   private int gtnh_arch$corner;

   /** Iris 1.7.6: four corners at once, places in 20 bits */
   @Inject(method = "write(JLme/jellysquid/mods/sodium/client/render/chunk/terrain/material/Material;[Lme/jellysquid/mods/sodium/client/render/chunk/vertex/format/ChunkVertexEncoder$Vertex;I)J", at = @At("RETURN"), remap = false, require = 0)
   private void gtnh_arch$face(CallbackInfoReturnable<Long> cir) {
      if (this.gtnh_arch$whole) {
         CurveNormals.written(cir.getReturnValueJ(), true, this.normal);
      }
   }

   /** Iris 1.7.0 to 1.7.5: corner by corner, places in 16 bits; the face is worked out at the fourth */
   @Inject(method = "write(JLme/jellysquid/mods/sodium/client/render/chunk/terrain/material/Material;Lme/jellysquid/mods/sodium/client/render/chunk/vertex/format/ChunkVertexEncoder$Vertex;I)J", at = @At("RETURN"), remap = false, require = 0)
   private void gtnh_arch$corner(CallbackInfoReturnable<Long> cir) {
      if (this.gtnh_arch$whole) {
         return;
      }
      this.gtnh_arch$corner = this.gtnh_arch$corner + 1 & 3;
      if (this.gtnh_arch$corner == 0) {
         CurveNormals.written(cir.getReturnValueJ(), false, this.normal);
      }
   }
}
