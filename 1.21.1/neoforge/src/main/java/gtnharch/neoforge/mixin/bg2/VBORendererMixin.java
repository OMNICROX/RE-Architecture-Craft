package gtnharch.neoforge.mixin.bg2;

import com.direwolf20.buildinggadgets2.client.renderer.VBORenderer;
import com.direwolf20.buildinggadgets2.util.FakeRenderingWorld;
import gtnharch.neoforge.bg2.Bg2Preview;
import gtnharch.neoforge.bg2.Bg2Shapes;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.ChunkRenderTypeSet;
import net.neoforged.neoforge.client.model.data.ModelData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** the preview draws shapes as the blocks they are: the layers they need depend on the shape at the position */
@Mixin(value = VBORenderer.class, remap = false)
public abstract class VBORendererMixin {
   @Inject(method = "isModelRender", at = @At("HEAD"), cancellable = true)
   private static void gtnharch$hasModel(BlockState state, CallbackInfoReturnable<Boolean> cir) {
      if (Bg2Shapes.isShape(state)) {
         cir.setReturnValue(true);
      }
   }

   @Redirect(method = "generateRender", at = @At(value = "INVOKE",
      target = "Lcom/direwolf20/buildinggadgets2/util/FakeRenderingWorld;getBlockStateWithoutReal(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/block/state/BlockState;"))
   private static BlockState gtnharch$position(FakeRenderingWorld level, BlockPos pos) {
      Bg2Preview.drawing(level, pos);
      return level.getBlockStateWithoutReal(pos);
   }

   @Redirect(method = "generateRender", at = @At(value = "INVOKE",
      target = "Lnet/minecraft/client/resources/model/BakedModel;getRenderTypes(Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/util/RandomSource;Lnet/neoforged/neoforge/client/model/data/ModelData;)Lnet/neoforged/neoforge/client/ChunkRenderTypeSet;"))
   private static ChunkRenderTypeSet gtnharch$layers(BakedModel model, BlockState state, RandomSource random, ModelData data) {
      return Bg2Shapes.isShape(state) ? Bg2Preview.layers() : model.getRenderTypes(state, random, data);
   }
}
