package gtnharch.neoforge.mixin.bg2;

import com.direwolf20.buildinggadgets2.client.blockentityrenders.RenderBlockBER;
import com.direwolf20.buildinggadgets2.common.blockentities.RenderBlockBE;
import com.mojang.blaze3d.vertex.PoseStack;
import gtnharch.neoforge.bg2.Bg2Preview;
import net.minecraft.client.renderer.MultiBufferSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** a shape grows into place as itself */
@Mixin(value = RenderBlockBER.class, remap = false)
public abstract class RenderBlockBERMixin {
   @Inject(method = "render(Lcom/direwolf20/buildinggadgets2/common/blockentities/RenderBlockBE;FLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;II)V", at = @At("HEAD"))
   private void gtnharch$begin(RenderBlockBE be, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay, CallbackInfo ci) {
      Bg2Preview.beginGrowing(be);
   }

   @Inject(method = "render(Lcom/direwolf20/buildinggadgets2/common/blockentities/RenderBlockBE;FLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;II)V", at = @At("RETURN"))
   private void gtnharch$end(RenderBlockBE be, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay, CallbackInfo ci) {
      Bg2Preview.endGrowing();
   }
}
