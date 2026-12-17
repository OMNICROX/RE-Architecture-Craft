package gtnharch.neoforge.mixin.bg2;

import com.direwolf20.buildinggadgets2.client.renderer.VBORenderer;
import com.direwolf20.buildinggadgets2.util.FakeRenderingWorld;
import gtnharch.neoforge.bg2.Bg2Preview;
import gtnharch.neoforge.bg2.Bg2Shapes;
import net.minecraft.client.renderer.block.BlockStateModelSet;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** the preview draws shapes as the blocks they are going to be */
@Mixin(value = VBORenderer.class, remap = false)
public abstract class VBORendererMixin {
   @Redirect(method = "generateRender", at = @At(value = "INVOKE",
      target = "Lcom/direwolf20/buildinggadgets2/util/FakeRenderingWorld;getBlockStateWithoutReal(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/block/state/BlockState;"))
   private static BlockState gtnharch$position(FakeRenderingWorld level, BlockPos pos) {
      Bg2Preview.drawing(level.getBlockEntity(pos));
      return level.getBlockStateWithoutReal(pos);
   }

   @Redirect(method = "generateRender", at = @At(value = "INVOKE",
      target = "Lnet/minecraft/client/renderer/block/BlockStateModelSet;get(Lnet/minecraft/world/level/block/state/BlockState;)Lnet/minecraft/client/renderer/block/dispatch/BlockStateModel;"))
   private static BlockStateModel gtnharch$model(BlockStateModelSet models, BlockState state) {
      return Bg2Shapes.isShape(state) ? Bg2Preview.model() : models.get(state);
   }
}
