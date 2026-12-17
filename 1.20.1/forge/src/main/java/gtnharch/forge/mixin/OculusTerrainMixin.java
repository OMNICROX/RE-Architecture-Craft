package gtnharch.forge.mixin;

import gtnharch.client.CurveNormals;
import org.joml.Vector3f;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Gives the corners of round shapes their own directions back, see {@link CurveNormals}. */
@Pseudo
@Mixin(targets = "net.irisshaders.iris.compat.sodium.impl.vertex_format.terrain_xhfp.XHFPTerrainVertex", remap = false)
public abstract class OculusTerrainMixin {
    @Shadow(remap = false) @Final
    private Vector3f normal;
    @Shadow(remap = false)
    private int vertexCount;

    @Inject(method = "write(JLme/jellysquid/mods/sodium/client/render/chunk/terrain/material/Material;Lme/jellysquid/mods/sodium/client/render/chunk/vertex/format/ChunkVertexEncoder$Vertex;I)J", at = @At("RETURN"), remap = false, require = 0)
    private void gtnharch$corners(CallbackInfoReturnable<Long> cir) {
        // Oculus takes the corners one by one and works out the face at the fourth
        if (this.vertexCount == 0) {
            CurveNormals.written(cir.getReturnValueJ(), false, this.normal);
        }
    }
}
