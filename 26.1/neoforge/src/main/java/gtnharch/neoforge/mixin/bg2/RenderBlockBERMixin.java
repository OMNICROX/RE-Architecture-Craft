package gtnharch.neoforge.mixin.bg2;

import com.direwolf20.buildinggadgets2.client.blockentityrenders.RenderBlockBER;
import com.direwolf20.buildinggadgets2.client.blockentityrenders.RenderBlockBERState;
import com.mojang.blaze3d.vertex.PoseStack;
import gtnharch.neoforge.bg2.Bg2Preview;
import gtnharch.neoforge.bg2.Bg2Shapes;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.BlockStateModelSet;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** a shape grows into place as itself */
@Mixin(value = RenderBlockBER.class, remap = false)
public abstract class RenderBlockBERMixin {
   @Inject(method = "submit(Lcom/direwolf20/buildinggadgets2/client/blockentityrenders/RenderBlockBERState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V", at = @At("HEAD"))
   private void gtnharch$begin(RenderBlockBERState state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera, CallbackInfo ci) {
      if (state.level != null && Bg2Shapes.isShape(state.renderBlock)) {
         Bg2Preview.growing(state.level.getBlockEntity(state.blockPos));
      }
   }

   @Redirect(method = {"submit(Lcom/direwolf20/buildinggadgets2/client/blockentityrenders/RenderBlockBERState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V",
      "renderGrow", "renderFade", "renderSquished", "renderSquishedSnap"}, at = @At(value = "INVOKE",
      target = "Lnet/minecraft/client/renderer/block/BlockStateModelSet;get(Lnet/minecraft/world/level/block/state/BlockState;)Lnet/minecraft/client/renderer/block/dispatch/BlockStateModel;"))
   private BlockStateModel gtnharch$model(BlockStateModelSet models, BlockState state) {
      return Bg2Shapes.isShape(state) ? Bg2Preview.model() : models.get(state);
   }
}
