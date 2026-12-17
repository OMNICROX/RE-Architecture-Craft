package gtnharch.neoforge.mixin.glow;

import gtnharch.client.SoftGlow;
import com.mojang.blaze3d.vertex.QuadInstance;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.BlockQuadOutput;
import net.minecraft.client.renderer.block.ModelBlockRenderer;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Holds the light on a shape of plain material with its glow brushed on to what {@link SoftGlow} allows. */
@Mixin(ModelBlockRenderer.class)
public abstract class BlockLightMixin {
   @Shadow
   @Final
   private QuadInstance quadInstance;

   @Inject(method = "tesselateBlock", at = @At("HEAD"))
   private void gtnh_arch$nextBlock(BlockQuadOutput output, float x, float y, float z, BlockAndTintGetter level, BlockPos pos, BlockState state,
         net.minecraft.client.renderer.block.dispatch.BlockStateModel model, long seed, CallbackInfo ci) {
      SoftGlow.begin(level, pos, state);
   }

   @Inject(method = "putQuadWithTint", at = @At("HEAD"))
   private void gtnh_arch$light(CallbackInfo ci) {
      int limit = SoftGlow.current();
      if (limit < SoftGlow.NONE) {
         for (int i = 0; i < 4; i++) {
            this.quadInstance.setLightCoords(i, SoftGlow.apply(this.quadInstance.getLightCoords(i), limit));
         }
      }
   }
}
